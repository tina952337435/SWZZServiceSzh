package swzzmodeserver.workserver.controller.swzzrtsq;

import org.apache.commons.lang3.time.StopWatch;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import swzzmodeserver.tools.ColumnName;
import swzzmodeserver.tools.CommonUtills;
import swzzmodeserver.tools.ResultUtils;
import swzzmodeserver.workserver.data.swzzrtsq.RTSQST_STBPRP_BData;
import swzzmodeserver.workserver.data.swzzrtsq.ST_PSTAT_RData;
import swzzmodeserver.workserver.data.swzzrtsq.ST_STBPRP_B_QUData;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_PSTAT_RPojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_STBPRP_BPojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.MultiYearRainAnalysisPojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_STBPRP_B_QUPojo;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * 全市暴雨日统计
 *
 * 定义：某一天只要有一个站的日雨量 >= 50mm，即为一个暴雨日。
 * 日雨量取自统计表 ST_PSTAT_R（STTDRCD='1'，即一日），口径为水文日（08:00-08:00），
 * selectListDay 已将 IDTM 还原为水文日当天 08:00。
 *
 * 传参（POST，JSON body）：
 *   stime：开始时间 yyyy-MM-dd HH:mm:ss
 *   etime：结束时间 yyyy-MM-dd HH:mm:ss
 *   pid：片区编号，可逗号分隔多个
 *
 * 返回 data 内包含：
 *   list    暴雨日列表（按日期升序），每项含 tm(日期)/count(当日达标站数)/maxDrp(当日最大日雨量)/maxStnm(当日最大站名)
 *   summary 汇总：stormDayCount(暴雨日总数)/maxDrp(最大日雨量)/maxStnm(最大日雨量站名)/maxTime(发生时间)
 */
@RestController("RtsqRainStormDayController")
@RequestMapping("/SWZZ_RTSQ_RAINSTORMDAY")
public class RainStormDayController {

    /** 暴雨日判定阈值：日雨量 >= 50mm */
    private static final double STORM_DAY_THRESHOLD = 50.0;

    /** 雨日判定阈值：日雨量 >= 0.1mm */
    private static final double RAIN_DAY_THRESHOLD = 0.1;

    @Autowired
    private ST_STBPRP_B_QUData quData;

    @Autowired
    private ST_PSTAT_RData data;

    @Autowired
    private RTSQST_STBPRP_BData stbprpBData;

