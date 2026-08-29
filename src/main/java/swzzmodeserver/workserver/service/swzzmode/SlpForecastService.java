package swzzmodeserver.workserver.service.swzzmode;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import swzzmodeserver.workserver.data.swzzmode.BDMS_PREDICTData;
import swzzmodeserver.workserver.data.swzzmode.ESSlpBaseData;
import swzzmodeserver.workserver.data.swzzmode.ESSlpPlnlData;
import swzzmodeserver.workserver.pojo.swzzmode.BDMS_PREDICTPojo;
import swzzmodeserver.workserver.pojo.swzzmode.ESSlpBasePojo;
import swzzmodeserver.workserver.pojo.swzzmode.ESSlpPlnlPojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.GetWaterViewNewPojo;
import swzzmodeserver.workserver.server.swzzrtsq.GetWaterViewNewServer;

import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.*;

/**
 * 水利片水位预测业务
 */
@Service
public class SlpForecastService {

    @Autowired
    private ESSlpBaseData esslpBaseData;

    @Autowired
    private ESSlpPlnlData esslpPlnlData;

    @Autowired
    private BDMS_PREDICTData bdmsPredictData;

    @Autowired
    private GetWaterViewNewServer getWaterViewNewServer;

    @Autowired
    private HuishuiApiService huishuiApiService;

    private static final DecimalFormat df2 = new DecimalFormat("0.00");

