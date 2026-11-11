package swzzmodeserver.workserver.server.swzzrtsq;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import swzzmodeserver.workserver.data.swzzrtsq.RTSQST_RVFCCH_BData;
import swzzmodeserver.workserver.data.swzzrtsq.RTSQST_STBPRP_BData;
import swzzmodeserver.workserver.data.swzzrtsq.RTSQST_TIDE_RData;
import swzzmodeserver.workserver.data.swzzrtsq.RTSQST_STBPRP_B_STCDData;
import swzzmodeserver.workserver.data.swzzrtsq.ST_RIVER_RData;
import swzzmodeserver.workserver.data.swzzrtsq.ST_RVEVS_RData;
import swzzmodeserver.workserver.data.swzzrtsq.ST_STBPRP_B_QUData;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_RIVER_RPojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_RVFCCH_BPojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_RVEVS_RPojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_STBPRP_BPojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_TIDE_RPojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_STBPRP_B_QUPojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_STBPRP_B_STCDPojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.TideTjPojo;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 潮位统计：按站点分组(pid)统计时段(stime~etime)内潮位/水位特征。
 *
 * <p>数据来源（按站类型区分，ST_STBPRP_B_STCD.TAB='st_tide_r' 为潮位站，否则内河站）：
 * <ul>
 *   <li>潮位站：ST_TIDE_R，HLTDMK 标记高低潮（1=高高潮、2=低高潮、3=高低潮、4=低低潮），
 *       最高/最低潮位、平均高潮位、超警戒次数、潮警天数、平均水位（全时段平均）均由此表算</li>
 *   <li>内河站：ST_RIVER_R（Z 水位序列，算最高/最低水位、平均水位），
 *       ST_RVEVS_R（日极值 HTZ，算超警戒次数/潮警天数，超一天算一次）</li>
 *   <li>警戒水位：ST_RVFCCH_B.WRZ（两站通用）</li>
 * </ul>
 */
@Service
public class TideTjServer {

    @Autowired
    private ST_STBPRP_B_QUData quData;

    @Autowired
    private RTSQST_STBPRP_B_STCDData stcdData;

    @Autowired
    private RTSQST_RVFCCH_BData rvfcchData;

    @Autowired
    private RTSQST_STBPRP_BData stbprpBData;

    @Autowired
    private RTSQST_TIDE_RData rtsqstTideRData;

    @Autowired
    private ST_RIVER_RData stRiverRData;

    @Autowired
    private ST_RVEVS_RData stRvevsRData;

    /**
     * 警戒水位兜底：个别站在 ST_RVFCCH_B 无记录。
     * 横沙民星(62701600) 用同一站点的旧站码横沙新民(62701620) 的警戒水位 2.40m。
     */
    private static final Map<String, Double> WRZ_FALLBACK = new HashMap<>();

    static {
        WRZ_FALLBACK.put("62701600", 2.40);
    }

    public List<TideTjPojo> selectTideTj(String pid, String stime, String etime) {
        // 1. 站点分组 -> 站码/站名
        List<ST_STBPRP_B_QUPojo> quList = quData.selectList("", "", null, pid, null);
        if (quList == null || quList.isEmpty()) {
            return new ArrayList<>();
        }
        List<String> stcdList = quList.stream()
                .map(ST_STBPRP_B_QUPojo::getSTCD)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        return selectTideTjByStcds(stcdList, stime, etime);
    }

    /**
     * 直接按站码列表计算潮位统计（不按 PID 分组）。
     * 月报「潮（水）位详述文字」用：代表站是硬编码站码，不在表3 的 PID 分组里，需直接按站码算。
     */
    public List<TideTjPojo> selectTideTjByStcds(List<String> stcdList, String stime, String etime) {
        return selectTideTjByStcds(stcdList, stime, etime, false);
    }

