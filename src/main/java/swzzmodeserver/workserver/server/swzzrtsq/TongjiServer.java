package swzzmodeserver.workserver.server.swzzrtsq;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import swzzmodeserver.tools.ComputeHL;
import swzzmodeserver.tools.javalog;
import swzzmodeserver.workserver.data.swzzrtsq.RTSQST_STBPRP_B_STCDData;
import swzzmodeserver.workserver.data.swzzrtsq.RTSQST_TIDE_RData;
import swzzmodeserver.workserver.data.swzzrtsq.ST_PSTAT_RData;
import swzzmodeserver.workserver.data.swzzrtsq.ST_RVEVS_RData;
import swzzmodeserver.workserver.data.swzzrtsq.ST_RVAV_RData;
import swzzmodeserver.workserver.data.swzzrtsq.ST_PSTAT_R_HData;
import swzzmodeserver.workserver.data.swzzrtsq.ST_RVEVS_R_HData;
import swzzmodeserver.workserver.data.swzzrtsq.ST_RVAV_R_HData;
import swzzmodeserver.workserver.data.wds.DaydbData;
import swzzmodeserver.workserver.data.wds.MonthdbData;
import swzzmodeserver.workserver.data.wds.YeardbData;
import swzzmodeserver.workserver.data.wds.HourdbData;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_PSTAT_RPojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_RVEVS_RPojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_RVAV_RPojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_STBPRP_B_STCDPojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_TIDE_RPojo;
import swzzmodeserver.workserver.pojo.wds.WdsStatPojo;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 统计数据（日/月/年）同步整理服务
 *
 * 数据流：wds.daydb / wds.monthdb / wds.yeardb（Oracle 源）→ 映射/分流 → 本地统计表
 *  - 雨量站（TYPE=2）：V → ST_PSTAT_R.ACCP
 *  - 潮位站（TYPE=1, TAB=st_tide_r）：MAXV/MINV → ST_RVEVS_R 极值，AVGV → ST_RVAV_R 均值
 *
 * 站码映射：wds.SENID（设备码）通过 ST_STBPRP_B_STCD.ZSTCD 关联出 STCD 站码。
 * 不丢数据策略：按时间区间回看 + 幂等 upsert（主键 STCD+IDTM+STTDRCD），重复跑无重复行。
 */
@Service
public class TongjiServer {

    @Autowired
    private DaydbData daydbData;
    @Autowired
    private MonthdbData monthdbData;
    @Autowired
    private YeardbData yeardbData;
    @Autowired
    private HourdbData hourdbData;

    @Autowired
    private RTSQST_STBPRP_B_STCDData stbprpBStcdData;

    @Autowired
    private ST_PSTAT_RData stPstatRData;
    @Autowired
    private ST_RVEVS_RData stRvevsRData;
    @Autowired
    private ST_RVAV_RData stRvavRData;
    @Autowired
    private ST_PSTAT_R_HData stPstatRHData;
    @Autowired
    private ST_RVEVS_R_HData stRvevsRHData;
    @Autowired
    private ST_RVAV_R_HData stRvavRHData;
    @Autowired
    private RTSQST_TIDE_RData rtsqstTideRData;

    @Value("${file.path.templatefilepath}")
    private String filePathName;

    // 统计时段标志：1=一日 5=一月 6=一年
    private static final String STTDRCD_DAY = "1";
    private static final String STTDRCD_MONTH = "5";
    private static final String STTDRCD_YEAR = "6";
    // 小时（落独立 _H 表，STTDRCD 仅内部标记用，不落库）
    private static final String STTDRCD_HOUR = "H";

    // 分批写入大小
    private static final int BATCH_SIZE = 500;

    // 潮位/水位合理范围（m）。超出即视为缺测/异常值（如 -1000/-10000 标记），
    // 过滤掉以免写入 DECIMAL(7,3) 的 HTZ/LTZ/AVZ 列时触发“数据转换丢失”。
    // 与实时同步 SyncRealData 的水位过滤 (-15, 15) 保持一致。
    private static final double TIDE_VALUE_MIN = -15.0;
    private static final double TIDE_VALUE_MAX = 15.0;