    @RequestMapping("/cityStormDay")
    public ResultUtils cityStormDay(@RequestBody ColumnName param) {
        StopWatch watch = new StopWatch();
        watch.start();

        String stime = "", etime = "";
        // pid 可选，不传默认全市根节点
        String PID = "201901101419326076-1-1";
        if (param.getStime() != null) {
            stime = param.getStime();
        }
        if (param.getEtime() != null) {
            etime = param.getEtime();
        }
        if (!CommonUtills.isEmpty(param.getPid())) {
            PID = param.getPid();
        }

        // 根据 pid 解析站码
        List<String> stcdList = new ArrayList<>();
        if (!CommonUtills.isEmpty(PID)) {
            List<String> pidList = Arrays.asList(PID.split(","));
            List<ST_STBPRP_B_QUPojo> quList = quData.queryList(null, null, null, pidList);
            if (quList != null) {
                for (ST_STBPRP_B_QUPojo quPojo : quList) {
                    if (quPojo.getSTCD() != null) {
                        stcdList.add(quPojo.getSTCD());
                    }
                }
            }
        }
        if (stcdList.isEmpty()) {
            watch.stop();
            return new ResultUtils<>(new HashMap<>(), "未查询到片区站点配置", false, 0, watch.getTime());
        }

        // 查询逐站日雨量（ST_PSTAT_R，STTDRCD='1'，IDTM 已还原为水文日当天 08:00）
        List<ST_PSTAT_RPojo> dayList = data.selectListDay(stcdList, stime, etime,
                Collections.singletonList("1"));

        // 站码 -> 站名/行政区/水利片
        Map<String, String> stnmMap = new HashMap<>();
        Map<String, String> addvnmMap = new HashMap<>();
        Map<String, String> slpMap = new HashMap<>();
        List<ST_STBPRP_BPojo> stbList = stbprpBData.selectList(stcdList, null);
        if (stbList != null) {
            for (ST_STBPRP_BPojo b : stbList) {
                if (b.getSTCD() != null) {
                    stnmMap.put(b.getSTCD(), b.getSTNM());
                    addvnmMap.put(b.getSTCD(), b.getADDVNM());
                    slpMap.put(b.getSTCD(), b.getSLP());
                }
            }
        }

        // 按天聚合：保留当日最大日雨量、达到暴雨标准的站数、最大站
        // 同时记录整个时段内单站最大日雨量（用于汇总）
        Map<String, DayStat> dayMap = new TreeMap<>();
        double globalMaxDrp = 0.0;
        String globalMaxStcd = null;
        String globalMaxTime = null;
        if (dayList != null) {
            for (ST_PSTAT_RPojo p : dayList) {
                if (p.getIDTM() == null || p.getACCP() == null || p.getIDTM().length() < 10) {
                    continue;
                }
                if (p.getACCP() > globalMaxDrp) {
                    globalMaxDrp = p.getACCP();
                    globalMaxStcd = p.getSTCD();
                    globalMaxTime = p.getIDTM();
                }
                String day = p.getIDTM().substring(0, 10);
                DayStat stat = dayMap.get(day);
                if (stat == null) {
                    stat = new DayStat(day);
                    dayMap.put(day, stat);
                }
                if (p.getACCP() > stat.maxDrp) {
                    stat.maxDrp = p.getACCP();
                    stat.maxStcd = p.getSTCD();
                }
                if (p.getACCP() >= STORM_DAY_THRESHOLD) {
                    stat.stormCount++;
                }
            }
        }

        // 只保留暴雨日，并填充站名
        List<Map<String, Object>> list = new ArrayList<>();
        int stormDayCount = 0;
        for (DayStat stat : dayMap.values()) {
            if (stat.stormCount == 0) {
                continue;
            }
            stormDayCount++;
            Map<String, Object> item = new HashMap<>();
            item.put("tm", stat.tm);
            item.put("count", stat.stormCount);
            item.put("maxDrp", round1(stat.maxDrp));
            item.put("maxStnm", stat.maxStcd == null ? null : stnmMap.get(stat.maxStcd));
            item.put("maxAddvnm", stat.maxStcd == null ? null : addvnmMap.get(stat.maxStcd));
            item.put("maxSlp", stat.maxStcd == null ? null : slpMap.get(stat.maxStcd));
            list.add(item);
        }

        // 汇总
        Map<String, Object> summary = new HashMap<>();
        summary.put("stormDayCount", stormDayCount);
        summary.put("maxDrp", globalMaxDrp > 0 ? round1(globalMaxDrp) : null);
        summary.put("maxStnm", globalMaxStcd == null ? null : stnmMap.get(globalMaxStcd));
        summary.put("maxAddvnm", globalMaxStcd == null ? null : addvnmMap.get(globalMaxStcd));
        summary.put("maxSlp", globalMaxStcd == null ? null : slpMap.get(globalMaxStcd));
        summary.put("maxTime", globalMaxTime);

        Map<String, Object> dataMap = new HashMap<>();
        dataMap.put("list", list);
        dataMap.put("summary", summary);

        watch.stop();
        if (list.size() > 0) {
            return new ResultUtils<>(dataMap, "操作成功", true, list.size(), watch.getTime());
        } else {
            return new ResultUtils<>(dataMap, "操作成功", false, list.size(), watch.getTime());
        }
    }

