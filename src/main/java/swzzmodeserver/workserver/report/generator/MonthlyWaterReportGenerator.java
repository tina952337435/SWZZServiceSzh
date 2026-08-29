package swzzmodeserver.workserver.report.generator;

import org.apache.poi.xwpf.usermodel.ParagraphAlignment;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTTbl;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTTblGrid;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTTblGridCol;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTRow;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTTc;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTTcPr;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTTblWidth;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTP;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTPPr;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTJc;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTR;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTRPr;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTFonts;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTHpsMeasure;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTText;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.STJc;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.STTblWidth;
import java.math.BigInteger;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.apache.poi.xwpf.usermodel.XWPFTableCell;
import org.apache.poi.xwpf.usermodel.XWPFTableRow;
import org.apache.http.HttpEntity;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.entity.StringEntity;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import swzzmodeserver.tools.DocxReplaceUtil;
import swzzmodeserver.tools.SqkbChartUtils;
import swzzmodeserver.workserver.data.swzzrtsq.RTSQST_PPTN_RData;
import swzzmodeserver.workserver.data.swzzrtsq.RTSQST_STBPRP_BData;
import swzzmodeserver.workserver.data.swzzrtsq.ST_PDMMYAV_SData;
import swzzmodeserver.workserver.data.swzzrtsq.ST_PSTAT_RData;
import swzzmodeserver.workserver.data.swzzrtsq.ST_STBPRP_B_QUData;
import swzzmodeserver.workserver.pojo.swzzrtsq.GetWaterViewNewPojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_PDMMYAV_SPojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_PPTN_RPojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_PSTAT_RPojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_STBPRP_BPojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_STBPRP_B_QUPojo;
import swzzmodeserver.workserver.report.AbstractReportGenerator;
import swzzmodeserver.workserver.report.ReportRequest;
import swzzmodeserver.workserver.server.swzzrtsq.GetWaterViewNewServer;

import java.io.File;
import java.io.FileOutputStream;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 水情月报（水情通报）生成器
 *
 * 数据来源：
 * - 月降水 → ST_PSTAT_R（STTDRCD=5 月数据）
 * - 日降水 → ST_PSTAT_R（STTDRCD=1 日数据）
 * - 多年平均月降水 → ST_PDMMYAV_S（PRDTP=4 全月）
 * - 站点信息 → ST_STBPRP_B（雨量 PID=201901101419326076-1-1）
 */
@Component
public class MonthlyWaterReportGenerator extends AbstractReportGenerator {

    @Autowired
    private ST_STBPRP_B_QUData quData;

    @Autowired
    private RTSQST_STBPRP_BData stationData;

    @Autowired
    private ST_PSTAT_RData pstatData;

    @Autowired
    private ST_PDMMYAV_SData pdmmyavData;

    @Autowired
    private GetWaterViewNewServer getWaterViewNewServer;

    @Autowired
    private RTSQST_PPTN_RData pptnData;

    @Value("${http.urlPath.dzxmTraeApi}")
    private String dzxmTraeApi;

    private static final DecimalFormat df = new DecimalFormat("0.0");

    /** 雨量站点 PID */
    private static final String RAIN_PID = "201901101419326076-1-1";

    @Override
    public String getReportType() {
        return "水情月报";
    }

    @Override
    protected String getTemplateName() {
        return "FloodReportMonth.docx";
    }

    @Override
    protected String getOutputDirName() {
        return "monthly_water";
    }

    @Override
    protected ReportData extractData(ReportRequest params) throws Exception {
        // 从 stime 解析年月（stime 格式 "yyyy-MM-dd" 或 "yyyy-MM-dd HH:mm:ss"）
        String stime = params.getStime();
        String nowYear = new SimpleDateFormat("yyyy").format(new Date());
        String year = (stime != null && stime.length() >= 7) ? stime.substring(0, 4) : nowYear;
        String month = (stime != null && stime.length() >= 7) ? stime.substring(5, 7).replaceFirst("^0+", "") : "1";

        ReportData data = new ReportData();

        // 期号
        int qihao = calculateNextQihao(params);

        // 封面占位符
        data.setTitle(year + "年 " + month + "月上海地区水雨情概况");
        data.addPlaceholder("XQKB_YEAR", year);
        data.addPlaceholder("XQKB_QIHAO", String.valueOf(qihao));
        data.addPlaceholder("XQKB_TM", new SimpleDateFormat("yyyy年M月d日").format(new Date()));
        data.addPlaceholder("XQKB_TITLE", year + "年 " + month + "月上海地区水雨情概况");

        // 1. 查雨量站点列表
        List<String> stcdList = getRainStcdList();

        // 2. 查站点基础信息
        Map<String, ST_STBPRP_BPojo> stationMap = new HashMap<>();
        Map<String, String> stcdToAddvnm = buildStationMaps(stcdList, stationMap);

        // 3. 查月降水（全市/各区）
        Map<String, Double> stationSumMap = queryMonthRain(stcdList, year, month);

        // 4. 查多年平均月降水
        Map<String, Double> manyYearMap = queryManyYearRain(stcdList, month);

        // 5. 查日降水，计算每日最大站雨量 + 每日面雨量
        DailyRainResult dailyRain = queryDailyRain(stcdList, year, month);

        // 6. 全市月均、多年平均
        String cityAvgDrp = "";
        String cityManyYearAvg = "";
        {
            double sum = 0, mySum = 0;
            int cnt = 0, myCnt = 0;
            for (double v : stationSumMap.values()) {
                sum += v;
                cnt++;
            }
            for (double v : manyYearMap.values()) {
                mySum += v;
                myCnt++;
            }
            if (cnt > 0)
                cityAvgDrp = df.format(sum / cnt);
            if (myCnt > 0)
                cityManyYearAvg = df.format(mySum / myCnt);
        }

        // 7. 超警站点数（潮位站 PID=2026031114184492913-5）
        int[] overWarnResult = computeOverWarnCount(year, month);
        int totalStations = overWarnResult[0];
        int overWarnCount = overWarnResult[1];

        // 8. 雨日（面平均雨量 >= 0.1 算一天）
        int rainyDays = 0;
        for (double v : dailyRain.dayAvgMap.values()) {
            if (v >= 0.1)
                rainyDays++;
        }

        // 9. 表1 各区雨量统计表
        List<String[]> areaRainTable = buildAreaRainTable(stationSumMap, manyYearMap, stationMap, stcdToAddvnm);
        data.setTableData(areaRainTable);

        // 表2 局部暴雨情况统计表（横向：字段做行，场次做列）
        data.setTable2Data(buildTable2Data(dailyRain, stationMap, stcdToAddvnm, stcdList));
        data.addPlaceholder("XQKB_MAXBYTITLE", year + "年" + month + "月上海市局部暴雨情况统计表");

        // 10. 图1 日平均雨量柱状图
        String chartSaveDir = templateFilePath + File.separator + getOutputDirName();
        String dailyBarChartPath = SqkbChartUtils.generateDailyRainBarChart(dailyRain.dayAvgMap, chartSaveDir);
        if (dailyBarChartPath != null) {
            data.addImage("XQKB_YURIPIC", dailyBarChartPath, "");
            data.addPlaceholder("XQKB_YURITITLE", year + "年" + month + "月上海地区日平均雨量柱状图");
        }

        // 图2 月雨量分布图（与水情快报降水分布图相同方法）
        String dzmImage = fetchRainfallDistributionImage(stationSumMap, stationMap, chartSaveDir);
        if (dzmImage != null) {
            data.addImage("XQKB_DZMPIC", chartSaveDir + File.separator + dzmImage, "");
            data.addPlaceholder("XQKB_DZMTITLE", year + "年" + month + "月雨量分布图");
        }

        // 图3 各日最大雨量柱状图（用每日最大站雨量，样式与日平均雨量柱状图一致）
        String maxDayChartPath = SqkbChartUtils.generateDailyRainBarChart(dailyRain.dayMaxMap, chartSaveDir);
        if (maxDayChartPath != null) {
            data.addImage("XQKB_MAXDAYPIC", maxDayChartPath, "");
            data.addPlaceholder("XQKB_MAXDAYTITLE", year + "年" + month + "月上海市各日最大雨量柱状图");
        }

        // 11. 文字段落
        data.addPlaceholder("XQYB_ZONGTI",
                buildZongtiText(month, cityAvgDrp, cityManyYearAvg, dailyRain.dayMaxMap, totalStations, overWarnCount));
        data.addPlaceholder("XQKB_JSQK", buildJsqkText(cityAvgDrp, cityManyYearAvg, dailyRain.dayAvgMap, rainyDays));
        data.addPlaceholder("XQKB_JSQKKJ", buildJsqkkjText(areaRainTable));
        data.addPlaceholder("XQKB_BYNOTE", buildBynoteText(dailyRain, stationMap, stcdList, year, month));

        return data;
    }

