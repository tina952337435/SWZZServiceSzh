package swzzmodeserver.workserver.controller.swzzrtsq;

import org.apache.commons.lang3.time.StopWatch;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import swzzmodeserver.tools.CommonUtills;
import swzzmodeserver.workserver.data.swzzrtsq.RTSQST_STBPRP_BData;
import swzzmodeserver.workserver.data.swzzrtsq.ST_RVAV_RData;
import swzzmodeserver.workserver.data.swzzrtsq.ST_RVEVS_RData;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_RVAV_RPojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_RVEVS_RPeriodCompareParam;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_RVEVS_RPeriodComparePojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_RVEVS_RPojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_RVEVS_RTopNParam;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_STBPRP_BPojo;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * SL323-2011 表90 河道水情极值表 (ST_RVEVS_R)
 * 提供按日极值（STTDRCD='1'）统计的站点水位排名
 */
@RestController
@RequestMapping("/SWZZ_RTSQ_ST_RVEVS_R")
public class ST_RVEVS_RController {

    @Autowired
    private ST_RVEVS_RData data;

    @Autowired
    private ST_RVAV_RData rvavData;

    @Autowired
    private RTSQST_STBPRP_BData stbprpBData;

    @Autowired
    private CommonUtills commonUtills;

    /**
     * 站点水位前N统计（数据源：日极值）
     * 每个站点各取日最高水位前 N 条，同时带出当日的日最低水位
     *
     * @param param stcd（站点，逗号分隔）/ topN（每站取几条）/ ranges（时间区间集合）
     * @return 按站点分组、站内按日最高水位降序的记录列表
     */
    @RequestMapping("/StationWaterTopN")
    public Map<String, Object> StationWaterTopN(@RequestBody ST_RVEVS_RTopNParam param) {
        StopWatch watch = new StopWatch();
        watch.start();

        int topN = (null == param.getTopN() || param.getTopN() <= 0) ? 10 : param.getTopN();

        List<String> stcdList = new ArrayList<>();
        if (null != param.getStcd() && !param.getStcd().trim().isEmpty()) {
            for (String s : param.getStcd().split(",")) {
                if (!s.trim().isEmpty()) {
                    stcdList.add(s.trim());
                }
            }
        }
        // 无站点时直接返回空，避免空 IN 条件误查全表
        if (stcdList.isEmpty()) {
            watch.stop();
            return commonUtills.returnJson("select", 0, new ArrayList<>());
        }

        List<ST_RVEVS_RTopNParam.TimeRange> ranges =
                (null == param.getRanges()) ? new ArrayList<>() : param.getRanges();

        List<ST_RVEVS_RPojo> userData = data.selectTopNExtreme(stcdList, ranges, topN);

        // 站名/水利片/行政分区 join
        List<ST_STBPRP_BPojo> listB = stbprpBData.selectList(stcdList, null);
        if (null == listB) {
            listB = new ArrayList<>();
        }

        List<ST_RVEVS_RPojo> result = new ArrayList<>();
        if (null != userData) {
            for (ST_RVEVS_RPojo u : userData) {
                ST_RVEVS_RPojo pojo = new ST_RVEVS_RPojo();
                pojo.setSTCD(u.getSTCD());
                pojo.setRN(u.getRN());
                pojo.setHTZ(u.getHTZ());
                pojo.setHTZTM(u.getHTZTM());
                pojo.setLTZ(u.getLTZ());
                pojo.setLTZTM(u.getLTZTM());
                for (ST_STBPRP_BPojo b : listB) {
                    if (null != b.getSTCD() && b.getSTCD().equals(u.getSTCD())) {
                        pojo.setSTNM(b.getSTNM());
                        pojo.setSLP(b.getSLP());
                        pojo.setADDVNM(b.getADDVNM());
                        break;
                    }
                }
                result.add(pojo);
            }
        }
        watch.stop();
        return commonUtills.returnJson("select", result.size(), result);
    }