    /**
     * 直接按站码列表计算潮位统计。
     *
     * @param dailyExtreme 内河站（非 ST_TIDE_R 站）的最高/最低水位是否取整编日极值 ST_RVEVS_R，
     *                     而不是 5 分钟过程数据的极值。报告类（汛期报）需要与整编成果一致时置 true；
     *                     过程数据偶有传感器跳变（如崇明新城 2026-06-20 02:55 出现 3.78m，
     *                     而整编日最高只有 3.14m），取过程极值会与整编成果对不上。
     */
    public List<TideTjPojo> selectTideTjByStcds(List<String> stcdList, String stime, String etime, boolean dailyExtreme) {
        List<TideTjPojo> result = new ArrayList<>();
        if (stcdList == null || stcdList.isEmpty()) {
            return result;
        }

        // 2. 站点 -> TAB（区分潮位站/内河站）。只查 TYPE=1 的水位站；ST_STBPRP_B_STCD 是联合主键，
        //    一个站可能多行，只要任意一行 TAB=st_tide_r 即视为潮位站，避免被其它行覆盖。
        Set<String> tideStcdSet = new HashSet<>();
        for (ST_STBPRP_B_STCDPojo p : stcdData.selectList(stcdList, Arrays.asList("1"), null)) {
            if (p.getSTCD() != null && "st_tide_r".equalsIgnoreCase(p.getTAB())) {
                tideStcdSet.add(p.getSTCD());
            }
        }

        // 3. 河道水情特征值（警戒/保证水位、历史最高水位）
        Map<String, ST_RVFCCH_BPojo> rvfcchMap = new HashMap<>();
        for (ST_RVFCCH_BPojo p : rvfcchData.selectList(null)) {
            if (p.getSTCD() != null) {
                rvfcchMap.put(p.getSTCD(), p);
            }
        }

        // 流域名称 BSNM + 站名 STNM（直接按站码算时，站名从 ST_STBPRP_B 取）
        Map<String, String> bsnmMap = new HashMap<>();
        Map<String, String> stnmMap = new HashMap<>();
        for (ST_STBPRP_BPojo p : stbprpBData.selectList(stcdList, null)) {
            if (p.getSTCD() != null) {
                if (p.getBSNM() != null) {
                    bsnmMap.put(p.getSTCD(), p.getBSNM());
                }
                if (p.getSTNM() != null) {
                    stnmMap.put(p.getSTCD(), p.getSTNM());
                }
            }
        }

        List<String> tideStcd = stcdList.stream().filter(tideStcdSet::contains).collect(Collectors.toList());
        List<String> riverStcd = stcdList.stream().filter(s -> !tideStcdSet.contains(s)).collect(Collectors.toList());

        // 4. 取数
        // 潮位站：ST_TIDE_R（TM 为实际时间，无需偏移）
        List<ST_TIDE_RPojo> tideList = tideStcd.isEmpty() ? Collections.emptyList()
                : rtsqstTideRData.selectTideList(tideStcd, stime, etime);
        // 内河站：ST_RIVER_R 水位序列（TM 为实际时间）
        List<ST_RIVER_RPojo> riverList = riverStcd.isEmpty() ? Collections.emptyList()
                : stRiverRData.selectListByTime(riverStcd, stime, etime);
        // 内河站：ST_RVEVS_R 日极值（IDTM 为次日零点，故边界 +1 天）
        String stimePlus1 = plusOneDay(stime);
        String etimePlus1 = plusOneDay(etime);
        List<ST_RVEVS_RPojo> evsList = riverStcd.isEmpty() ? Collections.emptyList()
                : stRvevsRData.selectListByStcdAndPeriodAndTime(riverStcd, "1", stimePlus1, etimePlus1);

        for (String stcd : stcdList) {
            TideTjPojo dto = new TideTjPojo();
            dto.setSTCD(stcd);
            dto.setSTNM(stnmMap.get(stcd));
            dto.setBSNM(bsnmMap.get(stcd));

            ST_RVFCCH_BPojo rvfcch = rvfcchMap.get(stcd);
            Double wrz = rvfcch != null ? rvfcch.getWRZ() : null;
            if (wrz == null) {
                // 个别站（如横沙民星 62701600）在 ST_RVFCCH_B 无记录，用同一站点的旧站码口径补齐
                wrz = WRZ_FALLBACK.get(stcd);
            }
            Double grz = rvfcch != null ? rvfcch.getGRZ() : null;
            boolean hasWrz = wrz != null;
            if (wrz != null) {
                dto.setWRZ(round(wrz));
            }
            if (grz != null) {
                dto.setGRZ(round(grz));
            }
            if (rvfcch != null && rvfcch.getOBHTZ() != null) {
                dto.setOBHTZ(round(rvfcch.getOBHTZ()));
                dto.setOBHTZTM(rvfcch.getOBHTZTM());
            }
            // IVHZ 是含本年度的历史极值：本年刷新过记录时它等于本时段最高值，OBHTZ 才是刷新前的记录
            if (rvfcch != null && rvfcch.getIVHZ() != null) {
                dto.setIVHZ(round(rvfcch.getIVHZ()));
                dto.setIVHZTM(rvfcch.getIVHZTM());
            }

            if (tideStcdSet.contains(stcd)) {
                List<ST_TIDE_RPojo> rows = tideList.stream()
                        .filter(m -> stcd.equals(m.getSTCD()))
                        .collect(Collectors.toList());
                fillTide(dto, rows, wrz, hasWrz);
            } else {
                List<ST_RIVER_RPojo> riverRows = riverList.stream()
                        .filter(m -> stcd.equals(m.getSTCD()))
                        .collect(Collectors.toList());
                List<ST_RVEVS_RPojo> evsRows = evsList.stream()
                        .filter(m -> stcd.equals(m.getSTCD()))
                        .collect(Collectors.toList());
                fillRiver(dto, riverRows, evsRows, wrz, hasWrz, dailyExtreme);
            }

            // 超警戒幅度 = 最高 - 警戒
            if (wrz != null && dto.getMAXZ() != null) {
                dto.setWRZFD(round(dto.getMAXZ() - wrz));
            }

            // 超保幅度 = 最高 - 保证
            if (grz != null && dto.getMAXZ() != null) {
                dto.setGRZFD(round(dto.getMAXZ() - grz));
            }

            result.add(dto);
        }
        return result;
    }