    /**
     * 单站多年降雨分析
     *
     * 与 cityStormDay 同用统计表 ST_PSTAT_R（STTDRCD='1'，即一日）作为数据源，
     * 口径为水文日（08:00-08:00），selectListDay 已还原 IDTM 为水文日当天 08:00。
     *
     * 传参（POST，JSON body）：
     *   stcd：站码（单站）
     *   years：年份列表，如 [2025,2026]
     *   bgTime：开始日期 MM-dd，如 09-13
     *   endTime：结束日期 MM-dd，如 09-14
     *
     * 返回 data 内：
     *   years 年份列表（列头）
     *   list  逐日对比行：tm(日期 MM-dd)/{年份}雨量/max(最大值)/avg(平均值)
     *         无数据的年份列为 null 且不参与 max/avg；某天所有年份都无数据（如当天）则整行不返回
     */
    @RequestMapping("/multiYearRainAnalysis")
    public ResultUtils multiYearRainAnalysis(@RequestBody MultiYearRainAnalysisPojo param) {
        StopWatch watch = new StopWatch();
        watch.start();

        String stcd = param.getStcd();
        List<Integer> years = param.getYears();
        String bgTime = param.getBgTime();
        String endTime = param.getEndTime();

        if (CommonUtills.isEmpty(stcd) || years == null || years.isEmpty()
                || CommonUtills.isEmpty(bgTime) || CommonUtills.isEmpty(endTime)) {
            watch.stop();
            return new ResultUtils<>(new HashMap<>(), "参数不能为空", false, 0, watch.getTime());
        }

        List<String> stcdList = new ArrayList<>();
        stcdList.add(stcd.trim());

        DateTimeFormatter ymdFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        DateTimeFormatter mdFmt = DateTimeFormatter.ofPattern("MM-dd");

        // 生成日期轴（MM-dd，跨年自动回绕）
        LocalDate axisStart = LocalDate.parse("2000-" + bgTime, ymdFmt);
        LocalDate axisEnd = LocalDate.parse("2000-" + endTime, ymdFmt);
        if (axisEnd.isBefore(axisStart)) {
            axisEnd = axisEnd.plusYears(1);
        }
        List<String> mdAxis = new ArrayList<>();
        for (LocalDate d = axisStart; !d.isAfter(axisEnd); d = d.plusDays(1)) {
            mdAxis.add(d.format(mdFmt));
        }

        // 按年份查询日雨量，构建 年份 -> (MM-dd -> 雨量)
        Map<String, Map<String, Double>> yearDrpMap = new LinkedHashMap<>();
        for (Integer year : years) {
            LocalDate start = LocalDate.parse(year + "-" + bgTime, ymdFmt);
            LocalDate end = LocalDate.parse(year + "-" + endTime, ymdFmt);
            if (end.isBefore(start)) {
                end = end.plusYears(1);
            }
            String stime = start.format(ymdFmt) + " 00:00:00";
            String etime = end.format(ymdFmt) + " 23:59:59";
            List<ST_PSTAT_RPojo> dayList = data.selectListDay(stcdList, stime, etime,
                    Collections.singletonList("1"));
            Map<String, Double> mdDrp = new HashMap<>();
            if (dayList != null) {
                for (ST_PSTAT_RPojo p : dayList) {
                    if (p.getIDTM() != null && p.getIDTM().length() >= 10) {
                        mdDrp.put(p.getIDTM().substring(5, 10), round1(p.getACCP() == null ? 0.0 : p.getACCP()));
                    }
                }
            }
            yearDrpMap.put(String.valueOf(year), mdDrp);
        }

        // 构建结果行：日期、各年份雨量、最大值、平均值
        // 无数据的年份（如当天尚未结束，ST_PSTAT_R 中无日记录）不参与统计，也不计 0
        List<Map<String, Object>> list = new ArrayList<>();
        for (String md : mdAxis) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("tm", md);
            double max = 0.0;
            double sum = 0.0;
            int cnt = 0;
            for (Integer year : years) {
                Double v = yearDrpMap.get(String.valueOf(year)).get(md);
                if (v == null) {
                    row.put(String.valueOf(year), null);
                } else {
                    row.put(String.valueOf(year), v);
                    max = Math.max(max, v);
                    sum += v;
                    cnt++;
                }
            }
            // 当天所有年份都无数据（如今天），不统计该日期
            if (cnt == 0) {
                continue;
            }
            row.put("max", round1(max));
            row.put("avg", round1(sum / cnt));
            list.add(row);
        }