    // 流量合理范围（m³/s），过滤 -1000/-10000 缺测标记
    private static final double FLOW_VALUE_MIN = -500.0;
    private static final double FLOW_VALUE_MAX = 1000000.0;

    // 按 period 粒度并发防护：同一周期不重复执行
    private final ConcurrentHashMap<String, AtomicBoolean> syncRunningMap = new ConcurrentHashMap<>();

    /**
     * 统计同步总入口
     *
     * @param period   DAY / MONTH / YEAR
     * @param stime    开始时间 yyyy-MM-dd HH:mm:ss（可为 null）
     * @param etime    结束时间 yyyy-MM-dd HH:mm:ss（可为 null）
     * @param stcdList 站点列表（可为 null，表示全部）
     * @param element  要素：PPTN=仅雨量 / TIDE=仅潮位 / 空或 ALL=全部
     */
    public Map<String, Object> syncStatData(String period, String stime, String etime, List<String> stcdList,
                                            String element) {
        String p = period == null ? "DAY" : period.toUpperCase();
        String elem = (element == null || element.isEmpty()) ? "ALL" : element.toUpperCase();
        // 并发锁按 period + element 粒度：雨量和潮位可并行，同一要素同周期不重复
        String lockKey = p + ":" + elem;
        AtomicBoolean running = syncRunningMap.computeIfAbsent(lockKey, k -> new AtomicBoolean(false));
        if (!running.compareAndSet(false, true)) {
            new javalog().writelog("统计同步正在执行中，跳过本次调用: " + lockKey, filePathName, "SWZZServiceTJ");
            return buildResult(p, 0, 0, 0, 0, 0, "正在执行中，已跳过");
        }
        try {
            return doSyncStatData(p, elem, stime, etime, stcdList);
        } catch (Exception e) {
            String msg = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            new javalog().writelog("统计同步异常：" + lockKey + " - " + msg, filePathName, "SWZZServiceTJ");
            StringWriter sw = new StringWriter();
            e.printStackTrace(new PrintWriter(sw));
            new javalog().writelog("统计同步异常堆栈：" + sw.toString(), filePathName, "SWZZServiceTJ");
            Map<String, Object> err = buildResult(p, 0, 0, 0, 0, 0, msg);
            err.put("error", msg);
            return err;
        } finally {
            running.set(false);
        }
    }

