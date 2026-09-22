package swzzmodeserver.workserver.controller.swzzrtsq;

import org.apache.commons.lang3.time.StopWatch;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import swzzmodeserver.tools.ApiResult;
import swzzmodeserver.tools.ResultUtils;
import swzzmodeserver.workserver.data.swzzrtsq.RTSQST_STBPRP_BData;
import swzzmodeserver.workserver.data.swzzrtsq.ST_RVAV_RData;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_RVAV_RCompareMultiParam;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_RVAV_RCompareMultiPojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_RVAV_RCompareParam;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_RVAV_RComparePojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_RVAV_RPojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_STBPRP_BPojo;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 河道水情多日均值表 (ST_RVAV_R) 接口
 */
@RestController
@RequestMapping("/SWZZ_RTSQ_ST_RVAV_R")
public class ST_RVAV_RController {

    @Autowired
    private ST_RVAV_RData data;

    @Autowired
    private RTSQST_STBPRP_BData stbprpBData;

    /** 1 天秒数：日水量 = 日均流量(m³/s) × 86400(s) */
    private static final BigDecimal DAY_SECONDS = new BigDecimal("86400");

    /** 日界起点：水文日 8 时 */
    private static final String DAY_HOUR = "08:00:00";

    /**
     * 单站多年流量对比
     * <p>数据来源：ST_RVAV_R 日数据（STTDRCD=1，AVQ 日平均流量）。
     * 对每个站码 × 每个年份，返回对应月日区间内的日平均流量序列及统计值。
     */
    @RequestMapping("/compare")
    public ResultUtils compare(@RequestBody ST_RVAV_RCompareParam param) {
        StopWatch watch = new StopWatch();
        watch.start();

        List<String> stcdList = new ArrayList<>();
        if (param.getStcd() != null && !param.getStcd().trim().isEmpty()) {
            stcdList = Arrays.asList(param.getStcd().split(","));
        }

        // 时段类型：目前仅支持 day（对应 ST_RVAV_R.STTDRCD=1）
        String sttdrcd = "1";
        if (param.getDateKind() != null && !param.getDateKind().trim().isEmpty()) {
            if ("day".equalsIgnoreCase(param.getDateKind())) {
                sttdrcd = "1";
            }
        }

        String bgTm = param.getBgTm();
        String endTm = param.getEndTm();
        List<Integer> years = param.getYears();

        if (stcdList.isEmpty() || years == null || years.isEmpty()
                || bgTm == null || bgTm.trim().isEmpty()
                || endTm == null || endTm.trim().isEmpty()) {
            watch.stop();
            return new ResultUtils<>(null, "参数不完整", false, 0, watch.getTime());
        }

        // 站点信息（站名、经纬度）
        Map<String, ST_STBPRP_BPojo> stMap = new LinkedHashMap<>();
        List<ST_STBPRP_BPojo> stList = stbprpBData.selectList(stcdList, null);
        if (stList != null) {
            for (ST_STBPRP_BPojo st : stList) {
                if (st.getSTCD() != null) {
                    stMap.putIfAbsent(st.getSTCD(), st);
                }
            }
        }

        // 预取：年份 -> 站码 -> 日平均流量列表（每一年一条 SQL，避免逐站查询）
        // 数据日期在 SQL 里由 IDTM（截止时间）减一天得到，这里直接传要对比的月日区间。
        Map<Integer, Map<String, List<ST_RVAV_RPojo>>> yearData = new LinkedHashMap<>();
        for (Integer year : years) {
            String stime = year + "-" + bgTm + " 00:00:00";
            String etime = year + "-" + endTm + " 23:59:59";
            List<ST_RVAV_RPojo> rows = data.selectCompareList(stcdList, sttdrcd, stime, etime);
            Map<String, List<ST_RVAV_RPojo>> byStcd = rows == null ? Collections.emptyMap()
                    : rows.stream().collect(Collectors.groupingBy(ST_RVAV_RPojo::getSTCD));
            yearData.put(year, byStcd);
        }

        // 组装结果：站码外层、年份内层
        List<ST_RVAV_RComparePojo> result = new ArrayList<>();
        for (String stcd : stcdList) {
            ST_STBPRP_BPojo st = stMap.get(stcd);
            String stnm = st != null ? st.getSTNM() : null;
            Double lon = st != null ? st.getLGTD() : null;
            Double lat = st != null ? st.getLTTD() : null;

            for (Integer year : years) {
                List<ST_RVAV_RPojo> rows = yearData.get(year).get(stcd);
                if (rows == null) {
                    rows = Collections.emptyList();
                }
                rows.sort((a, b) -> {
                    String ta = a.getIDTM() == null ? "" : a.getIDTM();
                    String tb = b.getIDTM() == null ? "" : b.getIDTM();
                    return ta.compareTo(tb);
                });

                ST_RVAV_RComparePojo pojo = new ST_RVAV_RComparePojo();
                pojo.setStcd(stcd);
                pojo.setStnm(stnm);
                pojo.setLon(lon);
                pojo.setLat(lat);
                pojo.setYear(String.valueOf(year));
                pojo.setBgTime(year + "-" + bgTm + " " + DAY_HOUR);
                pojo.setEndTime(year + "-" + endTm + " " + DAY_HOUR);

                List<String> timeList = new ArrayList<>();
                List<String> dataList = new ArrayList<>();
                List<String> sumdataList = new ArrayList<>();
                double flowSum = 0;
                double max = Double.MIN_VALUE;
                double min = Double.MAX_VALUE;
                String maxTime = null;
                String minTime = null;
                BigDecimal volSum = BigDecimal.ZERO;

                for (ST_RVAV_RPojo r : rows) {
                    if (r.getAVQ() == null) {
                        continue;
                    }
                    double v = r.getAVQ();
                    // IDTM 已在 SQL 里减一天（即数据日期）
                    String date = r.getIDTM() != null ? r.getIDTM().substring(0, 10) : "";
                    timeList.add(date);
                    dataList.add(fmt(v));

                    BigDecimal vol = BigDecimal.valueOf(v).multiply(DAY_SECONDS);
                    sumdataList.add(vol.stripTrailingZeros().toPlainString());
                    volSum = volSum.add(vol);

                    flowSum += v;
                    if (v > max) {
                        max = v;
                        maxTime = date;
                    }
                    if (v < min) {
                        min = v;
                        minTime = date;
                    }
                }

                pojo.setTimeList(timeList);
                pojo.setDataList(dataList);
                pojo.setSumdataList(sumdataList);

                if (!dataList.isEmpty()) {
                    pojo.setMax(round2(max));
                    pojo.setMin(round2(min));
                    pojo.setAvg(round2(flowSum / dataList.size()));
                    pojo.setCz(round2(max - min));
                    pojo.setMaxTime(toTime(maxTime));
                    pojo.setMinTime(toTime(minTime));
                    pojo.setSum(volSum.setScale(2, RoundingMode.HALF_UP).doubleValue());
                }

                result.add(pojo);
            }
        }

        watch.stop();
        if (result.size() > 0) {
            return new ResultUtils<>(result, "操作成功", true, result.size(), watch.getTime());
        } else {
            return new ResultUtils<>(result, "操作成功", false, result.size(), watch.getTime());
        }
    }

