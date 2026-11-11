package swzzmodeserver.workserver.report.generator;

import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import swzzmodeserver.tools.DocxReplaceUtil;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_STBPRP_BPojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.TideTjPojo;
import swzzmodeserver.workserver.report.ReportRequest;
import swzzmodeserver.workserver.server.swzzrtsq.TideTjServer;

import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 水情月报「简报」生成器。
 *
 * <p>月报的简化版：只有封面 + 三节文字（总体情况 / 上海雨情 / 上海水情），无表格、无图。
 * 模板 FloodReportMonthJB.docx，只做文本占位符替换。三节文案是独立的一套简单文字，不复用月报详述：
 * <ul>
 *   <li>XQYB_ZONGTI：全市月平均降水量 + 全市潮水位总体偏高/偏低/正常；</li>
 *   <li>XQKB_JSQK：各区平均降水量最大/最小 + 最大/最小点雨量；</li>
 *   <li>XQKB_SWQK：5 个代表站（芦潮港/高桥/吴淞口/黄浦公园/米市渡）各一句月最高潮位、月平均高潮位。</li>
 * </ul>
 */
@Component
public class MonthlyWaterReportBriefGenerator extends MonthlyWaterReportGenerator {

    /**
     * 水情章节 5 个代表站：[区域前缀, 站名, 站码]。
     * 区域前缀/站名按 C# 月报水情章节硬编码（吴淞口为「黄浦江干流」，黄浦公园/米市渡无区域前缀）。
     * 站码与月报 SWQK_GL_STATIONS 一致，按站码直接算潮位统计（不能用防汛代表站 TIDE_PID——那组会漏站）。
     */
    private static final String[][] SWQK_STATIONS = {
            { "杭州湾", "芦潮港", "63405800" },
            { "长江口", "高桥", "62701710" },
            { "黄浦江干流", "吴淞口", "63401750" },
            { "", "黄浦公园", "63401500" },
            { "", "米市渡", "63401100" },
    };

    /** 降水量保留一位小数（378.1mm） */
    private static final DecimalFormat df = new DecimalFormat("0.0");
    /** 潮位保留两位小数（X.XXm） */
    private static final DecimalFormat df2 = new DecimalFormat("0.00");

    @Autowired
    private TideTjServer tideTjServer;

    @Override
    public String getReportType() {
        return "月报简报";
    }

    @Override
    protected String getTemplateName() {
        return "FloodReportMonthJB.docx";
    }

    @Override
    protected String getOutputDirName() {
        return "monthly_water_jb";
    }

    @Override
    protected ReportData extractData(ReportRequest params) throws Exception {
        String stime = params.getStime();
        String nowYear = new SimpleDateFormat("yyyy").format(new Date());
        String year = (stime != null && stime.length() >= 7) ? stime.substring(0, 4) : nowYear;
        String month = (stime != null && stime.length() >= 7) ? stime.substring(5, 7).replaceFirst("^0+", "") : "1";

        ReportData data = new ReportData();
        int qihao = calculateNextQihao(params);

        // 封面占位符
        data.setTitle(year + "年" + month + "月上海地区水雨情概况");
        data.addPlaceholder("XQKB_YEAR", year);
        data.addPlaceholder("XQKB_QIHAO", String.valueOf(qihao));
        data.addPlaceholder("XQKB_TITLE", year + "年" + month + "月上海地区水雨情概况");

        // 1. 雨量站点 + 站点基础信息（复用月报）
        List<String> stcdList = getRainStcdList();
        Map<String, ST_STBPRP_BPojo> stationMap = new HashMap<>();
        Map<String, String> stcdToAddvnm = buildStationMaps(stcdList, stationMap);

        // 2. 月降水 → 全市月均 + 各区统计（复用表1 逻辑；简报不用多年平均面雨量，传空 map）
        Map<String, Double> stationSumMap = queryMonthRain(stcdList, year, month);
        double cityAvgDrpVal = 0;
        {
            double sum = 0;
            int cnt = 0;
            for (double v : stationSumMap.values()) {
                sum += v;
                cnt++;
            }
            if (cnt > 0) {
                cityAvgDrpVal = sum / cnt;
            }
        }
        List<String[]> areaRainTable = buildAreaRainTable(stationSumMap, new LinkedHashMap<>(),
                stationMap, stcdToAddvnm);

        // 3. 潮位：5 个代表站
        Map<String, TideTjPojo> tideMap = queryBriefTide(year, month);

        // 4. 三节文案
        data.addPlaceholder("XQYB_ZONGTI", buildBriefZongtiText(month, cityAvgDrpVal));
        data.addPlaceholder("XQKB_JSQK", buildBriefJsqkText(month, cityAvgDrpVal, areaRainTable));
        data.addPlaceholder("XQKB_SWQK", buildBriefSwqkText(tideMap));

        return data;
    }

    @Override
    protected void fillTemplate(XWPFDocument doc, ReportData data) throws Exception {
        // 简报只有文本占位符，无表格/图片/逐场暴雨段落
        DocxReplaceUtil.replaceText(doc, data.getPlaceholders());
        // 关掉「中文与数字/西文自动间距」：Aspose 转 PDF 时按这项加的间距比 Word 宽得多，
        // 不关的话 PDF 里「水量61.3mm」会变成「水量 61.3mm」
        DocxReplaceUtil.disableAsianAutoSpace(doc);
        // 页脚页码用的是主题字体 Calibri，Aspose 生成的子集里没有数字字形，页码会变成方框/问号，
        // 写死成中文字体，和正文用同一套字体数据
        DocxReplaceUtil.forceHeaderFooterFont(doc, "宋体");
    }