    @Override
    protected void fillTemplate(XWPFDocument doc, ReportData data) throws Exception {
        // 文本占位符替换
        DocxReplaceUtil.replaceText(doc, data.getPlaceholders());

        // 图片占位符替换
        if (data.getImages() != null) {
            for (Map.Entry<String, ReportData.ImageInfo> entry : data.getImages().entrySet()) {
                ReportData.ImageInfo img = entry.getValue();
                DocxReplaceUtil.replaceImage(doc, entry.getKey(), img.getPath(), img.getCaption());
            }
        }

        // 表1 各区雨量（第一个表格，表头占第0行，数据从第1行开始）
        if (data.getTableData() != null && !data.getTableData().isEmpty()) {
            DocxReplaceUtil.fillTable(doc, 0, data.getTableData(), 1);
            centerTable(doc, 0);
            setTableFontAndBold(doc.getTables().get(0));
        }

        // 表2 局部暴雨情况统计表（第二个表格，横向：字段做行，场次做列）
        if (data.getTable2Data() != null && !data.getTable2Data().isEmpty()) {
            fillTable2(doc, 1, data.getTable2Data());
            centerTable(doc, 1);
            setTableFontAndBold(doc.getTables().get(1));
        }
    }

    /**
     * 月报文件名格式：2026年水情通报（7 月上海地区水情概况）_时间戳.docx
     */
    @Override
    public String buildFileName(ReportRequest params, int qihao, ReportData data) {
        String year = new SimpleDateFormat("yyyy").format(new Date());
        String stime = params.getStime();
        String month = (stime != null && stime.length() >= 7) ? stime.substring(5, 7).replaceFirst("^0+", "") : "1";
        String timestamp = new SimpleDateFormat("yyyyMMddHHmmss").format(new Date());
        return year + "年水情通报（" + month + " 月上海地区水情概况）_" + timestamp + ".docx";
    }

    // ===================== 数据查询 =====================

    /** 查雨量站点列表 */
    private List<String> getRainStcdList() {
        List<String> pidList = Arrays.asList(RAIN_PID.split(","));
        List<ST_STBPRP_B_QUPojo> quList = quData.queryList(null, null, null, pidList);
        return quList.stream()
                .map(ST_STBPRP_B_QUPojo::getSTCD)
                .filter(s -> s != null && !s.isEmpty())
                .collect(Collectors.toList());
    }

    /** 构建 stcd -> 行政区 映射（中心城区合并） */
    private Map<String, String> buildStationMaps(List<String> stcdList, Map<String, ST_STBPRP_BPojo> stationMap) {
        List<ST_STBPRP_BPojo> stationList = stationData.selectList(stcdList, null);
        Map<String, String> stcdToAddvnm = new HashMap<>();
        String xingzhengArea = "闵行区,宝山区,嘉定区,浦东新区,金山区,松江区,青浦区,奉贤区,崇明区,中心城区,徐汇区,黄浦区,杨浦区,长宁区,普陀区,虹口区,静安区";
        String zhognxinArea = "中心城区,徐汇区,黄浦区,杨浦区,长宁区,普陀区,虹口区,静安区";
        if (stationList != null) {
            for (ST_STBPRP_BPojo s : stationList) {
                stationMap.put(s.getSTCD(), s);
                if (s.getADDVNM() != null) {
                    String addvnm = s.getADDVNM();
                    if (xingzhengArea.contains(addvnm)) {
                        if (zhognxinArea.contains(addvnm)) {
                            addvnm = "中心城区";
                        }
                        stcdToAddvnm.put(s.getSTCD(), addvnm);
                    }
                }
            }
        }
        return stcdToAddvnm;
    }