    /**
     * 查询水利片水位预测数据
     */
    public List<Map<String, Object>> query(String ddId, String stime, String typhoonCode, String type) {
        List<Map<String, Object>> result = new ArrayList<>();
        List<ESSlpBasePojo> baseList = esslpBaseData.selectList();
        if (baseList == null || baseList.isEmpty()) return result;

        Set<String> allStcds = new LinkedHashSet<>();
        for (ESSlpBasePojo base : baseList) {
            if (base.getSTCD_LIST() != null && !base.getSTCD_LIST().isEmpty()) {
                allStcds.addAll(Arrays.asList(base.getSTCD_LIST().split(",")));
            }
        }

        Map<String, Double> predictMap = queryPredict(ddId, stime, allStcds);
        Map<String, GetWaterViewNewPojo> actualMap = queryActual(allStcds);
        Map<String, GetWaterViewNewPojo> actualYestMap = queryActualAt(stime, allStcds);

        // 查该台风下的排涝能力
        Map<String, Double> plnlMap = new HashMap<>();
        if (typhoonCode != null && !typhoonCode.isEmpty()) {
            List<ESSlpPlnlPojo> plnlList = esslpPlnlData.selectByTyphoon(typhoonCode, type + "最大排水量");
            if (plnlList != null) {
                for (ESSlpPlnlPojo p : plnlList) {
                    if (p.getSLP_ID() != null && p.getPLNL() != null) {
                        plnlMap.put(p.getSLP_ID(), p.getPLNL());
                    }
                }
            }
        }

        for (ESSlpBasePojo base : baseList) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("xh", base.getXH());                                    // 序号
            row.put("slpName", base.getSLP_NAME());                          // 水利片名称
            row.put("area", base.getAREA());                                 // 面积(km²)
            row.put("hhArea", base.getHH_AREA());                            // 河湖面积(km²)
            row.put("stnmList", base.getSTNM_LIST());                        // 站点名称列表
            row.put("yjSw", base.getYJ_SW());                                // 预降水位(输入水位)
            row.put("cSw", base.getC_SW());                                  // 常水位
            row.put("xjjSw", base.getXJJ_SW());                              // 新警戒水位
            row.put("bzSw", base.getBZ_SW());                                // 保证水位
            row.put("formulaA", base.getFORMULA_A());                        // 库容公式系数a
            row.put("formulaB", base.getFORMULA_B());                        // 库容公式系数b
            row.put("formulaC", base.getFORMULA_C());                        // 库容公式系数c (y=ax²+bx+c)
            row.put("xjjKr", base.getXJJ_KR());                              // 警戒水位对应库容
            row.put("bzKr", base.getBZ_KR());                                // 保证水位对应库容
            row.put("mxswId", base.getMXSW_ID());                            // 与模型关联的水位id
            row.put("mxkrId", base.getMXKR_ID());                            // 与模型关联的库容id
            row.put("jlxs1", base.getJLXS1());                               // 径流系数1
            row.put("jlxs2", base.getJLXS2());                               // 径流系数2
            row.put("byzd1", base.getBYZD1());                               // 备用字段1
            row.put("byzd2", base.getBYZD2());                               // 备用字段2
            row.put("lgtd", base.getLGTD());                                 // 经度
            row.put("lttd", base.getLTTD());                                 // 纬度

            if (base.getSTCD_LIST() != null && !base.getSTCD_LIST().isEmpty()) {
                List<String> stcds = Arrays.asList(base.getSTCD_LIST().split(","));
                Double predictSw = avg(predictMap, stcds);                   // 方案+时间预测水位(片内多站平均)
                Double actualSw = avgUpz(actualMap, stcds);                  // 实测水位(配置站点最新值平均)
                String actualTm = latestTm(actualMap, stcds);               // 实测水位对应时间
                Double swYest = avgUpz(actualYestMap, stcds);              // 开始时间水位
                String swYestTm = latestTm(actualYestMap, stcds);           // 开始时间
                Double xslYest = calcCapacity(swYest, base.getFORMULA_A(), base.getFORMULA_B(), base.getFORMULA_C()); // 开始时间蓄量

                Double plnl = plnlMap.get(base.getSLP_NAME()); // 台风排涝能力，查不到或没传台风为 null

                // 实测库容 = 库容公式 f(actualSw)
                Double actualXsl = calcCapacity(actualSw, base.getFORMULA_A(), base.getFORMULA_B(), base.getFORMULA_C());
                Double jxsl = base.getXJJ_KR() != null && actualXsl != null ? base.getXJJ_KR() - actualXsl : null; // 距警戒剩余库容
                Double bxsl = base.getBZ_KR() != null && actualXsl != null ? base.getBZ_KR() - actualXsl : null;   // 距保证剩余库容
                Double xjjNyl = calcNyl(jxsl, plnl, base.getAREA(), base.getJLXS2());  // 警戒纳雨量
                Double bzNyl = calcNyl(bxsl, plnl, base.getAREA(), base.getJLXS2());   // 保证纳雨量

                row.put("plnl", plnl);
                row.put("predictSw", round(predictSw, 2));                    // 预测水位
                row.put("actualSw", round(actualSw, 2));                      // 实测水位
                row.put("sw", round(actualSw, 2));                            // 实测水位(同actualSw)
                row.put("actualTm", actualTm);                                // 实测水位对应时间
                row.put("swTm", actualTm);                                    // 实测水位时间(同actualTm)
                row.put("swYest", round(swYest, 2));                          // 开始时间水位
                row.put("swYestTm", swYestTm);                                // 开始时间
                row.put("xslYest", round(xslYest, 1));                        // 开始时间蓄量
                row.put("actualXsl", round(actualXsl, 1));                    // 实测库容
                row.put("xsl", round(actualXsl, 1));                          // 蓄量
                row.put("jxsl", round(jxsl, 1));                              // 距警戒剩余库容
                row.put("bxsl", round(bxsl, 1));                              // 距保证剩余库容
                row.put("xjjNyl", round(xjjNyl, 1));                          // 警戒纳雨量
                row.put("bzNyl", round(bzNyl, 1));                            // 保证纳雨量
                row.put("predictDiffBz", diff(predictSw, base.getBZ_SW()));   // 预测水位距保证水位
                row.put("predictDiffXjj", diff(predictSw, base.getXJJ_SW())); // 预测水位距新警戒水位
                row.put("actualDiffBz", diff(actualSw, base.getBZ_SW()));     // 实测水位距保证水位
                row.put("actualDiffXjj", diff(actualSw, base.getXJJ_SW()));   // 实测水位距新警戒水位
            } else {
                // 无代表站的片：水位字段为空，基础资料照常返回
                row.put("plnl", null);
                row.put("predictSw", null);
                row.put("actualSw", null);
                row.put("sw", null);
                row.put("actualTm", null);
                row.put("swTm", null);
                row.put("swYest", null);
                row.put("swYestTm", null);
                row.put("xslYest", null);
                row.put("actualXsl", null);
                row.put("xsl", null);
                row.put("jxsl", null);
                row.put("bxsl", null);
                row.put("xjjNyl", null);
                row.put("bzNyl", null);
                row.put("predictDiffBz", null);
                row.put("predictDiffXjj", null);
                row.put("actualDiffBz", null);
                row.put("actualDiffXjj", null);
            }

            result.add(row);
        }
        return result;
    }

    /** 预测水位：BDMS_PREDICT 按方案+时间查，返回 STCD → 水位 */
    private Map<String, Double> queryPredict(String ddId, String stime, Set<String> allStcds) {
        Map<String, Double> map = new LinkedHashMap<>();
        if (ddId == null || ddId.isEmpty()) return map;
        try {
            List<String> planList = Collections.singletonList(ddId);
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            Date d = stime != null ? sdf.parse(stime) : new Date();
            Calendar cal = Calendar.getInstance();
            cal.setTime(d);
            cal.add(Calendar.HOUR, -1);
            String qstime = new SimpleDateFormat("yyyy-MM-dd HH:00:00").format(cal.getTime());
            cal.add(Calendar.HOUR, 2);
            String qetime = new SimpleDateFormat("yyyy-MM-dd HH:59:59").format(cal.getTime());

            List<String> stcdList = new ArrayList<>(allStcds);
            List<BDMS_PREDICTPojo> list = bdmsPredictData.selectList(
                    "", qstime, qetime, planList, null, "1", null, null, "", stcdList);
            if (list != null) {
                for (BDMS_PREDICTPojo p : list) {
                    if (p.getSTCD() != null && p.getDATA() != null) {
                        map.put(p.getSTCD(), p.getDATA().doubleValue());
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return map;
    }

    /** 实测水位：各站点最新实测值（取当前时间，与所选预报时间无关），返回 STCD → 完整对象(含UPZ/TM) */
    private Map<String, GetWaterViewNewPojo> queryActual(Set<String> allStcds) {
        Map<String, GetWaterViewNewPojo> latest = new LinkedHashMap<>();
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            Date now = new Date();
            String qetime = sdf.format(now);
            String qstime = sdf.format(new Date(now.getTime() - 3L * 3600 * 1000));

            List<String> stcdList = new ArrayList<>(allStcds);
            List<GetWaterViewNewPojo> list = getWaterViewNewServer.selectListByHisIsTime(
                    stcdList, qstime, qetime, null);
            if (list != null) {
                for (GetWaterViewNewPojo w : list) {
                    if (w.getSTCD() == null || w.getUPZ() == null) continue;
                    if (!latest.containsKey(w.getSTCD())
                            || (w.getTM() != null && w.getTM().compareTo(latest.get(w.getSTCD()).getTM()) > 0)) {
                        latest.put(w.getSTCD(), w);
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return latest;
    }

    /** 实测水位：查询所选开始时间(stime)附近的实测值，返回 STCD → 完整对象(含UPZ/TM) */
    private Map<String, GetWaterViewNewPojo> queryActualAt(String stime, Set<String> allStcds) {
        Map<String, GetWaterViewNewPojo> latest = new LinkedHashMap<>();
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            Date d = stime != null ? sdf.parse(stime) : new Date();
            String qetime = sdf.format(d);
            String qstime = sdf.format(new Date(d.getTime() - 3L * 3600 * 1000));

            List<String> stcdList = new ArrayList<>(allStcds);
            List<GetWaterViewNewPojo> list = getWaterViewNewServer.selectListByHisIsTime(
                    stcdList, qstime, qetime, null);
            if (list != null) {
                for (GetWaterViewNewPojo w : list) {
                    if (w.getSTCD() == null || w.getUPZ() == null) continue;
                    if (!latest.containsKey(w.getSTCD())
                            || (w.getTM() != null && w.getTM().compareTo(latest.get(w.getSTCD()).getTM()) > 0)) {
                        latest.put(w.getSTCD(), w);
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return latest;
    }

    /** 多站取平均 */
    private Double avg(Map<String, Double> map, List<String> stcds) {
        double sum = 0;
        int cnt = 0;
        for (String stcd : stcds) {
            Double v = map.get(stcd.trim());
            if (v != null) { sum += v; cnt++; }
        }
        return cnt == 0 ? null : sum / cnt;
    }

    /** 差值 = 水位 - 参考水位 */
    private String diff(Double sw, Double ref) {
        if (sw == null || ref == null) return null;
        return df2.format(sw - ref);
    }

    /** 从实测对象取 UPZ 平均 */
    private Double avgUpz(Map<String, GetWaterViewNewPojo> map, List<String> stcds) {
        double sum = 0;
        int cnt = 0;
        for (String stcd : stcds) {
            GetWaterViewNewPojo w = map.get(stcd.trim());
            if (w != null && w.getUPZ() != null) {
                try { sum += Double.parseDouble(w.getUPZ()); cnt++; } catch (Exception ignore) {}
            }
        }
        return cnt == 0 ? null : sum / cnt;
    }

    /** 从实测对象取最新时间 */
    private String latestTm(Map<String, GetWaterViewNewPojo> map, List<String> stcds) {
        String tm = null;
        for (String stcd : stcds) {
            GetWaterViewNewPojo w = map.get(stcd.trim());
            if (w != null && w.getTM() != null && (tm == null || w.getTM().compareTo(tm) > 0)) {
                tm = w.getTM();
            }
        }
        return tm;
    }

    /**
     * 查询水利片水位/库容（调模型接口）
     * 返回 ES_SLP_BASE 所有字段 + 实测水位(sw) + 库容(xsl) + 剩余库容
     */
    public List<Map<String, Object>> queryCsxsl(String stime, String etime, String typhoonCode, String type) {
        List<Map<String, Object>> result = new ArrayList<>();
        List<ESSlpBasePojo> baseList = esslpBaseData.selectList();
        if (baseList == null || baseList.isEmpty()) return result;

        // 调模型接口 GetTaskPreset 一次获取所有输出项
        Map<String, HuishuiApiService.PresetItem> presetMap = huishuiApiService.getTaskPreset(stime, etime);

        // 查该台风下的排涝能力
        Map<String, Double> plnlMap = new HashMap<>();
        if (typhoonCode != null && !typhoonCode.isEmpty()) {
            List<ESSlpPlnlPojo> plnlList = esslpPlnlData.selectByTyphoon(typhoonCode, type + "最大排水量");
            System.out.println("排涝能力查询: typhoonCode=" + typhoonCode + ", type=" + type + ", 明细条数=" + (plnlList != null ? plnlList.size() : 0));
            if (plnlList != null) {
                for (ESSlpPlnlPojo p : plnlList) {
                    System.out.println("排涝能力明细: SLP_ID=" + p.getSLP_ID() + ", PLNL=" + p.getPLNL());
                    if (p.getSLP_ID() != null && p.getPLNL() != null) {
                        plnlMap.put(p.getSLP_ID(), p.getPLNL());
                    }
                }
            }
        }

        for (ESSlpBasePojo base : baseList) {
            Double sw = avgByIds(base.getMXSW_ID(), presetMap, true);   // 当前水位：多ID取平均(原值)
            Double swYest = avgByIds(base.getMXSW_ID(), presetMap, false); // 昨日水位
            Double xsl = sumByIds(base.getMXKR_ID(), presetMap, true);  // 当前蓄量：多ID求和(除以1000000)
            Double xslYest = sumByIds(base.getMXKR_ID(), presetMap, false); // 昨日蓄量
            String swTm = getTm(base.getMXSW_ID(), presetMap, true);   // 当前水位对应时间
            String swYestTm = getTm(base.getMXSW_ID(), presetMap, false); // 昨日水位对应时间
            Double plnl = plnlMap.get(base.getSLP_NAME()); // 台风排涝能力，查不到或没传台风为 null
            System.out.println("排涝能力匹配: 片区=" + base.getSLP_NAME() + ", 明细值=" + plnlMap.get(base.getSLP_NAME()) + ", 最终=" + plnl);

            // 剩余库容 = 警戒/保证水位库容 - 当前库容
            Double jxsl = base.getXJJ_KR() != null && xsl != null ? base.getXJJ_KR() - xsl : null;
            Double bxsl = base.getBZ_KR() != null && xsl != null ? base.getBZ_KR() - xsl : null;

            // 纳雨量 = (剩余库容[百万m³] + 排涝能力[万m³]÷100) ÷ (面积 × 径流系数2) × 1000
            Double xjjNyl = calcNyl(jxsl, plnl, base.getAREA(), base.getJLXS2());
            Double bzNyl = calcNyl(bxsl, plnl, base.getAREA(), base.getJLXS2());

            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", base.getID());
            row.put("xh", base.getXH());
            row.put("slpName", base.getSLP_NAME());
            row.put("area", base.getAREA());
            row.put("hhArea", base.getHH_AREA());
            row.put("stcdList", base.getSTCD_LIST());
            row.put("stnmList", base.getSTNM_LIST());
            row.put("yjSw", base.getYJ_SW());
            row.put("cSw", base.getC_SW());
            row.put("xjjSw", base.getXJJ_SW());
            row.put("bzSw", base.getBZ_SW());
            row.put("formulaA", base.getFORMULA_A());
            row.put("formulaB", base.getFORMULA_B());
            row.put("formulaC", base.getFORMULA_C());
            row.put("xjjKr", base.getXJJ_KR());
            row.put("bzKr", base.getBZ_KR());
            row.put("xjjNyl", round(xjjNyl, 1));   // 警戒水位纳雨量(1位)
            row.put("bzNyl", round(bzNyl, 1));     // 保证水位纳雨量(1位)
            row.put("plnl", plnl);
            row.put("mxswId", base.getMXSW_ID());
            row.put("mxkrId", base.getMXKR_ID());
            row.put("jlxs1", base.getJLXS1());
            row.put("jlxs2", base.getJLXS2());
            row.put("byzd1", base.getBYZD1());
            row.put("byzd2", base.getBYZD2());
            row.put("lgtd", base.getLGTD());
            row.put("lttd", base.getLTTD());
            row.put("remark", base.getREMARK());
            row.put("sw", round(sw, 2));                                         // 当前水位(2位)
            row.put("swTm", swTm);                                               // 当前水位对应时间
            row.put("swYest", round(swYest, 2));                                  // 昨日水位(2位)
            row.put("swYestTm", swYestTm);                                       // 昨日水位对应时间
            row.put("xsl", round(xsl, 1));                                        // 当前库容(蓄量,1位)
            row.put("xslYest", round(xslYest, 1));                                // 昨日库容(蓄量,1位)
            row.put("jxsl", round(jxsl, 1)); // 距警戒水位剩余库容(1位)
            row.put("bxsl", round(bxsl, 1));   // 距保证水位剩余库容(1位)
            row.put("process", buildProcess(base.getMXSW_ID(), base.getMXKR_ID(), presetMap)); // 水位/蓄量过程
            result.add(row);
        }
        return result;
    }

    /** 多ID取平均（水位原值）。isLast=true 取尾值(当前)，false 取首值(昨日) */
    private Double avgByIds(String idStr, Map<String, HuishuiApiService.PresetItem> presetMap, boolean isLast) {
        if (idStr == null || idStr.isEmpty()) return null;
        double sum = 0;
        int cnt = 0;
        for (String id : idStr.split(",")) {
            HuishuiApiService.PresetItem v = presetMap.get(id.trim());
            if (v != null && !v.vals.isEmpty()) {
                sum += isLast ? v.vals.get(v.vals.size() - 1) : v.vals.get(0);
                cnt++;
            }
        }
        return cnt == 0 ? null : sum / cnt;
    }

    /** 多ID求和（蓄量，除以1000000转百万m³）。isLast=true 取尾值(当前)，false 取首值(昨日) */
    private Double sumByIds(String idStr, Map<String, HuishuiApiService.PresetItem> presetMap, boolean isLast) {
        if (idStr == null || idStr.isEmpty()) return null;
        double sum = 0;
        int cnt = 0;
        for (String id : idStr.split(",")) {
            HuishuiApiService.PresetItem v = presetMap.get(id.trim());
            if (v != null && !v.vals.isEmpty()) {
                double val = isLast ? v.vals.get(v.vals.size() - 1) : v.vals.get(0);
                sum += val / 1000000;
                cnt++;
            }
        }
        return cnt == 0 ? null : sum;
    }

    /** 库容公式 f(x) = a·x² + b·x + c */
    private Double calcCapacity(Double sw, Double a, Double b, Double c) {
        if (sw == null || a == null || b == null || c == null) return null;
        return a * sw * sw + b * sw + c;
    }

    /** 纳雨量 = (可调蓄库容[百万m³] + 排涝能力[万m³]÷100) ÷ (面积 × 径流系数2) × 1000 */
    private Double calcNyl(Double kr, Double plnl, Double area, Double jlxs2) {
        if (kr == null || plnl == null || area == null || jlxs2 == null || jlxs2 == 0) return null;
        return (kr + plnl / 100) / (area * jlxs2) * 1000;
    }

    /** 生成水位/蓄量过程数组 [{tm, upz, xsl}]，以水位时间序列为基准，蓄量按时间匹配 */
    private List<Map<String, Object>> buildProcess(String swIdStr, String krIdStr,
            Map<String, HuishuiApiService.PresetItem> presetMap) {
        List<Map<String, Object>> process = new ArrayList<>();
        if (swIdStr == null || swIdStr.isEmpty()) return process;

        HuishuiApiService.PresetItem swItem = presetMap.get(swIdStr.split(",")[0].trim());
        if (swItem == null) return process;

        // 蓄量按时间建索引
        Map<String, Double> krByTime = new HashMap<>();
        if (krIdStr != null && !krIdStr.isEmpty()) {
            HuishuiApiService.PresetItem krItem = presetMap.get(krIdStr.split(",")[0].trim());
            if (krItem != null) {
                for (int j = 0; j < krItem.times.size(); j++) {
                    krByTime.put(krItem.times.get(j), krItem.vals.get(j) / 1000000);
                }
            }
        }

        for (int i = 0; i < swItem.times.size(); i++) {
            Map<String, Object> p = new LinkedHashMap<>();
            String rawTm = swItem.times.get(i);
            String tm = formatTm(rawTm);
            p.put("tm", tm);
            p.put("upz", round(swItem.vals.get(i), 2));
            p.put("xsl", round(krByTime.get(rawTm), 1));
            process.add(p);
        }
        return process;
    }

    /** ISO8601 UTC时间(如 2026-08-21T00:05:00.000Z) → 北京时间 yyyy-MM-dd HH:mm:ss */
    private String formatTm(String isoTime) {
        if (isoTime == null) return null;
        try {
            java.time.Instant instant = java.time.Instant.parse(isoTime);
            java.time.ZonedDateTime bj = instant.atZone(java.time.ZoneId.of("Asia/Shanghai"));
            return bj.toLocalDateTime().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        } catch (Exception e) {
            return isoTime;
        }
    }

    /** 保留小数位（四舍五入） */
    private Double round(Double v, int scale) {
        if (v == null) return null;
        return new java.math.BigDecimal(v).setScale(scale, java.math.RoundingMode.HALF_UP).doubleValue();
    }

    /** 取某个输出项的时间（北京时间格式）。isLast=true 尾值(当前)，false 首值(昨日) */
    private String getTm(String idStr, Map<String, HuishuiApiService.PresetItem> presetMap, boolean isLast) {
        if (idStr == null || idStr.isEmpty()) return null;
        HuishuiApiService.PresetItem item = presetMap.get(idStr.split(",")[0].trim());
        if (item == null || item.times.isEmpty()) return null;
        String raw = isLast ? item.times.get(item.times.size() - 1) : item.times.get(0);
        return formatTm(raw);
    }
}