    /**
     * 多年历史时段对比（数据源：日极值 + 日平均）
     *
     * <p>对每个站点 × 每个年份时段，输出一行：
     * <ul>
     *   <li>最高值/最高值时间：时段内各日极值 HTZ 的最大者及其 HTZTM（同值取最早出现）</li>
     *   <li>最低值/最低值时间：时段内各日极值 LTZ 的最小者及其 LTZTM（同值取最早出现）</li>
     *   <li>平均水位：时段内各日平均 AVZ 的算术平均</li>
     * </ul>
     * <p>日界为自然日 00:00:00 ~ 23:59:59；两张表均按 STTDRCD='1'（一日）取数，
     * IDTM 在 SQL 里减一天得到数据日期，保证极值与日均落在同一天。
     *
     * <p>ranges 里同一年若有多段（非汛期 = 1.1-5.31 + 10.1-12.31），按年归组合并为一行，
     * 极值/平均在合并后的全部日期上再统计；开始/结束时间列取该行所有段的首尾边界。
     *
     * @param param stcd（站点，逗号分隔）/ ranges（逐年时段集合，同一年可多段）
     * @return 每站每年一条记录（无数据的年份也保留空行，便于前端展示缺口）
     */
    @RequestMapping("/periodCompare")
    public Map<String, Object> periodCompare(@RequestBody ST_RVEVS_RPeriodCompareParam param) {
        StopWatch watch = new StopWatch();
        watch.start();

        List<String> stcdList = new ArrayList<>();
        if (null != param.getStcd() && !param.getStcd().trim().isEmpty()) {
            for (String s : param.getStcd().split(",")) {
                if (!s.trim().isEmpty()) {
                    stcdList.add(s.trim());
                }
            }
        }

        List<ST_RVEVS_RPeriodCompareParam.YearRange> ranges =
                (null == param.getRanges()) ? new ArrayList<>() : param.getRanges();

        // 无站点或无时段直接返回空，避免空 IN 条件误查全表
        if (stcdList.isEmpty() || ranges.isEmpty()) {
            watch.stop();
            return commonUtills.returnJson("select", 0, new ArrayList<>());
        }

        // 站名/水利片/行政分区 join
        Map<String, ST_STBPRP_BPojo> stMap = new LinkedHashMap<>();
        List<ST_STBPRP_BPojo> listB = stbprpBData.selectList(stcdList, null);
        if (null != listB) {
            for (ST_STBPRP_BPojo b : listB) {
                if (null != b.getSTCD()) {
                    stMap.putIfAbsent(b.getSTCD(), b);
                }
            }
        }

        List<ST_RVEVS_RPeriodComparePojo> result = new ArrayList<>();

        // 先按年份归组：同一年可能有多段（非汛期 = 1.1-5.31 + 10.1-12.31，不含汛期 6-9 月），
        // 多段合并成一行输出；一年一段时就是普通的逐年一行
        Map<String, List<ST_RVEVS_RPeriodCompareParam.YearRange>> segsByYear = new LinkedHashMap<>();
        for (ST_RVEVS_RPeriodCompareParam.YearRange range : ranges) {
            String y = (null == range.getYear()) ? "" : range.getYear();
            segsByYear.computeIfAbsent(y, k -> new ArrayList<>()).add(range);
        }

        for (Map.Entry<String, List<ST_RVEVS_RPeriodCompareParam.YearRange>> entry : segsByYear.entrySet()) {
            String year = entry.getKey();
            List<ST_RVEVS_RPeriodCompareParam.YearRange> segs = entry.getValue();
            // 按取数开始时间排序，保证多段顺序稳定
            segs.sort(Comparator.comparing(
                    (ST_RVEVS_RPeriodCompareParam.YearRange r) -> r.getStime() == null ? "" : r.getStime()));

            // 该年所有段的数据合并：段内每天一条，段之间日期不重叠
            Map<String, List<ST_RVEVS_RPojo>> exByStcd = new LinkedHashMap<>();
            Map<String, List<ST_RVAV_RPojo>> avByStcd = new LinkedHashMap<>();
            for (ST_RVEVS_RPeriodCompareParam.YearRange seg : segs) {
                List<ST_RVEVS_RPojo> exRows = data.selectExtremeCompareList(
                        stcdList, "1", seg.getStime(), seg.getEtime());
                if (null != exRows) {
                    for (ST_RVEVS_RPojo r : exRows) {
                        if (null == r.getSTCD()) {
                            continue;
                        }
                        exByStcd.computeIfAbsent(r.getSTCD(), k -> new ArrayList<>()).add(r);
                    }
                }

                List<ST_RVAV_RPojo> avRows = rvavData.selectCompareList(
                        stcdList, "1", seg.getStime(), seg.getEtime());
                if (null != avRows) {
                    for (ST_RVAV_RPojo r : avRows) {
                        if (null == r.getSTCD()) {
                            continue;
                        }
                        avByStcd.computeIfAbsent(r.getSTCD(), k -> new ArrayList<>()).add(r);
                    }
                }
            }

            // 开始/结束时间：取该行所有段的首尾边界（非汛期 = 1-01 00:00 ~ 12-31 23:59）
            ST_RVEVS_RPeriodCompareParam.YearRange firstSeg = segs.get(0);
            ST_RVEVS_RPeriodCompareParam.YearRange lastSeg = segs.get(segs.size() - 1);
            String dispBg = firstSeg.getStime();
            String dispEnd = lastSeg.getEtime();

            for (String stcd : stcdList) {
                ST_RVEVS_RPeriodComparePojo pojo = new ST_RVEVS_RPeriodComparePojo();
                pojo.setStcd(stcd);
                pojo.setYear(year);
                pojo.setBgTime(dispBg);
                pojo.setEndTime(dispEnd);

                ST_STBPRP_BPojo st = stMap.get(stcd);
                if (null != st) {
                    pojo.setStnm(st.getSTNM());
                }

                // 水位极值：最高取最大、最低取最小，同值取最早出现时间
                ST_RVEVS_RPojo maxRow = null;
                ST_RVEVS_RPojo minRow = null;
                for (ST_RVEVS_RPojo r : exByStcd.getOrDefault(stcd, Collections.emptyList())) {
                    if (null != r.getHTZ()
                            && (null == maxRow || r.getHTZ() > maxRow.getHTZ()
                            || (r.getHTZ().equals(maxRow.getHTZ())
                            && isEarlier(r.getHTZTM(), maxRow.getHTZTM())))) {
                        maxRow = r;
                    }
                    if (null != r.getLTZ()
                            && (null == minRow || r.getLTZ() < minRow.getLTZ()
                            || (r.getLTZ().equals(minRow.getLTZ())
                            && isEarlier(r.getLTZTM(), minRow.getLTZTM())))) {
                        minRow = r;
                    }
                }
                if (null != maxRow) {
                    pojo.setHtz(round2(maxRow.getHTZ()));
                    pojo.setHtztm(maxRow.getHTZTM());
                }
                if (null != minRow) {
                    pojo.setLtz(round2(minRow.getLTZ()));
                    pojo.setLtztm(minRow.getLTZTM());
                }

                // 平均水位：各段内所有日平均水位的算术平均
                List<String> avzList = new ArrayList<>();
                double avzSum = 0;
                for (ST_RVAV_RPojo r : avByStcd.getOrDefault(stcd, Collections.emptyList())) {
                    if (null == r.getAVZ()) {
                        continue;
                    }
                    avzList.add(String.valueOf(round2(r.getAVZ())));
                    avzSum += r.getAVZ();
                }
                if (!avzList.isEmpty()) {
                    pojo.setAvz(round2(avzSum / avzList.size()));
                    pojo.setAvzList(avzList);
                }

                result.add(pojo);
            }
        }

        watch.stop();
        return commonUtills.returnJson("select", result.size(), result);
    }

    /**
     * 时间先后比较（yyyy-MM-dd HH:mm:ss 字符串可直接字典序比较），空值排在最后
     */
    private boolean isEarlier(String t1, String t2) {
        if (t1 == null || t1.isEmpty()) {
            return false;
        }
        if (t2 == null || t2.isEmpty()) {
            return true;
        }
        return t1.compareTo(t2) < 0;
    }

    /**
     * 保留两位小数
     */
    private Double round2(double v) {
        return BigDecimal.valueOf(v).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }
}