    private Map<String, Object> doSyncStatData(String period, String element, String stime, String etime,
                                               List<String> stcdList) {
        String sttdrcd = mapPeriodToSttdrcd(period);
        boolean doPptn = "ALL".equals(element) || "PPTN".equals(element);
        boolean doTide = "ALL".equals(element) || "TIDE".equals(element);
        new javalog().writelog("统计同步开始：" + period + "(" + element + ")，stime=" + stime + "，etime=" + etime,
                filePathName, "SWZZServiceTJ");

        // 1. 加载站码映射（设备码 ZSTCD -> 站码 STCD）
        Map<String, String> pptnMap = doPptn ? loadStationMap(stcdList, "2", "上海水文总站", null) : new HashMap<>();   // 雨量站
        Map<String, String> tideMap = doTide ? loadStationMap(stcdList, "1", "上海水文总站", null) : new HashMap<>();   // 水位站（潮位）
        Map<String, String> flowMap = doTide ? loadStationMap(stcdList, "5", "上海水文总站", null) : new HashMap<>();   // 流量站

        Set<String> senidSet = new LinkedHashSet<>();
        senidSet.addAll(pptnMap.keySet());
        senidSet.addAll(tideMap.keySet());
        senidSet.addAll(flowMap.keySet());
        if (senidSet.isEmpty()) {
            new javalog().writelog("统计同步：未找到雨量/水位/流量站配置，结束", filePathName, "SWZZServiceTJ");
            return buildResult(period, 0, 0, 0, 0, 0, "无站点配置");
        }

        // 2. 拉取源数据
        List<WdsStatPojo> rows = fetchSource(period, new ArrayList<>(senidSet), stime, etime);
        int fetchedCount = rows.size();
        new javalog().writelog("统计同步拉取源数据：" + fetchedCount + " 条", filePathName, "SWZZServiceTJ");

        // 3. 按站类型分流转换（水位与流量按 STCD+IDTM 合并到同一条记录）
        List<ST_PSTAT_RPojo> pptnList = new ArrayList<>();
        Map<String, ST_RVEVS_RPojo> evsMap = new LinkedHashMap<>();   // 极值表：水位(HTZ/LTZ) + 流量(MXQ/MNQ) 合并
        Map<String, ST_RVAV_RPojo> avMap = new LinkedHashMap<>();     // 均值表：水位(AVZ) + 流量(AVQ) 合并
        int unmatchedCount = 0;
        int filteredCount = 0;
        for (WdsStatPojo row : rows) {
            String senid = row.getSenid() == null ? "" : row.getSenid().trim();
            if (doPptn && pptnMap.containsKey(senid)) {
                if (row.getV() != null) {
                    ST_PSTAT_RPojo p = new ST_PSTAT_RPojo();
                    p.setSTCD(pptnMap.get(senid));
                    p.setIDTM(row.getTime());
                    p.setSTTDRCD(sttdrcd);
                    p.setACCP(row.getV());
                    pptnList.add(p);
                }
            } else if (doTide && tideMap.containsKey(senid)) {
                // 水位/潮位：MAXV/MINV -> HTZ/LTZ，AVGV -> AVZ
                String stcd = tideMap.get(senid);
                String key = stcd + "|" + row.getTime() + "|" + sttdrcd;
                Double maxv = filterRange(row.getMaxv(), TIDE_VALUE_MIN, TIDE_VALUE_MAX);
                Double minv = filterRange(row.getMinv(), TIDE_VALUE_MIN, TIDE_VALUE_MAX);
                Double avgv = filterRange(row.getAvgv(), TIDE_VALUE_MIN, TIDE_VALUE_MAX);
                filteredCount += filteredNum(row.getMaxv(), maxv) + filteredNum(row.getMinv(), minv)
                        + filteredNum(row.getAvgv(), avgv);
                if (maxv != null || minv != null) {
                    ST_RVEVS_RPojo e = evsMap.computeIfAbsent(key, k -> newEvs(stcd, row.getTime(), sttdrcd));
                    if (maxv != null) {
                        e.setHTZ(maxv);
                        e.setHTZTM(row.getMaxt());
                    }
                    if (minv != null) {
                        e.setLTZ(minv);
                        e.setLTZTM(row.getMint());
                    }
                }
                if (avgv != null) {
                    ST_RVAV_RPojo a = avMap.computeIfAbsent(key, k -> newAv(stcd, row.getTime(), sttdrcd));
                    a.setAVZ(avgv);
                }
            } else if (doTide && flowMap.containsKey(senid)) {
                // 流量：MAXV/MINV -> MXQ/MNQ，AVGV -> AVQ
                String stcd = flowMap.get(senid);
                String key = stcd + "|" + row.getTime() + "|" + sttdrcd;
                Double maxv = filterRange(row.getMaxv(), FLOW_VALUE_MIN, FLOW_VALUE_MAX);
                Double minv = filterRange(row.getMinv(), FLOW_VALUE_MIN, FLOW_VALUE_MAX);
                Double avgv = filterRange(row.getAvgv(), FLOW_VALUE_MIN, FLOW_VALUE_MAX);
                filteredCount += filteredNum(row.getMaxv(), maxv) + filteredNum(row.getMinv(), minv)
                        + filteredNum(row.getAvgv(), avgv);
                if (maxv != null || minv != null) {
                    ST_RVEVS_RPojo e = evsMap.computeIfAbsent(key, k -> newEvs(stcd, row.getTime(), sttdrcd));
                    if (maxv != null) {
                        e.setMXQ(maxv);
                        e.setMXQTM(row.getMaxt());
                    }
                    if (minv != null) {
                        e.setMNQ(minv);
                        e.setMNQTM(row.getMint());
                    }
                }
                if (avgv != null) {
                    ST_RVAV_RPojo a = avMap.computeIfAbsent(key, k -> newAv(stcd, row.getTime(), sttdrcd));
                    a.setAVQ(avgv);
                }
            } else {
                unmatchedCount++;
            }
        }
        List<ST_RVEVS_RPojo> evsList = new ArrayList<>(evsMap.values());
        List<ST_RVAV_RPojo> avList = new ArrayList<>(avMap.values());
        new javalog().writelog("统计同步分流：雨量 " + pptnList.size() + "，水情极值 " + evsList.size()
                + "，水情均值 " + avList.size() + "，未匹配 " + unmatchedCount
                + "，过滤异常值 " + filteredCount,
                filePathName, "SWZZServiceTJ");

        // 4. 分批幂等 upsert（小时周期落到独立 _H 表）
        boolean isHour = "HOUR".equals(period);
        int pptnAffected = isHour ? batchUpsertPptnHour(pptnList) : batchUpsertPptn(pptnList);
        int extAffected = isHour ? batchUpsertTideExtHour(evsList) : batchUpsertTideExt(evsList);
        int avgAffected = isHour ? batchUpsertTideAvgHour(avList) : batchUpsertTideAvg(avList);
        int affectedCount = pptnAffected + extAffected + avgAffected;

        // 5. 日周期同步潮位后，计算高低潮标记（高高潮/低高潮/高低潮/低低潮）
        int hltCount = 0;
        if (doTide && STTDRCD_DAY.equals(sttdrcd)) {
            hltCount = updateTideHlt(stime, etime);
            new javalog().writelog("高低潮标记完成：" + hltCount + " 条", filePathName, "SWZZServiceTJ");
        }

        new javalog().writelog("统计同步完成：" + period + "(" + element + ")，雨量入库 " + pptnAffected
                + "，潮位极值入库 " + extAffected + "，潮位均值入库 " + avgAffected + "，高低潮标记 " + hltCount,
                filePathName, "SWZZServiceTJ");

        return buildResult(period, fetchedCount, affectedCount, pptnAffected, extAffected, avgAffected, unmatchedCount);
    }