    /**
     * 潮位站：最高/最低潮位、平均水位、超警时长取全时段过程数据的 max/min/avg/count；
     * 平均高潮位、超警戒次数、潮警天数依赖 HLTDMK 高潮标记（1=高高潮、2=低高潮）。
     */
    private void fillTide(TideTjPojo dto, List<ST_TIDE_RPojo> rows, Double wrz, boolean hasWrz) {
        // 最高/最低潮位：全时段所有潮位记录的最大/最小（不依赖 HLTDMK 标记）
        ST_TIDE_RPojo maxRow = rows.stream()
                .filter(m -> m.getTDZ() != null)
                .max(Comparator.comparing(ST_TIDE_RPojo::getTDZ)).orElse(null);
        ST_TIDE_RPojo minRow = rows.stream()
                .filter(m -> m.getTDZ() != null)
                .min(Comparator.comparing(ST_TIDE_RPojo::getTDZ)).orElse(null);

        if (maxRow != null) {
            dto.setMAXZ(round(maxRow.getTDZ()));
            dto.setMAXZTM(maxRow.getTM());
        }
        if (minRow != null) {
            dto.setMINZ(round(minRow.getTDZ()));
            dto.setMINZTM(minRow.getTM());
        }
        if (maxRow != null && minRow != null) {
            dto.setZF(round(maxRow.getTDZ() - minRow.getTDZ()));
        }

        // 平均水位：全时段所有潮位记录的平均
        List<ST_TIDE_RPojo> valid = rows.stream().filter(m -> m.getTDZ() != null).collect(Collectors.toList());
        if (!valid.isEmpty()) {
            dto.setAVGZ(round(valid.stream().mapToDouble(ST_TIDE_RPojo::getTDZ).average().orElse(0)));
        }

        // 平均高潮位、超警戒次数、潮警天数：依赖 HLTDMK 高潮标记（1=高高潮、2=低高潮）
        List<ST_TIDE_RPojo> highs = rows.stream()
                .filter(m -> m.getTDZ() != null && isHigh(m.getHLTDMK()))
                .collect(Collectors.toList());
        if (!highs.isEmpty()) {
            dto.setAVGHZ(round(highs.stream().mapToDouble(ST_TIDE_RPojo::getTDZ).average().orElse(0)));
            if (hasWrz) {
                // 每日两高，两高都超记两次
                int cs = (int) highs.stream().filter(m -> m.getTDZ() >= wrz).count();
                dto.setWRZCS(cs);
                Set<String> days = highs.stream()
                        .filter(m -> m.getTDZ() >= wrz && m.getTM() != null && m.getTM().length() >= 10)
                        .map(m -> m.getTM().substring(0, 10))
                        .collect(Collectors.toSet());
                dto.setWRZTS(days.size());
            }
        }

        // 超警时长：过程数据 5 分钟一个数，超警戒个数 × 5 / 60 转小时
        if (hasWrz) {
            long exceedCount = rows.stream().filter(m -> m.getTDZ() != null && m.getTDZ() >= wrz).count();
            dto.setWRZSC(round(exceedCount * 5.0 / 60.0));
        }
    }