        List<String> yearStrs = new ArrayList<>();
        for (Integer year : years) {
            yearStrs.add(String.valueOf(year));
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("years", yearStrs);
        result.put("list", list);

        watch.stop();
        if (list.size() > 0) {
            return new ResultUtils<>(result, "操作成功", true, list.size(), watch.getTime());
        } else {
            return new ResultUtils<>(result, "操作成功", false, list.size(), watch.getTime());
        }
    }

    /**
     * 逐站暴雨日统计
     *
     * 定义（与全市暴雨日统计口径一致，逐站分别计算）：
     *   暴雨日：日雨量 >= 50mm 的天数
     *   暴雨量：暴雨日（>=50mm）的日雨量合计
     *   雨日：  日雨量 >= 0.1mm 的天数
     *   累计雨量：时段内所有日雨量合计
     * 日雨量取自统计表 ST_PSTAT_R（STTDRCD='1'，即一日），口径为水文日（08:00-08:00），
     * selectListDay 已将 IDTM 还原为水文日当天 08:00。
     *
     * 传参（POST，JSON body）：
     *   stcd：站码，可逗号分隔多个；为空时回退用 pid 解析片区站点
     *   stime：开始时间 yyyy-MM-dd HH:mm:ss
     *   etime：结束时间 yyyy-MM-dd HH:mm:ss
     *
     * 返回 data 内每项：
     *   stcd(站码)/stnm(站名)/stormDrp(暴雨量)/stormDays(暴雨日)/rainDays(雨日)/totalDrp(累计雨量)
     */
    @RequestMapping("/stationStormDay")
    public ResultUtils stationStormDay(@RequestBody ColumnName param) {
        StopWatch watch = new StopWatch();
        watch.start();

        String stime = param.getStime() == null ? "" : param.getStime();
        String etime = param.getEtime() == null ? "" : param.getEtime();

        // 站码：优先取 stcd（逗号分隔多个），为空时回退用 pid 解析片区站点
        List<String> stcdList = new ArrayList<>();
        String stcdStr = param.getStcd();
        if (!CommonUtills.isEmpty(stcdStr)) {
            for (String s : stcdStr.split(",")) {
                s = s.trim();
                if (!s.isEmpty()) {
                    stcdList.add(s);
                }
            }
        } else {
            String PID = "201901101419326076-1-1";
            if (!CommonUtills.isEmpty(param.getPid())) {
                PID = param.getPid();
            }
            List<String> pidList = Arrays.asList(PID.split(","));
            List<ST_STBPRP_B_QUPojo> quList = quData.queryList(null, null, null, pidList);
            if (quList != null) {
                for (ST_STBPRP_B_QUPojo quPojo : quList) {
                    if (quPojo.getSTCD() != null) {
                        stcdList.add(quPojo.getSTCD());
                    }
                }
            }
        }
        if (stcdList.isEmpty()) {
            watch.stop();
            return new ResultUtils<>(new ArrayList<>(), "未查询到站点配置", false, 0, watch.getTime());
        }

        // 站码 -> 站名
        Map<String, String> stnmMap = new HashMap<>();
        List<ST_STBPRP_BPojo> stbList = stbprpBData.selectList(stcdList, null);
        if (stbList != null) {
            for (ST_STBPRP_BPojo b : stbList) {
                if (b.getSTCD() != null) {
                    stnmMap.put(b.getSTCD(), b.getSTNM());
                }
            }
        }

        // 查询逐站日雨量（ST_PSTAT_R，STTDRCD='1'）
        List<ST_PSTAT_RPojo> dayList = data.selectListDay(stcdList, stime, etime,
                Collections.singletonList("1"));

        // 逐站聚合（按传入顺序返回，无数据的站也返回，各项为 0）
        Map<String, StationStat> statMap = new LinkedHashMap<>();
        for (String stcd : stcdList) {
            statMap.put(stcd, new StationStat(stcd));
        }
        if (dayList != null) {
            for (ST_PSTAT_RPojo p : dayList) {
                if (p.getSTCD() == null || p.getACCP() == null) {
                    continue;
                }
                StationStat stat = statMap.get(p.getSTCD());
                if (stat == null) {
                    stat = new StationStat(p.getSTCD());
                    statMap.put(p.getSTCD(), stat);
                }
                double accp = p.getACCP();
                stat.totalDrp += accp;
                if (accp >= STORM_DAY_THRESHOLD) {
                    stat.stormDays++;
                    stat.stormDrp += accp;
                }
                if (accp >= RAIN_DAY_THRESHOLD) {
                    stat.rainDays++;
                }
            }
        }

        List<Map<String, Object>> list = new ArrayList<>();
        for (StationStat stat : statMap.values()) {
            Map<String, Object> item = new HashMap<>();
            item.put("stcd", stat.stcd);
            item.put("stnm", stnmMap.get(stat.stcd));
            item.put("stormDrp", round1(stat.stormDrp));
            item.put("stormDays", stat.stormDays);
            item.put("rainDays", stat.rainDays);
            item.put("totalDrp", round1(stat.totalDrp));
            list.add(item);
        }

        watch.stop();
        if (list.size() > 0) {
            return new ResultUtils<>(list, "操作成功", true, list.size(), watch.getTime());
        } else {
            return new ResultUtils<>(list, "操作成功", false, list.size(), watch.getTime());
        }
    }