    /**
     * 加载设备码 -> 站码 映射
     * @param stcdList 站点过滤（可为 null）
     * @param type     站类型（2=雨量 1=水位）
     * @param source   数据来源
     * @param tab      表过滤（可为 null，如潮位站传 st_tide_r）
     */
    private Map<String, String> loadStationMap(List<String> stcdList, String type, String source, String tab) {
        Map<String, String> map = new HashMap<>();
        List<ST_STBPRP_B_STCDPojo> list = stbprpBStcdData.selectList(stcdList,
                Arrays.asList(type), Arrays.asList(source));
        if (list == null) {
            return map;
        }
        for (ST_STBPRP_B_STCDPojo pojo : list) {
            String zstcd = pojo.getZSTCD();
            String stcd = pojo.getSTCD();
            if (zstcd == null || zstcd.trim().isEmpty() || stcd == null || stcd.trim().isEmpty()) {
                continue;
            }
            if (tab != null && !tab.isEmpty() && !tab.equals(pojo.getTAB())) {
                continue;
            }
            // 兼容 ZSTCD 逗号分隔多个设备码
            for (String code : zstcd.split(",")) {
                String c = code.trim();
                if (!c.isEmpty()) {
                    map.put(c, stcd.trim());
                }
            }
        }
        return map;
    }

    private List<WdsStatPojo> fetchSource(String period, List<String> senidList, String stime, String etime) {
        switch (period) {
            case "MONTH":
                return monthdbData.selectList(senidList, stime, etime);
            case "YEAR":
                return yeardbData.selectList(senidList, stime, etime);
            case "HOUR":
                return hourdbData.selectList(senidList, stime, etime);
            case "DAY":
            default:
                return daydbData.selectList(senidList, stime, etime);
        }
    }

    private String mapPeriodToSttdrcd(String period) {
        if ("MONTH".equals(period)) {
            return STTDRCD_MONTH;
        }
        if ("YEAR".equals(period)) {
            return STTDRCD_YEAR;
        }
        if ("HOUR".equals(period)) {
            return STTDRCD_HOUR;
        }
        return STTDRCD_DAY;
    }