    /**
     * 多站同期流量对比
     * <p>数据来源：ST_RVAV_R 日数据（STTDRCD=1，AVQ 日平均流量）。
     * 对每个站码返回指定日期区间内的日平均流量序列及统计值。
     */
    @RequestMapping("/compareMulti")
    public ApiResult<List<ST_RVAV_RCompareMultiPojo>> compareMulti(@RequestBody ST_RVAV_RCompareMultiParam param) {
        List<String> stcds = param.getStcds();
        String bgTime = param.getBgTime();
        String endTime = param.getEndTime();

        if (stcds == null || stcds.isEmpty()
                || bgTime == null || bgTime.trim().isEmpty()
                || endTime == null || endTime.trim().isEmpty()) {
            return ApiResult.fail("参数不完整");
        }

        String stime = bgTime + " 00:00:00";
        String etime = endTime + " 23:59:59";

        // 站点信息（站名）
        Map<String, ST_STBPRP_BPojo> stMap = new LinkedHashMap<>();
        List<ST_STBPRP_BPojo> stList = stbprpBData.selectList(stcds, null);
        if (stList != null) {
            for (ST_STBPRP_BPojo st : stList) {
                if (st.getSTCD() != null) {
                    stMap.putIfAbsent(st.getSTCD(), st);
                }
            }
        }

        // 日平均流量（IDTM 已在 SQL 里减一天，即数据日期）
        List<ST_RVAV_RPojo> rows = data.selectCompareList(stcds, "1", stime, etime);
        Map<String, List<ST_RVAV_RPojo>> byStcd = rows == null ? Collections.emptyMap()
                : rows.stream().collect(Collectors.groupingBy(ST_RVAV_RPojo::getSTCD));

        List<ST_RVAV_RCompareMultiPojo> result = new ArrayList<>();
        for (String stcd : stcds) {
            ST_STBPRP_BPojo st = stMap.get(stcd);
            List<ST_RVAV_RPojo> list = byStcd.get(stcd);
            if (list == null) {
                list = Collections.emptyList();
            }
            list.sort((a, b) -> {
                String ta = a.getIDTM() == null ? "" : a.getIDTM();
                String tb = b.getIDTM() == null ? "" : b.getIDTM();
                return ta.compareTo(tb);
            });

            ST_RVAV_RCompareMultiPojo pojo = new ST_RVAV_RCompareMultiPojo();
            pojo.setStcd(stcd);
            pojo.setStnm(st != null ? st.getSTNM() : null);
            pojo.setPasttime(0);
            pojo.setWarnday(0);
            pojo.setWarncount(0);

            List<String> timeList = new ArrayList<>();
            List<String> dataList = new ArrayList<>();
            double flowSum = 0;
            double max = Double.MIN_VALUE;
            double min = Double.MAX_VALUE;
            String maxTime = null;
            String minTime = null;

            for (ST_RVAV_RPojo r : list) {
                if (r.getAVQ() == null) {
                    continue;
                }
                double v = r.getAVQ();
                String date = r.getIDTM() != null ? r.getIDTM().substring(0, 10) : "";
                timeList.add(date);
                dataList.add(fmt(v));
                flowSum += v;
                if (v > max) {
                    max = v;
                    maxTime = date;
                }
                if (v < min) {
                    min = v;
                    minTime = date;
                }
            }

            pojo.setTimeList(timeList);
            pojo.setDataList(dataList);

            if (!dataList.isEmpty()) {
                pojo.setMax(round2(max));
                pojo.setMin(round2(min));
                pojo.setAvg(round2(flowSum / dataList.size()));
                pojo.setCz(round2(max - min));
                pojo.setMaxTime(toTime(maxTime));
                pojo.setMinTime(toTime(minTime));
            }

            result.add(pojo);
        }

        return ApiResult.ok(result);
    }

    /**
     * 数字转字符串：去掉末尾多余的 0，避免科学计数法
     */
    private String fmt(double v) {
        return BigDecimal.valueOf(v).stripTrailingZeros().toPlainString();
    }

    /**
     * 保留两位小数
     */
    private Double round2(double v) {
        return BigDecimal.valueOf(v).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    /**
     * 日期转 8 时时间戳（yyyy-MM-dd -> yyyy-MM-dd 08:00:00）
     */
    private String toTime(String date) {
        if (date == null || date.isEmpty()) {
            return null;
        }
        return date + " " + DAY_HOUR;
    }
}