    /**
     * 单站逐日雨量明细（暴雨日 / 雨日 点击钻取）
     *
     * 传参（POST，JSON body）：
     *   stcd：站码，可逗号分隔多个（通常传单站）
     *   stime：开始时间 yyyy-MM-dd HH:mm:ss
     *   etime：结束时间 yyyy-MM-dd HH:mm:ss
     *
     * 返回 data 为列表（按日期升序），每项：
     *   tm(日期 yyyy-MM-dd)/drp(日雨量 mm)
     * 前端按阈值自行过滤：暴雨日 drp>=50，雨日 drp>=0.1。
     */
    @RequestMapping("/stationDayDetail")
    public ResultUtils stationDayDetail(@RequestBody ColumnName param) {
        StopWatch watch = new StopWatch();
        watch.start();

        String stime = param.getStime() == null ? "" : param.getStime();
        String etime = param.getEtime() == null ? "" : param.getEtime();

        // 站码：单站为主，兼容逗号分隔多个
        List<String> stcdList = new ArrayList<>();
        String stcdStr = param.getStcd();
        if (!CommonUtills.isEmpty(stcdStr)) {
            for (String s : stcdStr.split(",")) {
                s = s.trim();
                if (!s.isEmpty()) {
                    stcdList.add(s);
                }
            }
        }
        if (stcdList.isEmpty()) {
            watch.stop();
            return new ResultUtils<>(new ArrayList<>(), "缺少站码 stcd", false, 0, watch.getTime());
        }

        // 查询逐站日雨量（ST_PSTAT_R，STTDRCD='1'，IDTM 已还原为水文日 08:00，按日期升序）
        List<ST_PSTAT_RPojo> dayList = data.selectListDay(stcdList, stime, etime,
                Collections.singletonList("1"));

        List<Map<String, Object>> list = new ArrayList<>();
        if (dayList != null) {
            for (ST_PSTAT_RPojo p : dayList) {
                if (p.getIDTM() == null || p.getACCP() == null || p.getIDTM().length() < 10) {
                    continue;
                }
                Map<String, Object> item = new HashMap<>();
                item.put("tm", p.getIDTM().substring(0, 10));
                item.put("drp", round1(p.getACCP()));
                list.add(item);
            }
        }

        watch.stop();
        if (list.size() > 0) {
            return new ResultUtils<>(list, "操作成功", true, list.size(), watch.getTime());
        } else {
            return new ResultUtils<>(list, "操作成功", false, list.size(), watch.getTime());
        }
    }

    private Double round1(double v) {
        return BigDecimal.valueOf(v).setScale(1, RoundingMode.HALF_UP).doubleValue();
    }

    private static class DayStat {
        String tm;
        int stormCount = 0;
        double maxDrp = 0.0;
        String maxStcd;

        DayStat(String tm) {
            this.tm = tm;
        }
    }

    private static class StationStat {
        String stcd;
        int stormDays = 0;
        double stormDrp = 0.0;
        int rainDays = 0;
        double totalDrp = 0.0;

        StationStat(String stcd) {
            this.stcd = stcd;
        }
    }
}