    private int batchUpsertPptn(List<ST_PSTAT_RPojo> list) {
        int total = 0;
        for (int i = 0; i < list.size(); i += BATCH_SIZE) {
            int end = Math.min(i + BATCH_SIZE, list.size());
            total += stPstatRData.upsertAll(list.subList(i, end));
        }
        return total;
    }

    private int batchUpsertTideExt(List<ST_RVEVS_RPojo> list) {
        int total = 0;
        for (int i = 0; i < list.size(); i += BATCH_SIZE) {
            int end = Math.min(i + BATCH_SIZE, list.size());
            total += stRvevsRData.upsertAll(list.subList(i, end));
        }
        return total;
    }

    private int batchUpsertTideAvg(List<ST_RVAV_RPojo> list) {
        int total = 0;
        for (int i = 0; i < list.size(); i += BATCH_SIZE) {
            int end = Math.min(i + BATCH_SIZE, list.size());
            total += stRvavRData.upsertAll(list.subList(i, end));
        }
        return total;
    }

    private int batchUpsertPptnHour(List<ST_PSTAT_RPojo> list) {
        int total = 0;
        for (int i = 0; i < list.size(); i += BATCH_SIZE) {
            int end = Math.min(i + BATCH_SIZE, list.size());
            total += stPstatRHData.upsertAll(list.subList(i, end));
        }
        return total;
    }

    private int batchUpsertTideExtHour(List<ST_RVEVS_RPojo> list) {
        int total = 0;
        for (int i = 0; i < list.size(); i += BATCH_SIZE) {
            int end = Math.min(i + BATCH_SIZE, list.size());
            total += stRvevsRHData.upsertAll(list.subList(i, end));
        }
        return total;
    }

    private int batchUpsertTideAvgHour(List<ST_RVAV_RPojo> list) {
        int total = 0;
        for (int i = 0; i < list.size(); i += BATCH_SIZE) {
            int end = Math.min(i + BATCH_SIZE, list.size());
            total += stRvavRHData.upsertAll(list.subList(i, end));
        }
        return total;
    }