    /** 查月降水（STTDRCD=5） */
    private Map<String, Double> queryMonthRain(List<String> stcdList, String year, String month) {
        Map<String, Double> stationSumMap = new LinkedHashMap<>();
        try {
            int y = Integer.parseInt(year);
            int m = Integer.parseInt(month);
            LocalDate startDate = LocalDate.of(y, m, 1);
            LocalDate endDate = startDate.plusMonths(1).minusDays(1);
            List<String> sttdrcd = Arrays.asList("5");
            List<ST_PSTAT_RPojo> list = pstatData.selectListMonth(stcdList,
                    startDate + " 00:00:00", endDate + " 23:59:59", sttdrcd);
            if (list != null) {
                for (ST_PSTAT_RPojo pojo : list) {
                    if (pojo.getSTCD() == null || pojo.getACCP() == null)
                        continue;
                    stationSumMap.put(pojo.getSTCD(), pojo.getACCP());
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return stationSumMap;
    }

    /** 查多年平均月降水（PRDTP=4 全月） */
    private Map<String, Double> queryManyYearRain(List<String> stcdList, String month) {
        Map<String, Double> manyYearMap = new HashMap<>();
        try {
            List<ST_PDMMYAV_SPojo> list = pdmmyavData.selectList(stcdList, Integer.parseInt(month), 4);
            if (list != null) {
                for (ST_PDMMYAV_SPojo pojo : list) {
                    if (pojo.getSTCD() == null || pojo.getMYMAVP() == null)
                        continue;
                    manyYearMap.put(pojo.getSTCD(), pojo.getMYMAVP());
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return manyYearMap;
    }

    /** 查日降水，计算每日最大站雨量 + 每日面雨量 */
    private DailyRainResult queryDailyRain(List<String> stcdList, String year, String month) {
        DailyRainResult result = new DailyRainResult();
        try {
            int y = Integer.parseInt(year);
            int m = Integer.parseInt(month);
            LocalDate startDate = LocalDate.of(y, m, 1);
            LocalDate endDate = startDate.plusMonths(1).minusDays(1);
            List<String> sttdrcd = Arrays.asList("1");
            String stimeStr = startDate + " 00:00:00";
            String etimeStr = endDate + " 23:59:59";
            List<ST_PSTAT_RPojo> list = pstatData.selectListDay(stcdList, stimeStr, etimeStr, sttdrcd);
            System.out.println("[月报调试] 日数据查询: 站点数=" + (stcdList != null ? stcdList.size() : 0)
                    + " stime=" + stimeStr + " etime=" + etimeStr
                    + " 返回记录数=" + (list != null ? list.size() : 0));
            if (list != null && !list.isEmpty()) {
                ST_PSTAT_RPojo first = list.get(0);
                System.out.println("[月报调试] 日数据第一条: STCD=" + first.getSTCD()
                        + " IDTM=" + first.getIDTM() + " STTDRCD=" + first.getSTTDRCD() + " ACCP=" + first.getACCP());
            }

            // 按日期分组：日期 -> 各站点日雨量
            Map<String, List<Double>> dayRainMap = new LinkedHashMap<>();
            Map<String, Map<String, Double>> dayStationRainMap = new LinkedHashMap<>();
            if (list != null) {
                for (ST_PSTAT_RPojo pojo : list) {
                    if (pojo.getIDTM() == null || pojo.getACCP() == null)
                        continue;
                    String day = pojo.getIDTM().length() >= 10 ? pojo.getIDTM().substring(0, 10) : pojo.getIDTM();
                    dayRainMap.computeIfAbsent(day, k -> new ArrayList<>()).add(pojo.getACCP());
                    dayStationRainMap.computeIfAbsent(day, k -> new HashMap<>()).put(pojo.getSTCD(), pojo.getACCP());
                }
            }

            // 用 TreeMap 保证日期升序
            result.dayMaxMap = new TreeMap<>();
            result.dayAvgMap = new TreeMap<>();
            result.dayMaxStationMap = new TreeMap<>();
            for (Map.Entry<String, List<Double>> entry : dayRainMap.entrySet()) {
                double max = entry.getValue().stream().mapToDouble(Double::doubleValue).max().orElse(0.0);
                double avg = entry.getValue().stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
                result.dayMaxMap.put(entry.getKey(), max);
                result.dayAvgMap.put(entry.getKey(), avg);
                Map<String, Double> stRain = dayStationRainMap.get(entry.getKey());
                if (stRain != null && !stRain.isEmpty()) {
                    String maxStcd = stRain.entrySet().stream()
                            .max(Map.Entry.comparingByValue()).get().getKey();
                    result.dayMaxStationMap.put(entry.getKey(), maxStcd);
                }
            }
            // 补全缺失日期（无雨量的日期值为0），确保柱状图显示整月所有日期
            LocalDate d = startDate;
            while (!d.isAfter(endDate)) {
                String dayKey = d.toString();
                if (!result.dayAvgMap.containsKey(dayKey)) {
                    result.dayMaxMap.put(dayKey, 0.0);
                    result.dayAvgMap.put(dayKey, 0.0);
                }
                d = d.plusDays(1);
            }
            result.dayStationRainMap = dayStationRainMap;
        } catch (Exception e) {
            e.printStackTrace();
        }
        return result;
    }

    /**
     * 查潮位站超警站点数，返回 [站点总数, 超警站点数]
     * 用 5 分钟水位数据最大值判断是否超警（max >= 警戒水位）
     */
    private int[] computeOverWarnCount(String year, String month) {
        int[] result = new int[] { 0, 0 };
        try {
            // 查潮位站（PID=2026031114184492913-5）
            List<ST_STBPRP_B_QUPojo> stationList = quData.selectList("", "", null, "2026031114184492913-5", null);
            List<String> stcdList = stationList.stream()
                    .map(ST_STBPRP_B_QUPojo::getSTCD)
                    .filter(s -> s != null && !s.isEmpty())
                    .collect(Collectors.toList());
            result[0] = stcdList.size();
            if (stcdList.isEmpty())
                return result;

            // 时间范围
            int y = Integer.parseInt(year);
            int m = Integer.parseInt(month);
            LocalDate startDate = LocalDate.of(y, m, 1);
            LocalDate endDate = startDate.plusMonths(1).minusDays(1);

            // 查 5 分钟水位数据
            List<GetWaterViewNewPojo> waterDataList = getWaterViewNewServer.selectListByHisIsTime(
                    stcdList, startDate + " 00:00:00", endDate + " 23:59:59", null);

            // 按站点分组
            Map<String, List<GetWaterViewNewPojo>> stationWaterMap = new HashMap<>();
            if (waterDataList != null) {
                for (GetWaterViewNewPojo w : waterDataList) {
                    if (w.getSTCD() == null)
                        continue;
                    stationWaterMap.computeIfAbsent(w.getSTCD(), k -> new ArrayList<>()).add(w);
                }
            }

            // 每个站找最大水位，判断是否超警
            int overWarnCount = 0;
            for (Map.Entry<String, List<GetWaterViewNewPojo>> entry : stationWaterMap.entrySet()) {
                double maxWater = -Double.MAX_VALUE;
                double wrz = -1;
                boolean hasWrz = false;
                for (GetWaterViewNewPojo w : entry.getValue()) {
                    if (w.getUPZ() != null) {
                        try {
                            double upz = Double.parseDouble(w.getUPZ());
                            if (upz > maxWater)
                                maxWater = upz;
                        } catch (Exception e) {
                        }
                    }
                    if (!hasWrz && w.getWRZ() != null) {
                        try {
                            wrz = Double.parseDouble(w.getWRZ());
                            hasWrz = true;
                        } catch (Exception e) {
                        }
                    }
                }
                if (hasWrz && maxWater >= wrz) {
                    overWarnCount++;
                }
            }
            result[1] = overWarnCount;
        } catch (Exception e) {
            e.printStackTrace();
        }
        return result;
    }

    // ===================== 文字生成 =====================

    /**
     * 总体情况：月均降水量 + 暴雨日期（按每日最大站雨量分级）+ 超警站点数
     */
    private String buildZongtiText(String month, String cityAvgDrp, String cityManyYearAvg,
            Map<String, Double> dayMaxMap, int totalStations, int overWarnCount) {
        StringBuilder sb = new StringBuilder();
        sb.append(month).append("月，全市月平均降水量").append(cityAvgDrp).append("mm");
        if (!cityManyYearAvg.isEmpty()) {
            sb.append("，与常年同期").append(cityManyYearAvg).append("mm基本持平");
        }
        sb.append("。");

        // 暴雨日期（按每日最大站雨量分级，优先显示最高级别）
        List<String> teDa = new ArrayList<>(); // >=200 特大暴雨
        List<String> da = new ArrayList<>(); // 100-200 大暴雨
        List<String> bao = new ArrayList<>(); // 50-100 暴雨
        for (Map.Entry<String, Double> entry : dayMaxMap.entrySet()) {
            double v = entry.getValue();
            if (v >= 200)
                teDa.add(entry.getKey());
            else if (v >= 100)
                da.add(entry.getKey());
            else if (v >= 50)
                bao.add(entry.getKey());
        }
        if (!teDa.isEmpty()) {
            sb.append("特大暴雨").append(teDa.size()).append("次（").append(formatDays(teDa)).append("）");
        } else if (!da.isEmpty()) {
            sb.append("大暴雨").append(da.size()).append("次（").append(formatDays(da)).append("）");
        } else if (!bao.isEmpty()) {
            sb.append("暴雨").append(bao.size()).append("次（").append(formatDays(bao)).append("）");
        }

        // 超警站点数
        sb.append("全市").append(totalStations).append("个潮（水）位防汛代表站中超警共")
                .append(overWarnCount).append("站次。");

        return sb.toString();
    }

    /**
     * 降水情况：雨日 + 旬面雨量 + 各等级天数
     */
    private String buildJsqkText(String cityAvgDrp, String cityManyYearAvg, Map<String, Double> dayAvgMap,
            int rainyDays) {
        StringBuilder sb = new StringBuilder();
        sb.append("降水总体与常年同期基本持平。全市雨日共").append(rainyDays).append("天。");

        // 上旬/中旬/下旬面雨量
        double shang = 0, zhong = 0, xia = 0;
        for (Map.Entry<String, Double> entry : dayAvgMap.entrySet()) {
            int day = Integer.parseInt(entry.getKey().substring(8, 10));
            if (day <= 10)
                shang += entry.getValue();
            else if (day <= 20)
                zhong += entry.getValue();
            else
                xia += entry.getValue();
        }
        sb.append("上旬、中旬和下旬降水分别为").append(df.format(shang)).append("mm、")
                .append(df.format(zhong)).append("mm和").append(df.format(xia)).append("mm。");

        // 各等级出现天数（按每日面雨量）
        int cnt200 = 0, cnt100_200 = 0, cnt50_100 = 0, cnt25_50 = 0, cnt10_25 = 0, cnt1_10 = 0, cnt0_1 = 0;
        for (double v : dayAvgMap.values()) {
            if (v >= 200)
                cnt200++;
            else if (v >= 100)
                cnt100_200++;
            else if (v >= 50)
                cnt50_100++;
            else if (v >= 25)
                cnt25_50++;
            else if (v >= 10)
                cnt10_25++;
            else if (v >= 1)
                cnt1_10++;
            else
                cnt0_1++;
        }
        // 各等级出现天数（为0的等级不显示）
        List<String> levelDesc = new ArrayList<>();
        if (cnt200 > 0)
            levelDesc.add("达200mm以上的有" + cnt200 + "天");
        if (cnt100_200 > 0)
            levelDesc.add("100mm-200mm之间的有" + cnt100_200 + "天");
        if (cnt50_100 > 0)
            levelDesc.add("50mm-100mm之间的有" + cnt50_100 + "天");
        if (cnt25_50 > 0)
            levelDesc.add("25mm-50mm之间的有" + cnt25_50 + "天");
        if (cnt10_25 > 0)
            levelDesc.add("10mm-25mm之间的有" + cnt10_25 + "天");
        if (cnt1_10 > 0)
            levelDesc.add("1mm-10mm之间的有" + cnt1_10 + "天");
        if (cnt0_1 > 0)
            levelDesc.add("0-1mm之间的有" + cnt0_1 + "天");
        if (!levelDesc.isEmpty()) {
            sb.append("全市各日面雨量").append(String.join("，", levelDesc)).append("。");
        }

        return sb.toString();
    }

    /** 日期列表转中文："2026-07-17" → "7月17日"，多个用"、"连接 */
    private String formatDays(List<String> days) {
        List<String> formatted = new ArrayList<>();
        for (String day : days) {
            if (day.length() < 10)
                continue;
            int m = Integer.parseInt(day.substring(5, 7));
            int d = Integer.parseInt(day.substring(8, 10));
            formatted.add(m + "月" + d + "日");
        }
        return String.join("、", formatted);
    }

    /**
     * 降水空间分布描述（$XQKB_JSQKKJ$）
     * 从表1各区雨量数据提取面雨量最大/其次/最小，以及最大/最小点雨量
     */
    private String buildJsqkkjText(List<String[]> areaRainTable) {
        StringBuilder sb = new StringBuilder();
        sb.append("降雨空间分布不均，               偏大。");

        if (areaRainTable == null || areaRainTable.isEmpty()) {
            return sb.toString();
        }

        // 排除"全市"行
        List<String[]> areaRows = new ArrayList<>();
        for (String[] row : areaRainTable) {
            if (row != null && row.length >= 7 && !"全市".equals(row[0])) {
                areaRows.add(row);
            }
        }
        if (areaRows.isEmpty()) {
            return sb.toString();
        }

        // 面雨量（row[1]）降序排序，找最大、其次、最小
        List<String[]> sortedByAvg = new ArrayList<>(areaRows);
        sortedByAvg.sort((a, b) -> Double.compare(toDouble(b[1]), toDouble(a[1])));

        String maxArea = sortedByAvg.get(0)[0];
        String maxAvg = sortedByAvg.get(0)[1];
        String secondArea = sortedByAvg.size() > 1 ? sortedByAvg.get(1)[0] : "";
        String secondAvg = sortedByAvg.size() > 1 ? sortedByAvg.get(1)[1] : "";
        String minArea = sortedByAvg.get(sortedByAvg.size() - 1)[0];
        String minAvg = sortedByAvg.get(sortedByAvg.size() - 1)[1];

        sb.append("最大为").append(maxArea).append(maxAvg).append("mm，");
        if (!secondArea.isEmpty()) {
            sb.append("其次为").append(secondArea).append(secondAvg).append("mm，");
        }
        sb.append("最小为").append(minArea).append(minAvg).append("mm。");

        // 最大点雨量（row[3]最大）和最小雨量（row[5]最小）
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

        sb.append("最大点雨量为").append(maxDrpArea).append(maxDrpStation).append("站")
                .append(maxDrpVal).append("mm，");
        sb.append("最小点雨量为").append(minDrpArea).append(minDrpStation).append("站")
                .append(minDrpVal).append("mm（见图2、表1）。");

        return sb.toString();
    }

    /**
     * 暴雨统计文字（$XQKB_BYNOTE$）：暴雨天数 + 最大日雨量 + 最大60min雨量
     */
    private String buildBynoteText(DailyRainResult dailyRain, Map<String, ST_STBPRP_BPojo> stationMap,
            List<String> stcdList, String year, String month) {
        StringBuilder sb = new StringBuilder();

        // 暴雨天数分级（按每日最大站雨量：大暴雨>=100，暴雨50-100，大雨25-50，中雨10-25，小雨0.1-10）
        int cntDaBaoyu = 0, cntBaoyu = 0, cntDayu = 0, cntZhongyu = 0, cntXiaoyu = 0;
        for (double v : dailyRain.dayMaxMap.values()) {
            if (v >= 100)
                cntDaBaoyu++;
            else if (v >= 50)
                cntBaoyu++;
            else if (v >= 25)
                cntDayu++;
            else if (v >= 10)
                cntZhongyu++;
            else if (v >= 0.1)
                cntXiaoyu++;
        }
        sb.append("全市发生大暴雨").append(cntDaBaoyu).append("天，暴雨").append(cntBaoyu).append("天，大雨")
                .append(cntDayu).append("天，中雨").append(cntZhongyu).append("天，小雨").append(cntXiaoyu).append("天。");

        // 最大日雨量
        Map.Entry<String, Double> maxDayEntry = dailyRain.dayMaxMap.entrySet().stream()
                .max(Map.Entry.comparingByValue()).orElse(null);
        if (maxDayEntry != null && maxDayEntry.getValue() > 0) {
            String day = maxDayEntry.getKey();
            String stcd = dailyRain.dayMaxStationMap.get(day);
            String stnm = getStationName(stcd, stationMap);
            sb.append("最大日雨量为").append(stnm).append("站").append(df.format(maxDayEntry.getValue()))
                    .append("mm（").append(formatMonthDay(day)).append("），");
        }

        // 最大60min雨量
        String[] max60 = computeMax60Rain(stcdList, year, month);
        if (max60 != null) {
            String stnm = getStationName(max60[0], stationMap);
            sb.append("最大60min雨量为").append(stnm).append("站").append(max60[1])
                    .append("mm（").append(formatMonthDay(max60[2])).append("）。");
        }

        return sb.toString();
    }

    /** "2026-06-30" -> "6月30日" */
    private String formatMonthDay(String day) {
        if (day == null || day.length() < 10)
            return day;
        try {
            int m = Integer.parseInt(day.substring(5, 7));
            int d = Integer.parseInt(day.substring(8, 10));
            return m + "月" + d + "日";
        } catch (Exception e) {
            return day;
        }
    }

    /**
     * 计算全市最大60分钟降雨量（遍历所有站点，滑动窗口）
     * @return [站码, 雨量, 起始时间]
     */
    private String[] computeMax60Rain(List<String> stcdList, String year, String month) {
        try {
            int y = Integer.parseInt(year);
            int m = Integer.parseInt(month);
            LocalDate startDate = LocalDate.of(y, m, 1);
            LocalDate endDate = startDate.plusMonths(1).minusDays(1);
            List<ST_PPTN_RPojo> list = pptnData.selectListByTime(null,
                    startDate + " 00:00:00", endDate + " 23:59:59", null);
            // 查询后筛 stcd（不传 stcd 进 SQL，避免 IN 子句慢）
            Set<String> stcdSet = new HashSet<>(stcdList);
            list = list != null ? list.stream().filter(p -> stcdSet.contains(p.getSTCD()))
                    .collect(Collectors.toList()) : null;
            if (list == null || list.isEmpty())
                return null;

            Map<String, List<ST_PPTN_RPojo>> stationDataMap = new HashMap<>();
            for (ST_PPTN_RPojo pojo : list) {
                stationDataMap.computeIfAbsent(pojo.getSTCD(), k -> new ArrayList<>()).add(pojo);
            }

            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            String maxStcd = "", maxTime = "";
            double maxRain = 0;
            long oneHour = 60 * 60 * 1000L;

            for (Map.Entry<String, List<ST_PPTN_RPojo>> entry : stationDataMap.entrySet()) {
                List<ST_PPTN_RPojo> stData = entry.getValue();
                stData.sort(Comparator.comparing(ST_PPTN_RPojo::getTM));
                List<Map.Entry<Long, Double>> timeRainList = new ArrayList<>();
                for (ST_PPTN_RPojo pojo : stData) {
                    if (pojo.getTM() == null || pojo.getDRP() == null)
                        continue;
                    try {
                        long tm = sdf.parse(pojo.getTM()).getTime();
                        timeRainList.add(new AbstractMap.SimpleEntry<>(tm, pojo.getDRP()));
                    } catch (Exception e) {
                    }
                }
                double maxSum = 0;
                String maxWinTime = "";
                for (int i = 0; i < timeRainList.size(); i++) {
                    long start = timeRainList.get(i).getKey();
                    double sum = 0;
                    for (int j = i; j < timeRainList.size(); j++) {
                        if (timeRainList.get(j).getKey() < start + oneHour) {
                            sum += timeRainList.get(j).getValue();
                        } else {
                            break;
                        }
                    }
                    if (sum > maxSum) {
                        maxSum = sum;
                        maxWinTime = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date(start));
                    }
                }
                if (maxSum > maxRain) {
                    maxRain = maxSum;
                    maxStcd = entry.getKey();
                    maxTime = maxWinTime;
                }
            }
            return new String[] { maxStcd, df.format(maxRain), maxTime };
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * 计算某天（暴雨场次）的最大60分钟降雨量
     * @return [站码, 雨量, 起始时间]
     */
    private String[] computeDayMax60Rain(String day, List<String> stcdList) {
        try {
            List<ST_PPTN_RPojo> list = pptnData.selectListByTime(null, day + " 00:00:00", day + " 23:59:59", null);
            // 查询后筛 stcd（不传 stcd 进 SQL，避免 IN 子句慢）
            Set<String> stcdSet = new HashSet<>(stcdList);
            list = list != null ? list.stream().filter(p -> stcdSet.contains(p.getSTCD()))
                    .collect(Collectors.toList()) : null;
            if (list == null || list.isEmpty())
                return null;
            Map<String, List<ST_PPTN_RPojo>> stationDataMap = new HashMap<>();
            for (ST_PPTN_RPojo pojo : list) {
                stationDataMap.computeIfAbsent(pojo.getSTCD(), k -> new ArrayList<>()).add(pojo);
            }
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            String maxStcd = "", maxTime = "";
            double maxRain = 0;
            long oneHour = 60 * 60 * 1000L;
            for (Map.Entry<String, List<ST_PPTN_RPojo>> entry : stationDataMap.entrySet()) {
                List<ST_PPTN_RPojo> stData = entry.getValue();
                stData.sort(Comparator.comparing(ST_PPTN_RPojo::getTM));
                List<Map.Entry<Long, Double>> timeRainList = new ArrayList<>();
                for (ST_PPTN_RPojo pojo : stData) {
                    if (pojo.getTM() == null || pojo.getDRP() == null)
                        continue;
                    try {
                        long tm = sdf.parse(pojo.getTM()).getTime();
                        timeRainList.add(new AbstractMap.SimpleEntry<>(tm, pojo.getDRP()));
                    } catch (Exception e) {
                    }
                }
                double maxSum = 0;
                String maxWinTime = "";
                for (int i = 0; i < timeRainList.size(); i++) {
                    long start = timeRainList.get(i).getKey();
                    double sum = 0;
                    for (int j = i; j < timeRainList.size(); j++) {
                        if (timeRainList.get(j).getKey() < start + oneHour) {
                            sum += timeRainList.get(j).getValue();
                        } else {
                            break;
                        }
                    }
                    if (sum > maxSum) {
                        maxSum = sum;
                        maxWinTime = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date(start));
                    }
                }
                if (maxSum > maxRain) {
                    maxRain = maxSum;
                    maxStcd = entry.getKey();
                    maxTime = maxWinTime;
                }
            }
            return new String[] { maxStcd, df.format(maxRain), maxTime };
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * 生成表2「上海市局部暴雨情况统计表」数据（横向：字段做行，场次做列）
     */
    private List<String[]> buildTable2Data(DailyRainResult dailyRain, Map<String, ST_STBPRP_BPojo> stationMap,
            Map<String, String> stcdToAddvnm, List<String> stcdList) {
        // 识别暴雨场次（每日最大站雨量 >=50mm 的天，按日期升序）
        List<String> stormDays = new ArrayList<>();
        for (Map.Entry<String, Double> entry : dailyRain.dayMaxMap.entrySet()) {
            if (entry.getValue() >= 50)
                stormDays.add(entry.getKey());
        }
        int n = stormDays.size();
        int totalStations = stationMap.size();

        // 预计算每个场次的最大60min雨量
        String[][] max60Arr = new String[n][2];
        for (int i = 0; i < n; i++) {
            String[] m60 = computeDayMax60Rain(stormDays.get(i), stcdList);
            max60Arr[i] = m60 != null ? m60 : new String[] { "", "" };
        }

        String[] fieldNames = { "暴雨场次", "发生日期", "面降水", "最大日雨量", "最大日雨量站",
                "最大60min雨量", "最大60min雨量站", "暴雨级别", "达到级别站点数", "达到暴雨级别区县", "覆盖全市面积百分比" };

        List<String[]> tableData = new ArrayList<>();
        for (int f = 0; f < 11; f++) {
            String[] row = new String[n + 1];
            row[0] = fieldNames[f];
            for (int i = 0; i < n; i++) {
                row[i + 1] = buildTable2Cell(f, i, stormDays.get(i), dailyRain, stationMap, stcdToAddvnm, max60Arr[i],
                        totalStations);
            }
            tableData.add(row);
        }
        return tableData;
    }

    private String buildTable2Cell(int field, int seq, String day, DailyRainResult dailyRain,
            Map<String, ST_STBPRP_BPojo> stationMap, Map<String, String> stcdToAddvnm,
            String[] max60Arr, int totalStations) {
        double maxDrp = dailyRain.dayMaxMap.getOrDefault(day, 0.0);
        switch (field) {
            case 0:
                return String.valueOf(seq + 1);
            case 1:
                return formatMDay(day);
            case 2:
                return df.format(dailyRain.dayAvgMap.getOrDefault(day, 0.0)) + "mm";
            case 3:
                return df.format(maxDrp) + "mm";
            case 4:
                return getStationName(dailyRain.dayMaxStationMap.get(day), stationMap);
            case 5:
                return max60Arr[1];
            case 6:
                return getStationName(max60Arr[0], stationMap);
            case 7:
                if (maxDrp >= 200)
                    return "特大暴雨";
                else if (maxDrp >= 100)
                    return "大暴雨";
                else
                    return "暴雨";
            case 8:
                return String.valueOf(countReachStations(day, maxDrp, dailyRain));
            case 9:
                return getReachAreas(day, maxDrp, dailyRain, stcdToAddvnm);
            case 10: {
                int reach = countReachStations(day, maxDrp, dailyRain);
                double percent = totalStations > 0 ? reach * 100.0 / totalStations : 0;
                return String.format("%.1f", percent) + "%";
            }
            default:
                return "";
        }
    }

    /** 暴雨级别的雨量范围：[下限, 上限)，上限 MAX_VALUE 表示无上限 */
    private double[] getLevelRange(double maxDrp) {
        if (maxDrp >= 200)
            return new double[] { 200, Double.MAX_VALUE };
        else if (maxDrp >= 100)
            return new double[] { 100, 200 };
        else
            return new double[] { 50, 100 };
    }

    private int countReachStations(String day, double maxDrp, DailyRainResult dailyRain) {
        double[] range = getLevelRange(maxDrp);
        int count = 0;
        Map<String, Double> stRain = dailyRain.dayStationRainMap.get(day);
        if (stRain != null) {
            for (double v : stRain.values()) {
                if (v >= range[0] && v < range[1])
                    count++;
            }
        }
        return count;
    }

    private String getReachAreas(String day, double maxDrp, DailyRainResult dailyRain,
            Map<String, String> stcdToAddvnm) {
        double[] range = getLevelRange(maxDrp);
        Set<String> areas = new LinkedHashSet<>();
        Map<String, Double> stRain = dailyRain.dayStationRainMap.get(day);
        if (stRain != null) {
            for (Map.Entry<String, Double> e : stRain.entrySet()) {
                if (e.getValue() >= range[0] && e.getValue() < range[1]) {
                    String area = stcdToAddvnm.getOrDefault(e.getKey(), "");
                    if (!area.isEmpty())
                        areas.add(area);
                }
            }
        }
        return String.join("、", areas);
    }

    /** "2026-06-22" -> "6/22" */
    private String formatMDay(String day) {
        if (day == null || day.length() < 10)
            return day;
        try {
            int m = Integer.parseInt(day.substring(5, 7));
            int d = Integer.parseInt(day.substring(8, 10));
            return m + "/" + d;
        } catch (Exception e) {
            return day;
        }
    }

    /** 安全解析 double，解析失败返回 0 */
    private double toDouble(String s) {
        if (s == null || s.isEmpty())
            return 0;
        try {
            return Double.parseDouble(s);
        } catch (Exception e) {
            return 0;
        }
    }

    /**
     * 调用外部API生成月雨量分布图（与水情快报降水分布图相同方法）
     * @return 文件名，失败返回 null
     */
    private String fetchRainfallDistributionImage(Map<String, Double> stationSumMap,
            Map<String, ST_STBPRP_BPojo> stationMap, String saveDir) {
        CloseableHttpClient httpClient = null;
        CloseableHttpResponse response = null;
        FileOutputStream fos = null;
        try {
            System.out.println("[月报调试] 雨量分布图: stationSumMap=" + (stationSumMap != null ? stationSumMap.size() : 0)
                    + " stationMap=" + (stationMap != null ? stationMap.size() : 0));
            List<Map<String, Object>> stationList = new ArrayList<>();
            for (Map.Entry<String, Double> entry : stationSumMap.entrySet()) {
                String stcd = entry.getKey();
                Double drp = entry.getValue();
                ST_STBPRP_BPojo station = stationMap.get(stcd);
                if (station == null)
                    continue;
                if (station.getLTTD() == null || station.getLGTD() == null)
                    continue;

                // 边角需要插值的点
                if (stcd.equals("63422650")) {
                    Map<String, Object> itemNew = new HashMap<>();
                    itemNew.put("lat", -14245.7293732);
                    itemNew.put("lon", -58570.8187561);
                    itemNew.put("value", String.valueOf(drp));
                    stationList.add(itemNew);
                }
                if (stcd.equals("63422480")) {
                    Map<String, Object> itemNew = new HashMap<>();
                    itemNew.put("lat", -45373.137903);
                    itemNew.put("lon", -45857.005352);
                    itemNew.put("value", String.valueOf(drp));
                    stationList.add(itemNew);
                }
                if (stcd.equals("X1160101")) {
                    Map<String, Object> itemNew = new HashMap<>();
                    itemNew.put("lat", -60205.822566);
                    itemNew.put("lon", -18971.869913);
                    itemNew.put("value", String.valueOf(drp));
                    stationList.add(itemNew);
                }

                Map<String, Object> item = new HashMap<>();
                item.put("lat", station.getLTTD());
                item.put("lon", station.getLGTD());
                item.put("value", String.valueOf(drp));
                stationList.add(item);
            }

            System.out.println("[月报调试] 雨量分布图 stationList 大小=" + stationList.size());
            if (stationList.isEmpty())
                return null;

            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("stations", stationList);
            requestBody.put("levels", Arrays.asList(0.01, 100, 200, 300));
            requestBody.put("colors", Arrays.asList("#62FF62", "#00A600", "#00F7F7", "#0080FF"));
            requestBody.put("interpolation_method", "trigonometric");
            requestBody.put("resolution", 1000);

            com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
            String jsonStr = mapper.writeValueAsString(requestBody);

            httpClient = HttpClients.createDefault();
            HttpPost httpPost = new HttpPost(dzxmTraeApi + "/multi-regions/image");
            httpPost.setHeader("Content-Type", "application/json");
            httpPost.setEntity(new StringEntity(jsonStr, "UTF-8"));

            response = httpClient.execute(httpPost);
            HttpEntity entity = response.getEntity();
            if (entity == null || entity.getContent() == null)
                return null;

            File dir = new File(saveDir);
            if (!dir.exists())
                dir.mkdirs();

            String fileName = "rain_distribution_" + System.currentTimeMillis() + ".png";
            String filePath = saveDir + File.separator + fileName;
            fos = new FileOutputStream(filePath);
            byte[] buffer = new byte[8192];
            int bytesRead;
            java.io.InputStream inputStream = entity.getContent();
            while ((bytesRead = inputStream.read(buffer)) != -1) {
                fos.write(buffer, 0, bytesRead);
            }
            fos.flush();
            return fileName;
        } catch (Exception e) {
            System.out.println("[月报调试] 雨量分布图生成失败: " + e.getMessage());
            e.printStackTrace();
            return null;
        } finally {
            try {
                if (fos != null)
                    fos.close();
                if (response != null)
                    response.close();
                if (httpClient != null)
                    httpClient.close();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    // ===================== 表1 =====================

    /**
     * 计算表1 各区雨量统计表数据
     * 每行7列：[区域, 面雨量, 多年平均面雨量, 最大点雨量, 最大点雨量站, 最小雨量, 最小点雨量站]
     */
    private List<String[]> buildAreaRainTable(Map<String, Double> stationSumMap, Map<String, Double> manyYearMap,
            Map<String, ST_STBPRP_BPojo> stationMap, Map<String, String> stcdToAddvnm) {
        List<String[]> tableData = new ArrayList<>();

        // 全市行（第一行）
        tableData.add(buildCityRow(stationSumMap, manyYearMap, stationMap));

        // 各区行（先构建，再按面雨量从大到小排序）
        Map<String, List<String>> areaStcdMap = new LinkedHashMap<>();
        for (String stcd : stationSumMap.keySet()) {
            String area = stcdToAddvnm.getOrDefault(stcd, "未知");
            if ("未知".equals(area))
                continue;
            areaStcdMap.computeIfAbsent(area, k -> new ArrayList<>()).add(stcd);
        }
        List<String[]> areaRows = new ArrayList<>();
        for (Map.Entry<String, List<String>> entry : areaStcdMap.entrySet()) {
            areaRows.add(buildAreaRow(entry.getKey(), entry.getValue(),
                    stationSumMap, manyYearMap, stationMap));
        }
        // 按面雨量（row[1]）降序排序
        areaRows.sort((a, b) -> Double.compare(toDouble(b[1]), toDouble(a[1])));
        tableData.addAll(areaRows);
        return tableData;
    }

    private String[] buildCityRow(Map<String, Double> stationSumMap, Map<String, Double> manyYearMap,
            Map<String, ST_STBPRP_BPojo> stationMap) {
        String[] row = new String[7];
        row[0] = "全市";

        double sum = 0, manyYearSum = 0;
        int cnt = 0, manyYearCnt = 0;
        double maxDrp = 0, minDrp = Double.MAX_VALUE;
        String maxStation = "", minStation = "";

        for (Map.Entry<String, Double> entry : stationSumMap.entrySet()) {
            double drp = entry.getValue();
            sum += drp;
            cnt++;
            if (drp > maxDrp) {
                maxDrp = drp;
                maxStation = entry.getKey();
            }
            if (drp < minDrp) {
                minDrp = drp;
                minStation = entry.getKey();
            }
        }
        for (Double v : manyYearMap.values()) {
            manyYearSum += v;
            manyYearCnt++;
        }

        row[1] = cnt > 0 ? df.format(sum / cnt) : "";
        row[2] = manyYearCnt > 0 ? df.format(manyYearSum / manyYearCnt) : "";
        row[3] = maxDrp > 0 ? df.format(maxDrp) : "";
        row[4] = getStationName(maxStation, stationMap);
        row[5] = minDrp != Double.MAX_VALUE ? df.format(minDrp) : "";
        row[6] = getStationName(minStation, stationMap);
        return row;
    }

    private String[] buildAreaRow(String area, List<String> stcds, Map<String, Double> stationSumMap,
            Map<String, Double> manyYearMap, Map<String, ST_STBPRP_BPojo> stationMap) {
        String[] row = new String[7];
        row[0] = area;

        double sum = 0, manyYearSum = 0;
        int manyYearCnt = 0;
        double maxDrp = 0, minDrp = Double.MAX_VALUE;
        String maxStation = "", minStation = "";

        for (String stcd : stcds) {
            double drp = stationSumMap.get(stcd);
            sum += drp;
            if (drp > maxDrp) {
                maxDrp = drp;
                maxStation = stcd;
            }
            if (drp < minDrp) {
                minDrp = drp;
                minStation = stcd;
            }
            Double myv = manyYearMap.get(stcd);
            if (myv != null) {
                manyYearSum += myv;
                manyYearCnt++;
            }
        }

        row[1] = df.format(sum / stcds.size());
        row[2] = manyYearCnt > 0 ? df.format(manyYearSum / manyYearCnt) : "";
        row[3] = df.format(maxDrp);
        row[4] = getStationName(maxStation, stationMap);
        row[5] = df.format(minDrp);
        row[6] = getStationName(minStation, stationMap);
        return row;
    }

    private String getStationName(String stcd, Map<String, ST_STBPRP_BPojo> stationMap) {
        if (stcd == null || stcd.isEmpty())
            return "";
        ST_STBPRP_BPojo station = stationMap.get(stcd);
        if (station != null && station.getSTNM() != null) {
            return station.getSTNM();
        }
        return stcd;
    }

    /** 横向填充表2（字段做行，场次做列），动态调整列数 */
    private void fillTable2(XWPFDocument doc, int tableIndex, List<String[]> data) {
        if (data == null || data.isEmpty())
            return;
        List<XWPFTable> tables = doc.getTables();
        if (tableIndex >= tables.size())
            return;
        XWPFTable table = tables.get(tableIndex);

        CTTbl ctTbl = table.getCTTbl();
        CTTblGrid grid = ctTbl.getTblGrid();
        List<CTRow> ctRows = ctTbl.getTrList();

        int cols = data.get(0).length; // N+1 列
        int rows = data.size(); // 11 行

        // 1. 调整列数（gridCol）
        int curCols = grid.sizeOfGridColArray();
        int lastW = 1634;
        if (curCols > 0) {
            lastW = grid.getGridColArray(curCols - 1).getW().intValue();
        }
        for (int i = curCols; i < cols; i++) {
            CTTblGridCol gc = grid.addNewGridCol();
            gc.setW(BigInteger.valueOf(lastW));
        }

        // 2. 为每行添加单元格（tc），带居中格式
        for (CTRow ctRow : ctRows) {
            int curTc = ctRow.sizeOfTcArray();
            for (int i = curTc; i < cols; i++) {
                CTTc tc = ctRow.addNewTc();
                CTTcPr tcPr = tc.addNewTcPr();
                CTTblWidth tcW = tcPr.addNewTcW();
                tcW.setW(BigInteger.valueOf(lastW));
                tcW.setType(STTblWidth.DXA);
                CTP p = tc.addNewP();
                CTPPr pPr = p.addNewPPr();
                CTJc jc = pPr.addNewJc();
                jc.setVal(STJc.CENTER);
                CTR r = p.addNewR();
                CTRPr rPr = r.addNewRPr();
                CTFonts fonts = rPr.addNewRFonts();
                fonts.setAscii("仿宋_GB2312");
                fonts.setHAnsi("仿宋_GB2312");
                fonts.setEastAsia("仿宋_GB2312");
                CTHpsMeasure sz = rPr.addNewSz();
                sz.setVal(BigInteger.valueOf(18));
                CTText t = r.addNewT();
                t.setStringValue("");
            }
        }

        // 调整列宽：第一列（字段名）加宽不换行，其他列（场次）缩窄
        int firstColW = 2400;
        int otherColW = 700;
        List<CTTblGridCol> gridCols = grid.getGridColList();
        for (int j = 0; j < gridCols.size(); j++) {
            gridCols.get(j).setW(BigInteger.valueOf(j == 0 ? firstColW : otherColW));
        }
        for (CTRow ctRow : ctRows) {
            List<CTTc> tcList = ctRow.getTcList();
            for (int j = 0; j < tcList.size(); j++) {
                CTTc tc = tcList.get(j);
                CTTcPr tcPr = tc.isSetTcPr() ? tc.getTcPr() : tc.addNewTcPr();
                CTTblWidth tcW = tcPr.isSetTcW() ? tcPr.getTcW() : tcPr.addNewTcW();
                tcW.setW(BigInteger.valueOf(j == 0 ? firstColW : otherColW));
                tcW.setType(STTblWidth.DXA);
            }
        }

        // 3. 填充数据（用 CT 结构，绕过 XWPFTable 缓存）
        for (int i = 0; i < rows && i < ctRows.size(); i++) {
            CTRow ctRow = ctRows.get(i);
            String[] rowData = data.get(i);
            for (int j = 0; j < rowData.length && j < ctRow.sizeOfTcArray(); j++) {
                setCellTextByCT(ctRow.getTcArray(j), rowData[j]);
            }
        }
    }

    private void setCellTextByCT(CTTc tc, String text) {
        List<CTP> pList = tc.getPList();
        if (pList.isEmpty())
            return;
        CTP p = pList.get(0);
        List<CTR> rList = p.getRList();
        if (rList.isEmpty()) {
            CTR r = p.addNewR();
            CTText t = r.addNewT();
            t.setStringValue(text != null ? text : "");
            return;
        }
        // 第一个 run 写新值，其余 run 清空，避免模板示例值残留
        for (int i = 0; i < rList.size(); i++) {
            CTR r = rList.get(i);
            List<CTText> tList = r.getTList();
            if (i == 0) {
                if (tList.isEmpty()) {
                    CTText t = r.addNewT();
                    t.setStringValue(text != null ? text : "");
                } else {
                    tList.get(0).setStringValue(text != null ? text : "");
                    for (int k = 1; k < tList.size(); k++) {
                        tList.get(k).setStringValue("");
                    }
                }
            } else {
                for (CTText t : tList) {
                    t.setStringValue("");
                }
            }
        }
    }

    /** 设置表格字体（仿宋_GB2312、小五/18半磅），表头（第一行）+ 第一列加粗 */
    private void setTableFontAndBold(XWPFTable table) {
        String fontName = "仿宋_GB2312";
        int fontSize = 18; // 小五 = 9pt = 18 半磅
        List<XWPFTableRow> rows = table.getRows();
        for (int i = 0; i < rows.size(); i++) {
            List<XWPFTableCell> cells = rows.get(i).getTableCells();
            for (int j = 0; j < cells.size(); j++) {
                XWPFTableCell cell = cells.get(j);
                boolean bold = (i == 0) || (j == 0);
                for (XWPFParagraph p : cell.getParagraphs()) {
                    for (XWPFRun run : p.getRuns()) {
                        run.setBold(bold);
                        run.setFontSize(fontSize);
                        CTRPr rPr = run.getCTR().isSetRPr() ? run.getCTR().getRPr() : run.getCTR().addNewRPr();
                        CTFonts fonts = rPr.isSetRFonts() ? rPr.getRFonts() : rPr.addNewRFonts();
                        fonts.setAscii(fontName);
                        fonts.setHAnsi(fontName);
                        fonts.setEastAsia(fontName);
                    }
                }
            }
        }
    }

    private void centerTable(XWPFDocument doc, int tableIndex) {
        List<XWPFTable> tables = doc.getTables();
        if (tableIndex >= tables.size())
            return;
        XWPFTable table = tables.get(tableIndex);
        for (XWPFTableRow row : table.getRows()) {
            for (XWPFTableCell cell : row.getTableCells()) {
                cell.setVerticalAlignment(XWPFTableCell.XWPFVertAlign.CENTER);
                for (XWPFParagraph p : cell.getParagraphs()) {
                    p.setAlignment(ParagraphAlignment.CENTER);
                }
            }
        }
    }

    /** 日数据计算结果 */
    private static class DailyRainResult {
        Map<String, Double> dayMaxMap = new LinkedHashMap<>(); // 日期 -> 当日最大站雨量
        Map<String, Double> dayAvgMap = new LinkedHashMap<>(); // 日期 -> 当日面雨量
        Map<String, String> dayMaxStationMap = new LinkedHashMap<>(); // 日期 -> 当日最大站雨量的站码
        Map<String, Map<String, Double>> dayStationRainMap = new LinkedHashMap<>(); // 日期 -> (站码 -> 日雨量)
    }
}