    /**
     * 内河站：最高/最低水位、平均水位（ST_RIVER_R）；超警戒次数、潮警天数（ST_RVEVS_R，超一天算一次）。
     */
    private void fillRiver(TideTjPojo dto, List<ST_RIVER_RPojo> riverRows,
                           List<ST_RVEVS_RPojo> evsRows, Double wrz, boolean hasWrz,
                           boolean dailyExtreme) {
        ST_RIVER_RPojo maxZ = riverRows.stream()
                .filter(m -> m.getZ() != null)
                .max(Comparator.comparing(ST_RIVER_RPojo::getZ)).orElse(null);
        ST_RIVER_RPojo minZ = riverRows.stream()
                .filter(m -> m.getZ() != null)
                .min(Comparator.comparing(ST_RIVER_RPojo::getZ)).orElse(null);

        if (maxZ != null) {
            dto.setMAXZ(round(maxZ.getZ()));
            dto.setMAXZTM(maxZ.getTM());
        }
        if (minZ != null) {
            dto.setMINZ(round(minZ.getZ()));
            dto.setMINZTM(minZ.getTM());
        }
        if (maxZ != null && minZ != null) {
            dto.setZF(round(maxZ.getZ() - minZ.getZ()));
        }

        // 整编日极值口径：过程数据里的传感器跳变不应计入最高/最低水位
        if (dailyExtreme && !evsRows.isEmpty()) {
            ST_RVEVS_RPojo maxEv = evsRows.stream()
                    .filter(m -> m.getHTZ() != null)
                    .max(Comparator.comparing(ST_RVEVS_RPojo::getHTZ)).orElse(null);
            ST_RVEVS_RPojo minEv = evsRows.stream()
                    .filter(m -> m.getLTZ() != null)
                    .min(Comparator.comparing(ST_RVEVS_RPojo::getLTZ)).orElse(null);
            if (maxEv != null) {
                dto.setMAXZ(round(maxEv.getHTZ()));
                dto.setMAXZTM(maxEv.getHTZTM());
            }
            if (minEv != null) {
                dto.setMINZ(round(minEv.getLTZ()));
                dto.setMINZTM(minEv.getLTZTM());
            }
            if (maxEv != null && minEv != null) {
                dto.setZF(round(maxEv.getHTZ() - minEv.getLTZ()));
            }
        }

        // 平均水位：全时段所有水位记录的平均
        List<ST_RIVER_RPojo> valid = riverRows.stream().filter(m -> m.getZ() != null).collect(Collectors.toList());
        if (!valid.isEmpty()) {
            dto.setAVGZ(round(valid.stream().mapToDouble(ST_RIVER_RPojo::getZ).average().orElse(0)));
        }

        if (hasWrz) {
            // 超警戒次数 = 潮警天数 = 日最高水位 >= 警戒水位 的天数（超一次算一次）
            int days = (int) evsRows.stream().filter(m -> m.getHTZ() != null && m.getHTZ() >= wrz).count();
            dto.setWRZCS(days);
            dto.setWRZTS(days);

            // 超警时长：过程数据 5 分钟一个数，超警戒个数 × 5 / 60 转小时
            long exceedCount = riverRows.stream().filter(m -> m.getZ() != null && m.getZ() >= wrz).count();
            dto.setWRZSC(round(exceedCount * 5.0 / 60.0));
        }
    }

    private boolean isHigh(String hlt) {
        return "1".equals(hlt) || "2".equals(hlt);
    }

    private Double round(double v) {
        return BigDecimal.valueOf(v).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    private String plusOneDay(String time) {
        if (time == null || time.isEmpty()) {
            return time;
        }
        SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        try {
            Date d = fmt.parse(time);
            return fmt.format(new Date(d.getTime() + 24L * 60 * 60 * 1000));
        } catch (Exception e) {
            return time;
        }
    }
}