    /**
     * 高低潮标记：从 ST_TIDE_R 潮位分钟序列识别高潮/低潮点，
     * 按自然日分组判定 高高潮(1)/低高潮(2)/高低潮(3)/低低潮(4)，回写 HLTDMK。
     * 仅 tab=st_tide_r 的潮位站。
     *
     * <p>每天每类只留**最早出现**的那一个（高潮按时间先后取前 2 个、低潮同理）；
     * 且重算前先清空该站窗口内的旧标记，避免日同步滚动重算时旧标记堆积。
     */
    private int updateTideHlt(String stime, String etime) {
        Map<String, String> tideMap = loadStationMap(null, "1", "上海水文总站", "st_tide_r");
        Set<String> stcdSet = new LinkedHashSet<>(tideMap.values());
        if (stcdSet.isEmpty()) {
            return 0;
        }
        List<String> stcdList = new ArrayList<>(stcdSet);

        int total = 0;
        for (String stcd : stcdList) {
            try {
                List<ST_TIDE_RPojo> seq = rtsqstTideRData.selectTideSeq(Collections.singletonList(stcd), stime, etime);
                seq.sort(Comparator.comparing(ST_TIDE_RPojo::getTM));
                if (seq.size() < 82) { // ComputeHL 至少需要 82 个点才能识别
                    continue;
                }
                // 有足够数据参与识别，先清掉该站窗口内旧标记，再按本轮结果重写，
                // 否则日同步滚动重算时旧标记会越堆越多（同一天出现多个同值标记）
                rtsqstTideRData.clearHlt(stcd, stime, etime);
                String[][] arr = new String[seq.size()][];
                for (int i = 0; i < seq.size(); i++) {
                    arr[i] = new String[]{seq.get(i).getTM(), String.valueOf(seq.get(i).getTDZ())};
                }
                List<Map<String, Object>> hlList = ComputeHL.computeHL(arr);
                if (hlList.isEmpty()) {
                    continue;
                }

                // 按自然日（yyyy-MM-dd）分组
                Map<String, List<Map<String, Object>>> byDay = new LinkedHashMap<>();
                for (Map<String, Object> hl : hlList) {
                    String tm = (String) hl.get("tm");
                    if (tm != null && tm.length() >= 10) {
                        byDay.computeIfAbsent(tm.substring(0, 10), k -> new ArrayList<>()).add(hl);
                    }
                }

                // 每天判高高潮/低高潮/高低潮/低低潮
                List<ST_TIDE_RPojo> updates = new ArrayList<>();
                for (List<Map<String, Object>> dayHl : byDay.values()) {
                    List<Map<String, Object>> highs = new ArrayList<>();
                    List<Map<String, Object>> lows = new ArrayList<>();
                    for (Map<String, Object> hl : dayHl) {
                        if ("H".equals(hl.get("isHL"))) {
                            highs.add(hl);
                        } else if ("L".equals(hl.get("isHL"))) {
                            lows.add(hl);
                        }
                    }
                    // 高潮按时间先后：第1个出现的=高高潮(1)，第2个=低高潮(2)
                    highs.sort(Comparator.comparing(a -> (String) a.get("tm")));
                    for (int i = 0; i < highs.size() && i < 2; i++) {
                        updates.add(buildHlt(stcd, (String) highs.get(i).get("tm"), String.valueOf(i + 1)));
                    }
                    // 低潮按时间先后：第1个出现的=高低潮(3)，第2个=低低潮(4)
                    lows.sort(Comparator.comparing(a -> (String) a.get("tm")));
                    for (int i = 0; i < lows.size() && i < 2; i++) {
                        updates.add(buildHlt(stcd, (String) lows.get(i).get("tm"), String.valueOf(i + 3)));
                    }
                }
                if (!updates.isEmpty()) {
                    total += rtsqstTideRData.updateHltAll(updates);
                }
            } catch (Exception e) {
                new javalog().writelog("高低潮标记异常：" + stcd + " - " + e.getMessage(), filePathName,
                        "SWZZServiceTJ");
            }
        }
        return total;
    }

    private ST_TIDE_RPojo buildHlt(String stcd, String tm, String hltdmk) {
        ST_TIDE_RPojo p = new ST_TIDE_RPojo();
        p.setSTCD(stcd);
        p.setTM(tm);
        p.setHLTDMK(hltdmk);
        return p;
    }

    /**
     * 值范围过滤：超出 [min, max] 或为 null 时返回 null（缺测/异常值不入库）。
     */
    private Double filterRange(Double v, double min, double max) {
        if (v == null) {
            return null;
        }
        if (v < min || v > max) {
            return null;
        }
        return v;
    }

    /**
     * 判断某值是否被过滤（原值非空、过滤后为空）。
     */
    private int filteredNum(Double raw, Double filtered) {
        return (raw != null && filtered == null) ? 1 : 0;
    }

    private ST_RVEVS_RPojo newEvs(String stcd, String idtm, String sttdrcd) {
        ST_RVEVS_RPojo e = new ST_RVEVS_RPojo();
        e.setSTCD(stcd);
        e.setIDTM(idtm);
        e.setSTTDRCD(sttdrcd);
        return e;
    }

    private ST_RVAV_RPojo newAv(String stcd, String idtm, String sttdrcd) {
        ST_RVAV_RPojo a = new ST_RVAV_RPojo();
        a.setSTCD(stcd);
        a.setIDTM(idtm);
        a.setSTTDRCD(sttdrcd);
        return a;
    }

    private Map<String, Object> buildResult(String period, int fetchedCount, int affectedCount,
                                            int pptnAffected, int extAffected, int avgAffected, Object extra) {
        Map<String, Object> result = new HashMap<>();
        result.put("period", period);
        result.put("fetchedCount", fetchedCount);
        result.put("affectedCount", affectedCount);
        result.put("pptnCount", pptnAffected);
        result.put("tideExtCount", extAffected);
        result.put("tideAvgCount", avgAffected);
        if (extra instanceof Integer) {
            result.put("unmatchedCount", extra);
        } else {
            result.put("message", extra);
        }
        return result;
    }
}