    @Override
    public String buildFileName(ReportRequest params, int qihao, ReportData data) {
        String year = new SimpleDateFormat("yyyy").format(new Date());
        String stime = params.getStime();
        String month = (stime != null && stime.length() >= 7) ? stime.substring(5, 7).replaceFirst("^0+", "") : "1";
        String timestamp = new SimpleDateFormat("yyyyMMddHHmmss").format(new Date());
        return year + "年水情通报（" + month + " 月上海地区水情概况）简报_" + timestamp + ".docx";
    }

    /** 查当月潮位统计，返回 站码 → TideTjPojo */
    private Map<String, TideTjPojo> queryBriefTide(String year, String month) {
        Map<String, TideTjPojo> map = new HashMap<>();
        try {
            int y = Integer.parseInt(year);
            int m = Integer.parseInt(month);
            LocalDate startDate = LocalDate.of(y, m, 1);
            LocalDate endDate = startDate.plusMonths(1).minusDays(1);
            List<String> stcds = new ArrayList<>();
            for (String[] s : SWQK_STATIONS) {
                stcds.add(s[2]);
            }
            List<TideTjPojo> list = tideTjServer.selectTideTjByStcds(stcds,
                    startDate + " 00:00:00", endDate + " 23:59:59");
            if (list != null) {
                for (TideTjPojo t : list) {
                    if (t.getSTCD() != null) {
                        map.put(t.getSTCD(), t);
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return map;
    }

    /** 总体情况：全市月平均降水量 + 全市潮水位总体（偏高/偏低/正常留空手填） */
    private String buildBriefZongtiText(String month, double cityAvgDrp) {
        return month + "月，全市月平均降水量" + df.format(cityAvgDrp) + "mm。全市潮水位总体        。";
    }

    /** 上海雨情：各区平均降水量最大/最小 + 最大/最小点雨量 */
    private String buildBriefJsqkText(String month, double cityAvgDrp, List<String[]> areaRainTable) {
        StringBuilder sb = new StringBuilder();
        sb.append(month).append("月，全市月平均降水量").append(df.format(cityAvgDrp)).append("mm。");

        // 排除「全市」行，其余为各区行：[0]区名 [1]面雨量 [3]最大点雨量 [4]最大点雨量站 [5]最小点雨量 [6]最小点雨量站
        List<String[]> areaRows = new ArrayList<>();
        if (areaRainTable != null) {
            for (String[] row : areaRainTable) {
                if (row != null && row.length >= 7 && !"全市".equals(row[0])) {
                    areaRows.add(row);
                }
            }
        }

        // 各区平均降水量最大/最小（按面雨量 row[1] 排序）
        if (!areaRows.isEmpty()) {
            List<String[]> byAvg = new ArrayList<>(areaRows);
            byAvg.sort((a, b) -> Double.compare(toDouble(b[1]), toDouble(a[1])));
            String maxArea = byAvg.get(0)[0];
            String maxAvg = byAvg.get(0)[1];
            String minArea = byAvg.get(byAvg.size() - 1)[0];
            String minAvg = byAvg.get(byAvg.size() - 1)[1];
            sb.append("各区平均降水量最大为").append(maxArea).append(maxAvg).append("mm，")
                    .append("最小为").append(minArea).append(minAvg).append("mm。");
        }

        // 最大/最小点雨量（最大点雨量=各 row[3] 最大；最小点雨量=各 row[5] 最小）
        if (!areaRows.isEmpty()) {
            String maxDrpArea = "", maxDrpStation = "", maxDrpVal = "";
            String minDrpArea = "", minDrpStation = "", minDrpVal = "";
            double maxDrp = -1, minDrp = Double.MAX_VALUE;
            for (String[] row : areaRows) {
                double drp = toDouble(row[3]);
                if (drp > maxDrp) {
                    maxDrp = drp;
                    maxDrpArea = row[0];
                    maxDrpStation = row[4];
                    maxDrpVal = row[3];
                }
                double mdrp = toDouble(row[5]);
                if (mdrp < minDrp) {
                    minDrp = mdrp;
                    minDrpArea = row[0];
                    minDrpStation = row[6];
                    minDrpVal = row[5];
                }
            }
            if (!maxDrpArea.isEmpty()) {
                sb.append("最大点雨量为").append(maxDrpArea).append(maxDrpStation).append("站")
                        .append(maxDrpVal).append("mm，");
                sb.append("最小点雨量为").append(minDrpArea).append(minDrpStation).append("站")
                        .append(minDrpVal).append("mm。");
            }
        }
        return sb.toString();
    }

    /** 上海水情：5 个代表站各一句「{区域}{站名}站月最高潮位X.XXm，月平均高潮位X.XXm。」 */
    private String buildBriefSwqkText(Map<String, TideTjPojo> tideMap) {
        StringBuilder sb = new StringBuilder();
        for (String[] st : SWQK_STATIONS) {
            TideTjPojo t = tideMap.get(st[2]);
            if (t == null) {
                continue;
            }
            sb.append(st[0]).append(st[1]).append("站");
            sb.append("月最高潮位").append(t.getMAXZ() != null ? df2.format(t.getMAXZ()) : "").append("m，");
            sb.append("月平均高潮位").append(t.getAVGHZ() != null ? df2.format(t.getAVGHZ()) : "").append("m。");
        }
        return sb.toString();
    }

    /** 安全解析 double，解析失败返回 0 */
    private double toDouble(String s) {
        if (s == null || s.isEmpty()) {
            return 0;
        }
        try {
            return Double.parseDouble(s);
        } catch (Exception e) {
            return 0;
        }
    }
}
