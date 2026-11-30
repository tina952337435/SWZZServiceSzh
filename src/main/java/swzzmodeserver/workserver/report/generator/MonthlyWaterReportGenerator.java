package swzzmodeserver.workserver.report.generator;

import org.apache.poi.xwpf.usermodel.ParagraphAlignment;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTTbl;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTTblGrid;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTTblLayoutType;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTTblPr;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTTblGridCol;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTRow;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTTc;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTTcPr;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTTblWidth;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTVerticalJc;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTP;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTPPr;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTJc;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTR;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTRPr;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTFonts;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTHpsMeasure;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTOnOff;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTText;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTVMerge;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.STJc;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.STOnOff;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.STTblLayoutType;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.STVerticalJc;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.STMerge;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.STTblWidth;
import java.math.BigInteger;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.apache.poi.xwpf.usermodel.XWPFTableCell;
import org.apache.poi.xwpf.usermodel.XWPFTableRow;
import org.apache.xmlbeans.XmlCursor;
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
import swzzmodeserver.workserver.data.swzzdata.EmergencyResponseInfoData;
import swzzmodeserver.workserver.data.swzzflood.ST_AREA_BData;
import swzzmodeserver.workserver.data.swzzflood.ST_MONTHAVG_RData;
import swzzmodeserver.workserver.data.swzzflood.ST_RAINYDAY_RData;
import swzzmodeserver.workserver.data.swzzrtsq.RTSQST_PPTN_RData;
import swzzmodeserver.workserver.data.swzzrtsq.RTSQST_RVFCCH_BData;
import swzzmodeserver.workserver.data.swzzrtsq.RTSQST_STBPRP_BData;
import swzzmodeserver.workserver.data.swzzrtsq.ST_FLOW_RData;
import swzzmodeserver.workserver.data.swzzrtsq.ST_PSTAT_RData;
import swzzmodeserver.workserver.data.swzzrtsq.ST_RIVER_RData;
import swzzmodeserver.workserver.data.swzzrtsq.ST_RVAV_RData;
import swzzmodeserver.workserver.data.swzzrtsq.ST_STBPRP_B_QUData;
import swzzmodeserver.workserver.pojo.swzzdata.EmergencyResponseInfoPojo;
import swzzmodeserver.workserver.pojo.swzzflood.ST_AREA_BPojo;
import swzzmodeserver.workserver.pojo.swzzflood.ST_MONTHAVG_RPojo;
import swzzmodeserver.workserver.pojo.swzzflood.ST_RAINYDAY_RPojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.GetWaterViewNewPojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_PPTN_RPojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_FLOW_RPojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_PSTAT_RPojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_RIVER_RPojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_RVAV_RPojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_RVFCCH_BPojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_STBPRP_BPojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_STBPRP_B_QUPojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.TideTjPojo;
import swzzmodeserver.workserver.report.AbstractReportGenerator;
import swzzmodeserver.workserver.report.ReportRequest;
import swzzmodeserver.workserver.server.swzzrtsq.GetWaterViewNewServer;
import swzzmodeserver.workserver.server.swzzrtsq.TideTjServer;

import java.io.File;
import java.io.FileInputStream;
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
 * - 分区/全市多年平均面雨量 → ST_RAINYDAY_R + ST_AREA_B（SWZZ_FLOODTIDEDATA 库）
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
    private ST_RVAV_RData rvavRData;

    @Autowired
    protected ST_RIVER_RData stRiverRData;

    @Autowired
    private ST_FLOW_RData stFlowRData;

    @Autowired
    private RTSQST_RVFCCH_BData rvfcchData;

    @Autowired
    private GetWaterViewNewServer getWaterViewNewServer;

    @Autowired
    protected TideTjServer tideTjServer;

    @Autowired
    private RTSQST_PPTN_RData pptnData;

    @Autowired
    private ST_RAINYDAY_RData rainydayRData;

    @Autowired
    private ST_AREA_BData areaBData;

    @Autowired
    protected ST_MONTHAVG_RData monthavgRData;

    @Autowired
    private EmergencyResponseInfoData emergencyResponseData;

    @Value("${http.urlPath.dzxmTraeApi}")
    private String dzxmTraeApi;

    protected static final DecimalFormat df = new DecimalFormat("0.0");
    /** 表3 水位/潮位保留两位小数 */
    protected static final DecimalFormat df2 = new DecimalFormat("0.00");

    /** 雨量站点 PID */
    private static final String RAIN_PID = "201901101419326076-1-1";

    /** 潮位/表3 代表站各区域对应的站点分组 PID（对齐 C#，代表站按 PID 取，不再用防汛代表站 TIDE_PID） */
    protected static final String PID_HANGZHOUWAN = "2022052614021171914"; // 杭州湾
    protected static final String PID_CHANGJIANGKOU = "2022052614015889640"; // 长江口
    protected static final String PID_HUANGPUJIANG = "2022052614063941515"; // 黄浦江上游支流
    protected static final String PID_SUZHOUHE = "2022052614185892088"; // 苏州河（与黄浦江上游支流同属「黄浦江上游省市边界及苏州河」）
    protected static final String PID_HUANGPUJIANG_GL = "2022052614041099992"; // 黄浦江干流段（表3 沿江沿海及黄浦江干流组）

    /** 潮位详述文字各段硬编码代表站：[显示名, 站码]（站码来自 C# getQXKB_SWQK，不在表3 的 PID 分组里） */
    protected static final String[][] SWQK_GL_STATIONS = {
            { "杭州湾芦潮港站", "63405800" },
            { "长江口高桥站", "62701710" },
            { "黄浦江干流吴淞口站", "63401750" },
            { "黄浦公园站", "63401500" },
            { "米市渡站", "63401100" },
    };
    protected static final String[][] SWQK_ZLSZ_STATIONS = {
            { "黄浦江上游支流掘石港洙泾站", "63402300" },
            { "拦路港泖甸站", "63403100" },
            { "太浦河金泽站", "63403200" },
            { "大蒸塘东团站", "63402910" },
            { "黄良浦港枫围站", "63402500" },
            { "苏州河北新泾站", "63405150" },
    };
    protected static final String[][] SWQK_SLP_STATIONS = {
            { "青松片青浦南门", "63404000" },
            { "嘉宝北片嘉定南门", "63405480" },
            { "浦南东片张堰", "63401900" },
            { "浦东片南桥", "63404500" },
    };

    /**
     * 站码纠错表：历史分组里挂的废旧站码 → 现行站码。
     *
     * <p>黄浦江上游支流分组（{@link #PID_HUANGPUJIANG}）下的「茹塘」挂的是旧码 63402620，
     * 这个站码在 ST_STBPRP_B 里根本不存在，ST_RIVER_R 也没有数据，表3 会输出一整行空白
     * （站名/河流/区/月最高全空）。现行站码是 63402460。统一在 {@link #collectPidStcds}
     * 里归一化，表3 和潮位详述文字都能拿到正确站点。
     */
    private static final Map<String, String> STCD_ALIAS = new HashMap<>();

    static {
        STCD_ALIAS.put("63402620", "63402460"); // 茹塘：旧码 → 现行码
    }

    /** 按 {@link #STCD_ALIAS} 归一化站码，无对应关系时原样返回 */
    protected static String fixStcd(String stcd) {
        String fixed = STCD_ALIAS.get(stcd);
        return fixed != null ? fixed : stcd;
    }

    /** 表3「水利控制片」硬编码代表站：[站码, 片名]（站码/片名来自 C# getSWZHANTOPMonth） */
    private static final String[][] SLP_TABLE_STATIONS = {
            { "63405480", "嘉宝北片" },
            { "63404710", "蕰南片" },
            { "63404000", "青松片" },
            { "63404100", "青松片" },
            { "63404700", "淀北片" },
            { "63425120", "淀南片" },
            { "63401900", "浦南东片" },
            { "63404500", "浦东片" },
            { "63425700", "浦东片" },
            { "63404970", "浦东片" },
            { "63404830", "浦东片" },
            // 太北片代表站是莲盛 63403130。63403120 是「油墩港闸（闸内）」（BSNM/RVNM 都为空），
            // 串到表里会出现「太北片 / 油墩港闸（闸内） / 空 / 松江区」这种明显不是客户口径的行。
            { "63403130", "太北片" },
            { "63422860", "太南片" },
            { "62724645", "崇明岛片" },
            { "62701620", "横沙岛片" },
    };

    /** 表3 区域分组名（代表站按 PID 取，不再按 BSNM 分组） */
    protected static final String GROUP1_NAME = "沿江沿海及黄浦江干流";
    protected static final String GROUP2_NAME = "黄浦江上游省市边界及苏州河";

    /** 表格可用总宽（twips）= A4 纵向 11906 - 左右页边距 1800×2 */
    private static final int TABLE_TOTAL_W = 8306;

    /** 表1 各区雨量 7 列列宽（沿用模板 tblGrid） */
    private static final int[] W_TABLE1 = { 898, 1174, 1553, 918, 1339, 898, 1536 };

    /** 表2 场次列列宽：第一列字段名固定，其余场次列均分剩余宽度（列数随场次变化，运行时算） */
    private static final int W_TABLE2_FIRST_COL = 2400;

    /** 表3 潮位 9 列列宽（模板原为 8779，等比缩到 TABLE_TOTAL_W 以免超出版心） */
    protected static final int[] W_TABLE3 = { 1600, 1125, 1021, 671, 805, 939, 671, 804, 670 };

    // ===== 逐场暴雨说明 + 等值面图（$XQKB_BYNUMBER$ 段落）=====

    /** 等值面图尺寸：沿用 C# 的 6.74cm × 6.23cm（1cm = 360000 EMU） */
    private static final int RAIN_PIC_W_EMU = 2426400;
    private static final int RAIN_PIC_H_EMU = 2242800;

    /**
     * 暴雨图起始图号。模板降水章节已占用 图1 日平均雨量、图2 月雨量分布图、图3 各日最大雨量，
     * 故逐场暴雨图从 图4 起。注意模板「主要边界河道泄水量示意图」的图号是硬编码的 图6，
     * 当暴雨场次 ≥3 时会与后面的小节撞号，补流量章节时需要改成动态编号。
     */
    private static final int RAIN_FIG_START_NO = 4;

    /**
     * 逐场暴雨等值面图的色阶，对齐 C# dengzhixianXQKB.getColor：
     * 0~10 / 10~25 / 25~50 / 50~100 / 100~200 / ≥200 六档（绿→深绿→浅蓝→蓝→品红→紫红）。
     * 与月雨量分布图（图2）的色阶不同：图2 用的是月累计量级。
     */
    private static final List<Double> RAIN_PIC_LEVELS = Arrays.asList(0.01, 10.0, 25.0, 50.0, 100.0, 200.0);
    private static final List<String> RAIN_PIC_COLORS = Arrays.asList(
            "#A7F387", "#39BC39", "#62B7FE", "#0004F6", "#F801FA", "#800140");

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
        data.setTitle(year + "年" + month + "月上海地区水雨情概况");
        data.addPlaceholder("XQKB_YEAR", year);
        data.addPlaceholder("XQKB_QIHAO", String.valueOf(qihao));
        data.addPlaceholder("XQKB_TM", new SimpleDateFormat("yyyy年M月d日").format(new Date()));
        data.addPlaceholder("XQKB_TITLE", year + "年" + month + "月上海地区水雨情概况");

        // 1. 查雨量站点列表
        List<String> stcdList = getRainStcdList();

        // 2. 查站点基础信息
        Map<String, ST_STBPRP_BPojo> stationMap = new HashMap<>();
        Map<String, String> stcdToAddvnm = buildStationMaps(stcdList, stationMap);

        // 3. 查月降水（全市/各区）
        Map<String, Double> stationSumMap = queryMonthRain(stcdList, year, month);

        // 4. 查「分区 + 全市」多年平均面雨量（ST_RAINYDAY_R + ST_AREA_B，SWZZ_FLOODTIDEDATA 库）
        Map<String, Double> manyYearAreaMap = queryManyYearAreaRain(month);

        // 5. 查日降水，计算每日最大站雨量 + 每日面雨量
        DailyRainResult dailyRain = queryDailyRain(stcdList, year, month);

        // 6. 全市月均、多年平均（保留原始 double，供后面和常年同期做「多/少几成」比较）
        double cityAvgDrpVal = 0;
        {
            double sum = 0;
            int cnt = 0;
            for (double v : stationSumMap.values()) {
                sum += v;
                cnt++;
            }
            if (cnt > 0)
                cityAvgDrpVal = sum / cnt;
        }
        Double cityManyYearAvgVal = manyYearAreaMap.get("全市"); // 全市多年平均面雨量
        Double cityRainyDaysAvg = queryCityManyYearRainyDays(month); // 全市多年平均雨日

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
        List<String[]> areaRainTable = buildAreaRainTable(stationSumMap, manyYearAreaMap, stationMap, stcdToAddvnm);
        data.setTableData(areaRainTable);

        // 各暴雨场次的最大60min雨量：表2 和逐场说明都要用，算一次传下去
        // （computeDayMax60Rain 每次要把整天全市 5 分钟雨量拉出来，重复调用代价很高）
        Map<String, String[]> max60ByDay = new LinkedHashMap<>();
        for (Map.Entry<String, Double> e : dailyRain.dayMaxMap.entrySet()) {
            if (e.getValue() >= 50) {
                String[] m60 = computeDayMax60Rain(e.getKey(), stcdList);
                max60ByDay.put(e.getKey(), m60 != null ? m60 : new String[] { "", "", "" });
            }
        }

        // 表2 局部暴雨情况统计表（横向：字段做行，场次做列）
        data.setTable2Data(buildTable2Data(dailyRain, stationMap, stcdToAddvnm, max60ByDay));
        data.addPlaceholder("XQKB_MAXBYTITLE", year + "年" + month + "月上海市局部暴雨情况统计表");

        // 表3 潮（水）位情况（三、潮（水）位情况章节）
        data.setTable3Data(buildTideTable(year, month));
        data.addPlaceholder("XQKB_SWTJTILE", month + "月上海地区水位代表站统计表");
        // 潮（水）位详述文字（对齐 C# getQXKB_SWQK，靠 ST_MONTHAVG_R 多年平均潮位比较）
        String[] swqk = buildSwqkText(year, month);
        data.addPlaceholder("XQKB_SWQK", swqk[0]);
        data.addPlaceholder("XQKB_SWQKGL", swqk[1]);
        data.addPlaceholder("XQKB_SWQKZLSZ", swqk[2]);
        data.addPlaceholder("XQKB_SWQSLP", swqk[3]);

        // 四、流量（松浦大桥 + 黄渡，日均流量在 ST_RVAV_R）
        data.addPlaceholder("XQKB_LL", buildLlText(year, month));

        // 表4 太湖流域（太湖水位 + 五个报汛代表站）
        data.addPlaceholder("XQKB_THSW", buildThswText(year, month));
        data.addPlaceholder("XQKB_THSWCJ", buildThswcjText(year, month));
        data.addPlaceholder("XQKB_THSWTABEL", month + "月份太湖流域水情统计详见表4。");
        data.addPlaceholder("XQKB_THSWTITLE", year + "年" + month + "月太湖流域水位统计表");
        data.setTable4Data(buildTable4Data(year, month));

        // 表5 长江中下游（汉口 / 九江 / 大通 / 徐六泾）
        data.addPlaceholder("XQKB_CJSW", buildCjswText(year, month));
        data.addPlaceholder("XQKB_CJSWTABEL", month + "月长江中下游水情统计详见表5。");
        data.addPlaceholder("XQKB_CJSWTITLE", year + "年" + month + "月长江中下游水情统计表");
        data.setTable5Data(buildTable5Data(year, month));

        // 八、预警情况
        data.addPlaceholder("XQKB_YJQK", buildYjqkText(year, month));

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

        // 图4 起：逐场暴雨说明 + 每场一张等值面图（模板 $XQKB_BYNUMBER$ 段落）
        data.setRainBlocks(buildRainBlocks(dailyRain, stationMap, stcdToAddvnm, max60ByDay, chartSaveDir));

        // 11. 文字段落
        data.addPlaceholder("XQYB_ZONGTI",
                buildZongtiText(month, cityAvgDrpVal, cityManyYearAvgVal, dailyRain.dayMaxMap, totalStations,
                        overWarnCount));
        data.addPlaceholder("XQKB_JSQK", buildJsqkText(dailyRain.dayAvgMap, rainyDays, cityRainyDaysAvg));
        data.addPlaceholder("XQKB_JSQKKJ", buildJsqkkjText(areaRainTable));
        data.addPlaceholder("XQKB_BYNOTE", buildBynoteText(dailyRain, stationMap, stcdList, year, month));

        return data;
    }

    @Override
    protected void fillTemplate(XWPFDocument doc, ReportData data) throws Exception {
        // 文本占位符替换（$XQKB_BYNUMBER$ 不在 placeholders 里，留给下面按场次展开）
        DocxReplaceUtil.replaceText(doc, data.getPlaceholders());

        // 逐场暴雨：说明文字 + 等值面图 + 图题（替换掉 $XQKB_BYNUMBER$ 整个段落）
        if (data.getRainBlocks() != null && !data.getRainBlocks().isEmpty()) {
            fillRainstormSection(doc, data.getRainBlocks());
        }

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
            setTableFixedWidth(doc.getTables().get(0), W_TABLE1);
        }

        // 表2 局部暴雨情况统计表（第二个表格，横向：字段做行，场次做列）
        if (data.getTable2Data() != null && !data.getTable2Data().isEmpty()) {
            fillTable2(doc, 1, data.getTable2Data());
            centerTable(doc, 1);
            setTableFontAndBold(doc.getTables().get(1));
            setTableFixedWidth(doc.getTables().get(1),
                    buildTable2Widths(data.getTable2Data().get(0).length));
        }

        // 表3 潮（水）位情况（第三个表格，纵向：一行一站，区域列竖向合并）
        if (data.getTable3Data() != null && !data.getTable3Data().isEmpty()) {
            fillTable3(doc, 2, data.getTable3Data());
            centerTable(doc, 2);
            setTableFontAndBold(doc.getTables().get(2));
            setTableFixedWidth(doc.getTables().get(2), W_TABLE3);
        }

        // 表4 太湖流域水位统计表（第四个表格，模板已排好 5 个代表站行，只填值）
        if (data.getTable4Data() != null && !data.getTable4Data().isEmpty()) {
            fillTable4(doc, 3, data.getTable4Data());
        }

        // 表5 长江中下游水情统计表（第五个表格，模板已排好 4 个代表站行，只填值）
        if (data.getTable5Data() != null && !data.getTable5Data().isEmpty()) {
            fillTable5(doc, 4, data.getTable5Data());
        }

        // 关掉「中文与数字/西文自动间距」：Aspose 转 PDF 时按这项加的间距比 Word 宽得多，
        // 不关的话 PDF 里「降水量375.0mm」会变成「降水量 375.0mm」。放在最后，暴雨段落新加的段落也能覆盖到。
        DocxReplaceUtil.disableAsianAutoSpace(doc);
        // 页脚页码用的是主题字体 Calibri，Aspose 生成的子集里没有数字字形，页码会变成方框/问号，
        // 写死成中文字体，和正文用同一套字体数据
        DocxReplaceUtil.forceHeaderFooterFont(doc, "宋体");
        // 数字/西文统一用新罗马（Times New Roman），中文保持宋体/仿宋（客户要求）
        DocxReplaceUtil.forceNumberFont(doc, "Times New Roman");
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
    protected List<String> getRainStcdList() {
        List<String> pidList = Arrays.asList(RAIN_PID.split(","));
        List<ST_STBPRP_B_QUPojo> quList = quData.queryList(null, null, null, pidList);
        return quList.stream()
                .map(ST_STBPRP_B_QUPojo::getSTCD)
                .filter(s -> s != null && !s.isEmpty())
                .collect(Collectors.toList());
    }

    /** 构建 stcd -> 行政区 映射（中心城区合并） */
    protected Map<String, String> buildStationMaps(List<String> stcdList, Map<String, ST_STBPRP_BPojo> stationMap) {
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
    protected Map<String, Double> queryMonthRain(List<String> stcdList, String year, String month) {
        Map<String, Double> stationSumMap = new LinkedHashMap<>();
        try {
            int y = Integer.parseInt(year);
            int m = Integer.parseInt(month);
            LocalDate startDate = LocalDate.of(y, m, 1);
            LocalDate endDate = startDate.plusMonths(1).minusDays(1);
            // 面平均雨量改用日数据(STTDRCD='1')按站累加：月表(STTDRCD='5')来自 wds.monthdb 同步，
            // 经常没同步完整（10 月那条只有日数据累加的 ~1/3，面平均 42.8 vs 实际 138.7），
            // 日数据每天同步、可靠，累加即当月雨量
            List<String> sttdrcd = Arrays.asList("1");
            List<ST_PSTAT_RPojo> list = pstatData.selectListDay(stcdList,
                    startDate + " 00:00:00", endDate + " 23:59:59", sttdrcd);
            if (list != null) {
                for (ST_PSTAT_RPojo pojo : list) {
                    if (pojo.getSTCD() == null || pojo.getACCP() == null)
                        continue;
                    // 每站把当月各日 ACCP 累加成月雨量
                    stationSumMap.merge(pojo.getSTCD(), pojo.getACCP(), Double::sum);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return stationSumMap;
    }

    /**
     * 分区名归一化：不同表对同一分区的叫法略有差异（如 ST_STBPRP_B.ADDVNM 用「浦东新区」、
     * ST_AREA_B.AREANAME 用「浦东区」；崇明县/崇明区）。数据库不能改，这里统一成一种再匹配。
     */
    protected String normalizeAreaName(String name) {
        if (name == null) {
            return null;
        }
        String n = name.trim();
        n = n.replace("新区", "区"); // 浦东新区 → 浦东区
        n = n.replace("县", "区"); // 崇明县 → 崇明区
        return n;
    }

    /**
     * 查「分区 + 全市」多年平均面雨量。
     *
     * <p>
     * 数据源是 SWZZ_FLOODTIDEDATA 库的 ST_RAINYDAY_R（月累计雨日统计表），口径对齐 C#
     * {@code getAREADayTOP}：取 {@code MONTH=month 且 YEAR>=1991} 的记录，按 STCD 分组求 DRP
     * 的多年平均。
     * ST_RAINYDAY_R 的 STCD 对「全市」是固定值 {@code 310000}，对「分区」是 ST_AREA_B 表里该分区的 AID
     * （ST_AREA_B.AID ↔ AREANAME 关联，ATYPE=行政分区）。
     *
     * @return 分区名（已归一化） → 多年平均面雨量（含 key=「全市」）
     */
    protected Map<String, Double> queryManyYearAreaRain(String month) {
        Map<String, Double> result = new LinkedHashMap<>();
        try {
            int m = Integer.parseInt(month);
            // 1. 该月、1991 年以来所有雨日记录，按 STCD 分组累计 DRP 与年数
            Map<String, double[]> agg = new LinkedHashMap<>(); // STCD(AID) -> [DRP合计, 年数]
            List<ST_RAINYDAY_RPojo> list = rainydayRData.selectByMonthYear(m, 1991);
            if (list != null) {
                for (ST_RAINYDAY_RPojo p : list) {
                    if (p.getSTCD() == null || p.getDRP() == null)
                        continue;
                    double[] a = agg.computeIfAbsent(p.getSTCD(), k -> new double[2]);
                    a[0] += p.getDRP();
                    a[1] += 1;
                }
            }

            // 2. ST_AREA_B 行政分区：AID ↔ AREANAME（分区名做归一化，对齐 ST_STBPRP_B.ADDVNM 的叫法）
            Map<String, String> aidToName = new LinkedHashMap<>();
            Map<String, String> nameToAid = new LinkedHashMap<>();
            List<ST_AREA_BPojo> areas = areaBData.selectList(null, null, "行政分区");
            if (areas != null) {
                for (ST_AREA_BPojo a : areas) {
                    if (a.getAID() == null || a.getAREANAME() == null)
                        continue;
                    String name = normalizeAreaName(a.getAREANAME());
                    aidToName.put(a.getAID(), name);
                    nameToAid.putIfAbsent(name, a.getAID());
                }
            }

            // 3. 各行政分区多年平均面雨量
            for (Map.Entry<String, String> e : aidToName.entrySet()) {
                double[] a = agg.get(e.getKey());
                if (a != null && a[1] > 0) {
                    result.put(e.getValue(), a[0] / a[1]);
                }
            }

            // 4. 全市多年平均面雨量（STCD 固定 310000）
            double[] city = agg.get("310000");
            if (city != null && city[1] > 0) {
                result.put("全市", city[0] / city[1]);
            }

            // 5. 中心城区合并：ST_AREA_B 若没单独「中心城区」这一行，就把 7 个中心区并到一起
            if (!result.containsKey("中心城区")) {
                String[] central = { "中心城区", "徐汇区", "黄浦区", "杨浦区", "长宁区", "普陀区", "虹口区", "静安区" };
                double sum = 0, cnt = 0;
                for (String n : central) {
                    String aid = nameToAid.get(n);
                    if (aid != null && agg.get(aid) != null) {
                        sum += agg.get(aid)[0];
                        cnt += agg.get(aid)[1];
                    }
                }
                if (cnt > 0) {
                    result.put("中心城区", sum / cnt);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return result;
    }

    /**
     * 查全市多年平均雨日：ST_RAINYDAY_R 里 STCD=310000、MONTH=当月、YEAR>=1991 的 DAYS 平均。
     *
     * @return 多年平均雨日，无数据返回 null
     */
    protected Double queryCityManyYearRainyDays(String month) {
        try {
            int m = Integer.parseInt(month);
            List<ST_RAINYDAY_RPojo> list = rainydayRData.selectByMonthYear(m, 1991);
            double sum = 0;
            int cnt = 0;
            if (list != null) {
                for (ST_RAINYDAY_RPojo p : list) {
                    if ("310000".equals(p.getSTCD()) && p.getDAYS() != null) {
                        sum += p.getDAYS();
                        cnt++;
                    }
                }
            }
            return cnt > 0 ? sum / cnt : null;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /** 查日降水，计算每日最大站雨量 + 每日面雨量 */
    protected DailyRainResult queryDailyRain(List<String> stcdList, String year, String month) {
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
            // 面平均雨量 = 全市雨量合计 / 全部雨量站数（缺测按 0 计入分母，对齐 C# getXQKB_BYNUMBER）
            // 与逐场暴雨说明、表2「面降水」共用同一个定义，保证三处数字一致
            int totalStn = (stcdList != null) ? stcdList.size() : 0;
            for (Map.Entry<String, List<Double>> entry : dayRainMap.entrySet()) {
                double max = entry.getValue().stream().mapToDouble(Double::doubleValue).max().orElse(0.0);
                double sum = entry.getValue().stream().mapToDouble(Double::doubleValue).sum();
                double avg = totalStn > 0 ? sum / totalStn : 0.0;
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

    // ===================== 表3 潮（水）位情况 =====================

    /**
     * 构建表3「潮（水）位情况」数据，每行9列：
     * [区域, 站点, 河流, 区, 月最高, 月最高日期, 月平均, 警戒, 超警数]
     * 分组依据 ST_STBPRP_B.BSNM（地理区位，见 doc/防汛代表站地理区位更新.sql）：
     * 沿江沿海及黄浦江干流（长江口/杭州湾/黄浦江干流段）
     * 黄浦江上游省市边界及苏州河（黄浦江上游支流/片界河道）
     * 水利片（其余 BSNM 即片名，区域列直接放片名）
     */
    protected List<String[]> buildTideTable(String year, String month) {
        List<String[]> tableData = new ArrayList<>();
        try {
            int y = Integer.parseInt(year);
            int m = Integer.parseInt(month);
            LocalDate startDate = LocalDate.of(y, m, 1);
            LocalDate endDate = startDate.plusMonths(1).minusDays(1);
            String stime = startDate + " 00:00:00";
            String etime = endDate + " 23:59:59";

            // 1. 收集代表站站码（对齐 C# getSWZHANTOPMonth 的三组）：
            // 组1 沿江沿海及黄浦江干流 = 长江口 + 杭州湾 + 黄浦江干流段
            // 组2 黄浦江上游省市边界及苏州河 = 黄浦江上游支流 + 苏州河（去掉黄渡 63405100 / 曹家渡 63405200）
            // 组3 水利控制片 = 15 个硬编码站
            Set<String> g1Stcds = new LinkedHashSet<>(collectPidStcds(
                    PID_CHANGJIANGKOU, PID_HANGZHOUWAN, PID_HUANGPUJIANG_GL));
            Set<String> g2Stcds = new LinkedHashSet<>(collectPidStcds(PID_HUANGPUJIANG, PID_SUZHOUHE));
            g2Stcds.removeAll(Arrays.asList("63405100", "63405200"));

            Set<String> allStcds = new LinkedHashSet<>(g1Stcds);
            allStcds.addAll(g2Stcds);
            for (String[] s : SLP_TABLE_STATIONS) {
                allStcds.add(s[0]);
            }

            // 2. 按站码算潮位统计（不能用 TIDE_PID——那组是防汛代表站，与 C# 表3 代表站不是同一组，会错站）
            List<TideTjPojo> tideList = tideTjServer.selectTideTjByStcds(new ArrayList<>(allStcds), stime, etime);
            if (tideList == null || tideList.isEmpty()) {
                return tableData;
            }
            Map<String, TideTjPojo> tideMap = new HashMap<>();
            for (TideTjPojo t : tideList) {
                if (t.getSTCD() != null) {
                    tideMap.put(t.getSTCD(), t);
                }
            }

            // 3. 站点基础信息（河流 RVNM、区 ADDVNM）
            Map<String, ST_STBPRP_BPojo> stMap = new HashMap<>();
            List<ST_STBPRP_BPojo> stList = stationData.selectList(new ArrayList<>(allStcds), null);
            if (stList != null) {
                for (ST_STBPRP_BPojo s : stList) {
                    if (s.getSTCD() != null) {
                        stMap.put(s.getSTCD(), s);
                    }
                }
            }

            // 4. 拼行：组1 → 组2 → 水利片
            for (String stcd : g1Stcds) {
                TideTjPojo t = tideMap.get(stcd);
                if (t != null) {
                    tableData.add(buildTideRow(GROUP1_NAME, t, stMap));
                }
            }
            for (String stcd : g2Stcds) {
                TideTjPojo t = tideMap.get(stcd);
                if (t != null) {
                    tableData.add(buildTideRow(GROUP2_NAME, t, stMap));
                }
            }
            for (String[] s : SLP_TABLE_STATIONS) {
                TideTjPojo t = tideMap.get(s[0]);
                if (t != null) {
                    tableData.add(buildTideRow(s[1], t, stMap));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return tableData;
    }

    private String[] buildTideRow(String region, TideTjPojo t, Map<String, ST_STBPRP_BPojo> stMap) {
        ST_STBPRP_BPojo st = stMap.get(t.getSTCD());
        String[] row = new String[9];
        row[0] = region;
        row[1] = t.getSTNM() != null ? t.getSTNM() : "";
        row[2] = st != null && st.getRVNM() != null ? st.getRVNM() : "";
        row[3] = st != null && st.getADDVNM() != null ? st.getADDVNM() : "";
        row[4] = t.getMAXZ() != null ? df2.format(t.getMAXZ()) : "";
        row[5] = formatMDash(t.getMAXZTM());
        // 月平均：潮位站用平均高潮位 AVGHZ，水位站用平均水位 AVGZ（备注口径）
        if (t.getAVGHZ() != null) {
            row[6] = df2.format(t.getAVGHZ());
        } else if (t.getAVGZ() != null) {
            row[6] = df2.format(t.getAVGZ());
        } else {
            row[6] = "";
        }
        row[7] = t.getWRZ() != null ? df2.format(t.getWRZ()) : "";
        row[8] = t.getWRZCS() != null ? String.valueOf(t.getWRZCS()) : "";
        return row;
    }

    /** "yyyy-MM-dd HH:mm:ss" -> "M-d"（如 "6-16"） */
    private String formatMDash(String tm) {
        if (tm == null || tm.length() < 10) {
            return tm != null ? tm : "";
        }
        try {
            int m = Integer.parseInt(tm.substring(5, 7));
            int d = Integer.parseInt(tm.substring(8, 10));
            return m + "-" + d;
        } catch (Exception e) {
            return tm;
        }
    }

    // ===================== 潮（水）位详述文字（对齐 C# getQXKB_SWQK） =====================

    /**
     * 构建潮（水）位情况三段文字，返回 [XQKB_SWQK, XQKB_SWQKGL, XQKB_SWQKZLSZ, XQKB_SWQSLP]。
     *
     * <p>
     * 口径对齐 C# {@code getQXKB_SWQK}：用 ST_MONTHAVG_R（多年平均月最高潮位 / 多年月平均高潮位）
     * 与当月各站 MAXZ（月最高潮位）/ AVGHZ（月平均高潮位）做比较，输出「高Xm~Ym / 低Xm~Ym / 基本持平」。
     *
     * <p>
     * 区域按 ST_STBPRP_B_QU.PID（站点分组）取代表站，对齐 C#：杭州湾 / 长江口 / 黄浦江上游 三个 PID。
     * 注：C# 段1 里把「黄浦江上游」这个 PID 又标成「黄浦江干流」，沿用其标签。
     * XQKB_SWQSLP（水利控制片 4 水位站）月平均水位用 ST_MONTHAVG_R TYPE=「多年月平均高潮位」做基准。
     */
    protected String[] buildSwqkText(String year, String month) {
        String[] seg = new String[] { "", "", "", "" };
        try {
            int y = Integer.parseInt(year);
            int m = Integer.parseInt(month);
            LocalDate startDate = LocalDate.of(y, m, 1);
            LocalDate endDate = startDate.plusMonths(1).minusDays(1);

            // 1. 收集全部需要的代表站站码（区域 PID 代表站 + 硬编码代表站），再按站码算潮位统计。
            // 不能用表3 的 TIDE_PID——那组是防汛代表站，与潮位详述文字的代表站不是同一组（会漏站）。
            Set<String> allStcds = new LinkedHashSet<>(collectPidStcds(
                    PID_HANGZHOUWAN, PID_CHANGJIANGKOU, PID_HUANGPUJIANG, PID_SUZHOUHE));
            for (String[][] arr : new String[][][] { SWQK_GL_STATIONS, SWQK_ZLSZ_STATIONS, SWQK_SLP_STATIONS }) {
                for (String[] s : arr) {
                    allStcds.add(s[1]);
                }
            }
            List<TideTjPojo> tideList = tideTjServer.selectTideTjByStcds(new ArrayList<>(allStcds),
                    startDate + " 00:00:00", endDate + " 23:59:59");
            if (tideList == null || tideList.isEmpty()) {
                return seg;
            }
            Map<String, TideTjPojo> tideMap = new HashMap<>();
            for (TideTjPojo t : tideList) {
                if (t.getSTCD() != null) {
                    tideMap.put(t.getSTCD(), t);
                }
            }

            // 2. 多年平均潮位/水位（ST_MONTHAVG_R，TYPE 区分：多年平均月最高潮位 / 多年月平均高潮位）
            Map<String, Double> maxAvg = new HashMap<>(); // stcd -> 多年平均月最高潮位
            Map<String, Double> highAvg = new HashMap<>(); // stcd -> 多年月平均高潮位
            List<ST_MONTHAVG_RPojo> mavgList = monthavgRData.selectList(null, null, null);
            if (mavgList != null) {
                for (ST_MONTHAVG_RPojo p : mavgList) {
                    if (p.getMONTH() == null || p.getMONTH() != m || p.getAVGZ() == null || p.getSTCD() == null) {
                        continue;
                    }
                    if ("多年平均月最高潮位".equals(p.getTYPE())) {
                        maxAvg.put(p.getSTCD(), p.getAVGZ());
                    } else if ("多年月平均高潮位".equals(p.getTYPE())) {
                        highAvg.put(p.getSTCD(), p.getAVGZ());
                    }
                }
            }

            // 3. 按站点分组 PID 取各区域代表站（对齐 C#，不用 BSNM——BSNM 的站数对不上）
            List<TideTjPojo> hz = filterTideByPid(tideList, PID_HANGZHOUWAN);
            List<TideTjPojo> cjk = filterTideByPid(tideList, PID_CHANGJIANGKOU);
            // 黄浦江干流段（吴淞口以下）：不能拿 hpj 代替，hpj 是上游支流 + 苏州河
            List<TideTjPojo> gl = filterTideByPid(tideList, PID_HUANGPUJIANG_GL);
            // 长江口 + 黄浦江干流，客户端径合并成一句「长江口及黄浦江干流月平均高潮位…」
            List<TideTjPojo> cjkGl = new ArrayList<>(cjk);
            cjkGl.addAll(gl);
            // 黄浦江上游省市边界及苏州河 = 黄浦江上游支流 + 苏州河 两个 PID
            List<TideTjPojo> hpj = filterTideByPid(tideList, PID_HUANGPUJIANG, PID_SUZHOUHE);

            // 4. XQKB_SWQK：杭州湾 / 长江口 / 黄浦江上游 三区域月最高潮位与常年比较
            StringBuilder sb0 = new StringBuilder();
            sb0.append(regionMaxDesc("杭州湾", maxCha(hz, maxAvg)));
            sb0.append(regionMaxDesc("长江口", maxCha(cjk, maxAvg)));
            sb0.append(regionMaxDesc("黄浦江上游", maxCha(hpj, maxAvg)));
            seg[0] = sb0.toString();

            // 5. XQKB_SWQKGL：沿江沿海及黄浦江干流 + 5 个代表站
            StringBuilder sb1 = new StringBuilder();
            sb1.append("沿江沿海及黄浦江干流：").append(m).append("月，沿江沿海及黄浦江干流最高潮位均出现在天文大潮期间，")
                    .append("其中杭州湾月最高潮位与常年").append(rangeDesc(maxCha(hz, maxAvg))).append("，")
                    .append("长江口最高潮位与常年").append(rangeDesc(maxCha(cjk, maxAvg))).append("、")
                    .append("黄浦江干流最高潮位与常年").append(rangeDesc(maxCha(gl, maxAvg))).append("；")
                    .append("长江口及黄浦江干流月平均高潮位比常年").append(rangeDesc(highCha(cjkGl, highAvg)))
                    .append("，杭州湾月平均高潮位比常年").append(rangeDesc(highCha(hz, highAvg))).append("。");
            for (String[] s : SWQK_GL_STATIONS) {
                sb1.append(stationTideText(s[0], s[1], tideMap, maxAvg, highAvg));
            }
            seg[1] = sb1.toString();

            // 6. XQKB_SWQKZLSZ：黄浦江上游支流及苏州河 + 6 个代表站
            StringBuilder sb2 = new StringBuilder();
            sb2.append("黄浦江上游支流及苏州河：黄浦江上游月最高潮位和月平均高潮位比常年")
                    .append(rangeDesc(highCha(hpj, highAvg))).append("。");
            for (String[] s : SWQK_ZLSZ_STATIONS) {
                sb2.append(stationTideText(s[0], s[1], tideMap, maxAvg, highAvg));
            }
            seg[2] = sb2.toString();

            // 7. XQKB_SWQSLP：水利控制片（4 个水位站，月最高水位 vs 多年平均月最高潮位、月平均水位 vs 常年月平均水位）
            StringBuilder sb3 = new StringBuilder();
            sb3.append("水利控制片：水利控制片内水位").append(slpOverallDesc(tideMap, highAvg)).append("。");
            for (String[] s : SWQK_SLP_STATIONS) {
                sb3.append(stationWaterText(s[0], s[1], tideMap, maxAvg, highAvg));
            }
            seg[3] = sb3.toString();
        } catch (Exception e) {
            e.printStackTrace();
        }
        return seg;
    }

    /**
     * 水利控制片总体情况：4 个水位站「月平均水位 - 常年月平均水位」差值的平均数，
     * 在 ±0.05m 以内 → 「总体平稳」，否则按正负说「总体偏高 / 总体偏低」。
     *
     * <p>判法与 {@link #tideOverallDesc} 一致：用平均数而不是逐站判断，避免个别站的正常波动
     * 把整句带偏。代表站或常年值缺失时退回「总体平稳」（客户模板里这句话必须有内容，
     * 之前是硬编码的空格，生成出来是「水利控制片内水位       。」）。
     */
    protected String slpOverallDesc(Map<String, TideTjPojo> tideMap, Map<String, Double> highAvg) {
        String steady = "总体平稳";
        try {
            double sum = 0;
            int n = 0;
            for (String[] s : SWQK_SLP_STATIONS) {
                TideTjPojo t = tideMap.get(s[1]);
                Double avg = highAvg.get(s[1]);
                if (t != null && t.getAVGZ() != null && avg != null) {
                    sum += t.getAVGZ() - avg;
                    n++;
                }
            }
            if (n == 0) {
                return steady;
            }
            double avg = sum / n;
            if (Math.abs(avg) <= 0.05) {
                return steady;
            }
            return avg > 0 ? "总体偏高" : "总体偏低";
        } catch (Exception e) {
            e.printStackTrace();
            return steady;
        }
    }

    /** 按站点分组 PID（可多个，合并取并集）取站码集合（PID 在 SWZZ_RTSQ 库的 ST_STBPRP_B_QU，数据已同步对齐 C#） */
    protected Set<String> collectPidStcds(String... pids) {
        Set<String> stcds = new LinkedHashSet<>();
        try {
            for (String pid : pids) {
                List<ST_STBPRP_B_QUPojo> quList = quData.selectList("", "", null, pid, null);
                if (quList != null) {
                    for (ST_STBPRP_B_QUPojo p : quList) {
                        if (p.getSTCD() != null) {
                            stcds.add(fixStcd(p.getSTCD()));
                        }
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return stcds;
    }

    /** 从 tideList 里筛出指定 PID（可多个）下的站 */
    protected List<TideTjPojo> filterTideByPid(List<TideTjPojo> tideList, String... pids) {
        Set<String> stcds = collectPidStcds(pids);
        List<TideTjPojo> result = new ArrayList<>();
        for (TideTjPojo t : tideList) {
            if (t.getSTCD() != null && stcds.contains(t.getSTCD())) {
                result.add(t);
            }
        }
        return result;
    }

    /** 各站「月最高潮位 - 多年平均月最高潮位」差值，升序 */
    protected List<Double> maxCha(List<TideTjPojo> sts, Map<String, Double> maxAvg) {
        List<Double> chas = new ArrayList<>();
        for (TideTjPojo t : sts) {
            Double avg = maxAvg.get(t.getSTCD());
            if (avg != null && t.getMAXZ() != null) {
                chas.add(t.getMAXZ() - avg);
            }
        }
        Collections.sort(chas);
        return chas;
    }

    /** 各站「月平均高潮位 - 多年月平均高潮位」差值，升序 */
    protected List<Double> highCha(List<TideTjPojo> sts, Map<String, Double> highAvg) {
        List<Double> chas = new ArrayList<>();
        for (TideTjPojo t : sts) {
            Double avg = highAvg.get(t.getSTCD());
            if (avg != null && t.getAVGHZ() != null) {
                chas.add(t.getAVGHZ() - avg);
            }
        }
        Collections.sort(chas);
        return chas;
    }

    /** 区间描述：高Xm~Ym / 低Xm~Ym / 基本持平（X、Y 均为两位小数） */
    private String rangeDesc(List<Double> chas) {
        if (chas.isEmpty()) {
            return "基本持平";
        }
        double min = chas.get(0);
        double max = chas.get(chas.size() - 1);
        if (min > 0.1) {
            return "高" + df2.format(min) + "m~" + df2.format(max) + "m";
        }
        if (min < -0.1) {
            return "低" + df2.format(Math.abs(min)) + "m~" + df2.format(Math.abs(max)) + "m";
        }
        return "基本持平";
    }

    /** 某区域月最高潮位与常年比较的整句（如「杭州湾潮位偏高，月最高潮位比常年高0.22m~0.28m， 」） */
    private String regionMaxDesc(String regionName, List<Double> chas) {
        if (chas.isEmpty()) {
            return regionName + "与常年基本持平， ";
        }
        if (chas.get(0) > 0.1) {
            return regionName + "潮位偏高，月最高潮位比常年高" + df2.format(chas.get(0)) + "m~"
                    + df2.format(chas.get(chas.size() - 1)) + "m， ";
        }
        if (chas.get(0) < -0.1) {
            return regionName + "潮位偏低，月最高潮位比常年低" + df2.format(Math.abs(chas.get(0))) + "m~"
                    + df2.format(Math.abs(chas.get(chas.size() - 1))) + "m， ";
        }
        return regionName + "与常年基本持平， ";
    }

    /**
     * 单个代表站一句：「{站名}月最高潮位X.XXm，比常年同期{高/低X.XXm/基本持平}，[超警N次，]
     * 月平均高潮位X.XXm，比常年同期{高/低X.XXm/基本持平}。」无当月数据返回空串（与 C# 一致）。
     */
    private String stationTideText(String stnm, String stcd, Map<String, TideTjPojo> tideMap,
            Map<String, Double> maxAvg, Map<String, Double> highAvg) {
        TideTjPojo t = tideMap.get(stcd);
        if (t == null || t.getMAXZ() == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        sb.append(stnm).append("月最高潮位").append(df2.format(t.getMAXZ())).append("m，比常年同期")
                .append(chaDesc(t.getMAXZ(), maxAvg.get(stcd))).append("，");
        if (t.getWRZCS() != null && t.getWRZCS() > 0) {
            sb.append("超警").append(t.getWRZCS()).append("次，");
        }
        if (t.getAVGHZ() != null) {
            sb.append("月平均高潮位").append(df2.format(t.getAVGHZ())).append("m，比常年同期")
                    .append(chaDesc(t.getAVGHZ(), highAvg.get(stcd)));
        }
        sb.append("。");
        return sb.toString();
    }

    /**
     * 水利控制片单个水位站一句：「{站名}月最高水位X.XXm，比常年同期{高/低X.XXm/基本持平}，[超警N次，]
     * 月平均水位X.XXm，比常年同期{高/低X.XXm/基本持平}。」无当月数据返回空串。
     * 月最高水位用「多年平均月最高潮位」做基准，月平均水位用「多年月平均高潮位」做基准（对齐 C#）。
     */
    private String stationWaterText(String stnm, String stcd, Map<String, TideTjPojo> tideMap,
            Map<String, Double> maxAvg, Map<String, Double> highAvg) {
        TideTjPojo t = tideMap.get(stcd);
        if (t == null || t.getMAXZ() == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        sb.append(stnm).append("月最高水位").append(df2.format(t.getMAXZ())).append("m，比常年同期")
                .append(chaDesc(t.getMAXZ(), maxAvg.get(stcd))).append("，");
        if (t.getWRZCS() != null && t.getWRZCS() > 0) {
            sb.append("超警").append(t.getWRZCS()).append("次，");
        }
        if (t.getAVGZ() != null) {
            sb.append("月平均水位").append(df2.format(t.getAVGZ())).append("m，比常年同期")
                    .append(chaDesc(t.getAVGZ(), highAvg.get(stcd)));
        }
        sb.append("。");
        return sb.toString();
    }

    /** 单值比较描述：高X.XXm / 低X.XXm / 基本持平 */
    private String chaDesc(double cur, Double avg) {
        if (avg == null) {
            return "基本持平";
        }
        double cha = cur - avg;
        if (cha > 0) {
            return "高" + df2.format(cha) + "m";
        }
        if (cha < 0) {
            return "低" + df2.format(Math.abs(cha)) + "m";
        }
        return "基本持平";
    }

    // ===================== 流量（四、流量，XQKB_LL） =====================

    /**
     * 构建「四、流量」两段文字（松浦大桥 + 黄渡），对齐 C# getXQKB_LL 的格式：
     * 「黄浦江干流松浦大桥站月净泄水量X.XX亿m3，平均流量Xm3/s，比常年同期多/少X.X%，
     * 比{去年}年同期多/少X.X%。苏州河上游黄渡站，净泄量X.XX亿m3，平均流量Xm3/s，
     * 与常年同期多/少X.X%，比{去年}年同期多/少X.X%。」
     *
     * <p>
     * 数据源：
     * <ul>
     * <li>平均流量：ST_RVAV_R（STTDRCD=1 日均）当月 AVQ 平均（m³/s）。</li>
     * <li>月净泄水量 = 平均流量 × 当月天数 × 86400 / 1e8（亿m³）。</li>
     * <li>常年同期：ST_MONTHAVG_R TYPE=「多年平均月均值流量」的 AVGZ。</li>
     * <li>去年同期：ST_RVAV_R 去年同月日均 AVQ 平均。</li>
     * </ul>
     */
    protected String buildLlText(String year, String month) {
        StringBuilder sb = new StringBuilder();
        try {
            int y = Integer.parseInt(year);
            int m = Integer.parseInt(month);
            LocalDate startDate = LocalDate.of(y, m, 1);
            LocalDate endDate = startDate.plusMonths(1).minusDays(1);
            int daysInMonth = endDate.getDayOfMonth();

            List<String> stcds = Arrays.asList("63401120", "63405100"); // 松浦大桥 / 黄渡

            // 常年同期（多年平均月均值流量）
            Map<String, Double> avgFlowMap = new HashMap<>();
            List<ST_MONTHAVG_RPojo> mavgList = monthavgRData.selectList(null, null, null);
            if (mavgList != null) {
                for (ST_MONTHAVG_RPojo p : mavgList) {
                    if (p.getMONTH() != null && p.getMONTH() == m && p.getAVGZ() != null && p.getSTCD() != null
                            && "多年平均月均值流量".equals(p.getTYPE())) {
                        avgFlowMap.put(p.getSTCD(), p.getAVGZ());
                    }
                }
            }

            // 当月 / 去年同月 日均 AVQ 平均
            Map<String, Double> curAvg = avgAvq(stcds, startDate, endDate);
            Map<String, Double> lastAvg = avgAvq(stcds, startDate.minusYears(1), endDate.minusYears(1));

            sb.append(oneLlStation("黄浦江干流松浦大桥站", "63401120", true, curAvg, lastAvg, avgFlowMap,
                    daysInMonth, y - 1));
            sb.append(oneLlStation("苏州河上游黄渡站", "63405100", false, curAvg, lastAvg, avgFlowMap,
                    daysInMonth, y - 1));
        } catch (Exception e) {
            e.printStackTrace();
        }
        return sb.toString();
    }

    /** 某时段各站日均 AVQ 的平均（ST_RVAV_R STTDRCD=1，IDTM 减一天返回实际数据日期） */
    protected Map<String, Double> avgAvq(List<String> stcds, LocalDate startDate, LocalDate endDate) {
        Map<String, Double> result = new HashMap<>();
        List<ST_RVAV_RPojo> list = rvavRData.selectCompareList(stcds, "1",
                startDate + " 00:00:00", endDate + " 23:59:59");
        if (list != null) {
            Map<String, List<Double>> byStcd = new HashMap<>();
            for (ST_RVAV_RPojo p : list) {
                if (p.getSTCD() != null && p.getAVQ() != null) {
                    byStcd.computeIfAbsent(p.getSTCD(), k -> new ArrayList<>()).add(p.getAVQ());
                }
            }
            for (Map.Entry<String, List<Double>> e : byStcd.entrySet()) {
                result.put(e.getKey(), e.getValue().stream().mapToDouble(Double::doubleValue).average().orElse(0));
            }
        }
        return result;
    }

    /** 单站流量一句（松浦大桥 isSongpu=true 用「月净泄水量/比常年」，黄渡 false 用「净泄量/与常年」） */
    private String oneLlStation(String stnm, String stcd, boolean isSongpu, Map<String, Double> curAvg,
            Map<String, Double> lastAvg, Map<String, Double> avgFlowMap, int daysInMonth, int lastYear) {
        Double cur = curAvg.get(stcd);
        if (cur == null) {
            return "";
        }
        double netDischarge = cur * daysInMonth * 86400.0 / 1e8; // 亿m³
        Double chang = avgFlowMap.get(stcd);
        String changStr = chang != null ? pctDesc(cur, chang) : "";
        Double last = lastAvg.get(stcd);
        String lastStr = last != null ? pctDesc(cur, last) : "";

        StringBuilder sb = new StringBuilder();
        if (isSongpu) {
            sb.append(stnm).append("月净泄水量").append(df2.format(netDischarge)).append("亿m3，平均流量")
                    .append(fmtFlow(cur)).append("m3/s，比常年同期").append(changStr).append("，")
                    .append("比").append(lastYear).append("年同期").append(lastStr).append("。");
        } else {
            sb.append(stnm).append("，净泄水量").append(df2.format(netDischarge)).append("亿m3，平均流量")
                    .append(fmtFlow(cur)).append("m3/s，比常年同期").append(changStr).append("，")
                    .append("比").append(lastYear).append("年同期").append(lastStr).append("。");
        }
        return sb.toString();
    }

    /** 百分比比较描述：多X.X% / 少X.X%（基准为 0 时返回空串，由调用方跳过） */
    private String pctDesc(double cur, double avg) {
        if (avg == 0) {
            return "";
        }
        double pct = (cur - avg) / avg * 100;
        return (pct > 0 ? "多" : "少") + df.format(Math.abs(pct)) + "%";
    }

    /** 流量格式：1 位小数，去掉尾随 .0（701.0→701，26.2→26.2） */
    private String fmtFlow(double v) {
        String s = df.format(v);
        return s.endsWith(".0") ? s.substring(0, s.length() - 2) : s;
    }

    // ===================== 太湖流域（XQKB_THSW / XQKB_THSWCJ） =====================

    /** 太湖平均水位站（太湖水位，XQKB_THSW） */
    protected static final String TH_AVG_STCD = "63201999";

    /** 平望/嘉兴做过基面转换，读取的水位需 +0.26 */
    private static final double Z_BASE_CORRECTION = 0.26;
    private static final Set<String> Z_BASE_CORRECTION_STCDS = new HashSet<>(Arrays.asList("63205350", "63301150"));

    /** 太湖流域报汛代表站（XQKB_THSWCJ 逐个描述，太湖平均站另由 XQKB_THSW 描述） */
    private static final String[][] THSWCJ_STATIONS = {
            { "太湖西山站", "63201400" },
            { "瓜泾港瓜泾口站", "63205400" },
            { "太浦河平望站", "63205350" },
            { "浙江嘉兴站", "63301150" },
    };

    /** 表4 太湖流域水位统计表：行顺序与模板一致（太湖平均 / 西山 / 瓜泾口 / 平望 / 嘉兴） */
    private static final String[][] TH_TABLE_STATIONS = {
            { "太湖", TH_AVG_STCD },
            { "西山", "63201400" },
            { "瓜泾口", "63205400" },
            { "平望", "63205350" },
            { "嘉兴", "63301150" },
    };

    /** 太湖平均站（虚拟站）在 ST_RVFCCH_B 里没有 WRZ，表内警戒水位沿用模板值 3.8 */
    private static final double TH_AVG_WRZ_FALLBACK = 3.8;

    // ===================== 长江中下游（XQKB_CJSW / 表5） =====================

    /**
     * 表5 长江中下游代表站：行顺序与模板一致。
     * 每行 3 列：表内站名、站码、正文里的说法（客户样例只有汉口带「中游」前缀）。
     *
     * <p>客户 2026-10-16 拍板：徐六泾(60117400) 不需要，正文和表5 都不出 —— 它本来在
     * ST_FLOW_R 里就没有任何流量数据。模板比这里多预留的行由 {@code fillTable5} 删掉。
     */
    private static final String[][] CJ_TABLE_STATIONS = {
            { "汉口", "60112200", "中游汉口站" },
            { "九江", "60113400", "九江站" },
            { "大通", "60115000", "大通站" },
    };


    /**
     * 太湖水位（XQKB_THSW）：月初/月末（8时）、月最高/月最低+日期、比近十年同期均值。
     * 过程水位在 ST_RIVER_R（未做极值入库，极值现算），近十年同期均值在 ST_MONTHAVG_R。
     */
    private String buildThswText(String year, String month) {
        try {
            int y = Integer.parseInt(year);
            int m = Integer.parseInt(month);
            LocalDate first = LocalDate.of(y, m, 1);
            LocalDate nextFirst = first.plusMonths(1);
            String stime = first + " 08:00:00";
            String etime = nextFirst + " 08:00:00";

            List<ST_RIVER_RPojo> list = stRiverRData.selectListByTime(Arrays.asList(TH_AVG_STCD), stime, etime);
            if (list == null || list.isEmpty()) {
                return "";
            }
            Double chu = zAt8(list, first + " 08:00:00");
            Double mo = zAt8(list, nextFirst + " 08:00:00");

            double maxZ = -Double.MAX_VALUE, minZ = Double.MAX_VALUE;
            String maxTm = "", minTm = "";
            for (ST_RIVER_RPojo p : list) {
                if (p.getZ() == null || p.getTM() == null) {
                    continue;
                }
                if (p.getZ() > maxZ) {
                    maxZ = p.getZ();
                    maxTm = p.getTM();
                }
                if (p.getZ() < minZ) {
                    minZ = p.getZ();
                    minTm = p.getTM();
                }
            }
            if (maxZ == -Double.MAX_VALUE) {
                return "";
            }

            Double nearAvg = monthavgAvg(TH_AVG_STCD, m, "近十年同期最高水位均值");

            String trend = "";
            if (chu != null && mo != null) {
                trend = mo > chu ? "上升" : (mo < chu ? "下降" : "平稳");
            }
            StringBuilder sb = new StringBuilder();
            sb.append(m).append("月，太湖水位呈").append(trend).append("趋势，月初水位")
                    .append(fmt2(chu)).append("m，月末水位").append(fmt2(mo)).append("m，月最高水位")
                    .append(df2.format(maxZ)).append("m（").append(fmtMonthDay(maxTm)).append("）");
            if (nearAvg != null) {
                sb.append("，比近十年同期最高水位均值").append(fmtDiff(maxZ, nearAvg)).append("m");
            }
            sb.append("，月最低水位").append(df2.format(minZ)).append("m（").append(fmtMonthDay(minTm)).append("）。");
            return sb.toString();
        } catch (Exception e) {
            e.printStackTrace();
            return "";
        }
    }

    /**
     * 太湖流域五个报汛代表站超警情况（XQKB_THSWCJ）：各站月最高水位+日期、警戒水位(WRZ)、近十年同期最高水位。
     */
    private String buildThswcjText(String year, String month) {
        try {
            int y = Integer.parseInt(year);
            int m = Integer.parseInt(month);
            LocalDate first = LocalDate.of(y, m, 1);
            LocalDate nextFirst = first.plusMonths(1);
            String stime = first + " 08:00:00";
            String etime = nextFirst + " 08:00:00";

            // 警戒水位 WRZ（ST_RVFCCH_B）
            Map<String, Double> wrzMap = wrzMap();
            // 近十年同期最高水位（ST_MONTHAVG_R）
            Map<String, Double> nearMaxMap = new HashMap<>();
            for (ST_MONTHAVG_RPojo p : monthavgRData.selectList(null, null, null)) {
                if (p.getMONTH() != null && p.getMONTH() == m && p.getAVGZ() != null && p.getSTCD() != null
                        && "近十年同期最高水位均值".equals(p.getTYPE())) {
                    nearMaxMap.put(p.getSTCD(), p.getAVGZ());
                }
            }

            // 五个站（含太湖平均）月最高水位，算超警站数
            List<String> allStcds = new ArrayList<>();
            for (String[] s : THSWCJ_STATIONS) {
                allStcds.add(s[1]);
            }
            allStcds.add(TH_AVG_STCD);
            Map<String, Object[]> maxZMap = monthlyMaxZ(stRiverRData.selectListByTime(allStcds, stime, etime));
            int overWarn = 0;
            for (String stcd : allStcds) {
                Object[] z = maxZMap.get(stcd);
                Double wrz = wrzMap.get(stcd);
                if (z != null && wrz != null && (Double) z[0] > wrz) {
                    overWarn++;
                }
            }

            StringBuilder sb = new StringBuilder();
            sb.append("太湖流域五个报汛代表站中").append(overWarn).append("站出现超警水位");
            if (overWarn == 0) {
                sb.append("，其他报汛站水位正常");
            }
            sb.append("。");
            for (String[] s : THSWCJ_STATIONS) {
                Object[] z = maxZMap.get(s[1]);
                if (z == null) {
                    continue;
                }
                double maxZ = (Double) z[0];
                String tm = (String) z[1];
                Double wrz = wrzMap.get(s[1]);
                Double nearMax = nearMaxMap.get(s[1]);
                sb.append(s[0]).append(fmtMonthDay(tm)).append("出现月最高水位").append(df2.format(maxZ)).append("m");
                if (wrz != null) {
                    sb.append("，").append(warnDesc(maxZ, wrz)).append("警戒水位").append(df2.format(Math.abs(maxZ - wrz)))
                            .append("m");
                }
                if (nearMax != null) {
                    sb.append("，").append(nearDesc(maxZ, nearMax)).append("近十年同期最高水位均值")
                            .append(df2.format(Math.abs(maxZ - nearMax))).append("m");
                }
                sb.append("。");
            }
            return sb.toString();
        } catch (Exception e) {
            e.printStackTrace();
            return "";
        }
    }

    /** 各站月最高水位及对应时间（过程数据未做极值，这里现算；平望/嘉兴加基面转换 0.26） */
    private Map<String, Object[]> monthlyMaxZ(List<ST_RIVER_RPojo> list) {
        Map<String, Object[]> result = new HashMap<>();
        if (list == null) {
            return result;
        }
        for (ST_RIVER_RPojo p : list) {
            if (p.getSTCD() == null || p.getZ() == null || p.getTM() == null) {
                continue;
            }
            double z = p.getZ() + (Z_BASE_CORRECTION_STCDS.contains(p.getSTCD()) ? Z_BASE_CORRECTION : 0);
            Object[] cur = result.get(p.getSTCD());
            if (cur == null || z > (Double) cur[0]) {
                result.put(p.getSTCD(), new Object[] { z, p.getTM() });
            }
        }
        return result;
    }

    /**
     * 表4 太湖流域水位统计表（表4 第0行放表头年份，其后每行一个代表站）。
     *
     * <p>数据行 7 列依次为：月雨量(今年)、月雨量(去年)、月最高水位(今年)、月最高水位出现日期、
     * 平超天数、月最高水位(去年)、警戒水位。
     *
     * <p>「平超天数」按日历日统计：当天最高水位 ≥ 警戒水位(WRZ) 记一天。
     * 月雨量暂无数据源先留空；去年水位同样取 ST_RIVER_R（历史数据待迁移，取不到即留空）。
     */
    private List<String[]> buildTable4Data(String year, String month) {
        List<String[]> rows = new ArrayList<>();
        try {
            int y = Integer.parseInt(year);
            int m = Integer.parseInt(month);
            int lastYear = y - 1;
            LocalDate first = LocalDate.of(y, m, 1);
            LocalDate nextFirst = first.plusMonths(1);
            String ym = String.format("%04d-%02d", y, m);

            List<String> stcds = new ArrayList<>();
            for (String[] s : TH_TABLE_STATIONS) {
                stcds.add(s[1]);
            }
            Map<String, Double> wrzMap = wrzMap();
            List<ST_RIVER_RPojo> curList = stRiverRData.selectListByTime(stcds,
                    first + " 08:00:00", nextFirst + " 08:00:00");
            Map<String, Object[]> maxZMap = monthlyMaxZ(curList);
            Map<String, Map<String, Double>> dayMaxMap = dailyMaxZ(curList, ym);
            // 去年同期：ST_RIVER_R 目前只有今年数据，历史数据迁移过来后自动生效
            Map<String, Object[]> lastMaxZMap = monthlyMaxZ(stRiverRData.selectListByTime(stcds,
                    first.minusYears(1) + " 08:00:00", nextFirst.minusYears(1) + " 08:00:00"));

            rows.add(new String[] { year + "年", lastYear + "年", year + "年", "平超天数", lastYear + "年" });
            for (String[] s : TH_TABLE_STATIONS) {
                String stcd = s[1];
                Double wrz = wrzMap.get(stcd);
                if (wrz == null) {
                    wrz = TH_AVG_WRZ_FALLBACK;
                }
                Object[] z = maxZMap.get(stcd);
                Object[] lastZ = lastMaxZMap.get(stcd);
                Map<String, Double> dayMax = dayMaxMap.get(stcd);
                rows.add(new String[] {
                        "", // 月雨量（今年）：暂无数据源
                        "", // 月雨量（去年）：暂无数据源
                        z != null ? df2.format((Double) z[0]) : "",
                        z != null ? dayOfMonth((String) z[1]) + "日" : "",
                        dayMax != null ? String.valueOf(countOverWarnDays(dayMax, wrz)) : "",
                        lastZ != null ? df2.format((Double) lastZ[0]) : "",
                        fmtWrz(wrz),
                });
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return rows;
    }

    /** 各站「日历日 -> 当日最高水位」（嘉兴加基面转换；只统计本月，排除次月1日8时前的那条尾巴） */
    private Map<String, Map<String, Double>> dailyMaxZ(List<ST_RIVER_RPojo> list, String yearMonth) {
        Map<String, Map<String, Double>> result = new HashMap<>();
        if (list == null) {
            return result;
        }
        for (ST_RIVER_RPojo p : list) {
            if (p.getSTCD() == null || p.getZ() == null || p.getTM() == null || p.getTM().length() < 10
                    || !p.getTM().startsWith(yearMonth)) {
                continue;
            }
            double z = p.getZ() + (Z_BASE_CORRECTION_STCDS.contains(p.getSTCD()) ? Z_BASE_CORRECTION : 0);
            Map<String, Double> dayMap = result.get(p.getSTCD());
            if (dayMap == null) {
                dayMap = new HashMap<>();
                result.put(p.getSTCD(), dayMap);
            }
            String day = p.getTM().substring(0, 10);
            Double cur = dayMap.get(day);
            if (cur == null || z > cur) {
                dayMap.put(day, z);
            }
        }
        return result;
    }

    /** 平超天数：当日最高水位 ≥ 警戒水位 记一天 */
    private int countOverWarnDays(Map<String, Double> dayMaxMap, double wrz) {
        int count = 0;
        for (Double z : dayMaxMap.values()) {
            if (z != null && z >= wrz) {
                count++;
            }
        }
        return count;
    }

    /** 月最高水位出现日（"2026-08-17 13:20:00" -> "17"） */
    private String dayOfMonth(String tm) {
        if (tm == null || tm.length() < 10) {
            return "";
        }
        try {
            return String.valueOf(Integer.parseInt(tm.substring(8, 10)));
        } catch (Exception e) {
            return "";
        }
    }

    /** 警戒水位显示：最多 2 位小数并去掉尾随 0（3.80→3.8，3.65→3.65） */
    private String fmtWrz(double v) {
        String s = df2.format(v);
        while (s.endsWith("0")) {
            s = s.substring(0, s.length() - 1);
        }
        if (s.endsWith(".")) {
            s = s.substring(0, s.length() - 1);
        }
        return s;
    }

    /** 警戒水位 WRZ（ST_RVFCCH_B） */
    private Map<String, Double> wrzMap() {
        Map<String, Double> map = new HashMap<>();
        for (ST_RVFCCH_BPojo p : rvfcchData.selectList(null)) {
            if (p.getSTCD() != null && p.getWRZ() != null) {
                map.put(p.getSTCD(), p.getWRZ());
            }
        }
        return map;
    }

    // ===================== 长江中下游（XQKB_CJSW / 表5） =====================

    /**
     * 长江中下游水情（XQKB_CJSW）。
     *
     * <p>月最高水位取 ST_RIVER_R.Z、月最大流量取 ST_FLOW_R.Q，两者的统计窗口都是
     * **整个日历月**（1日0时–末日24时）—— 与太湖流域的水文月（1日8时–次月1日8时）不同，
     * 用 8 时窗口算汉口会差 0.04m（21.27 而非 21.31）。
     *
     * <p>「比近十年同期最高水位均值」「警戒水位 / 超警戒水位」分别等 ST_MONTHAVG_R
     * （TYPE=近十年同期最高水位均值）和 ST_RVFCCH_B.WRZ 入库，取不到就省略对应分句。
     */
    private String buildCjswText(String year, String month) {
        try {
            int y = Integer.parseInt(year);
            int m = Integer.parseInt(month);
            LocalDate first = LocalDate.of(y, m, 1);
            LocalDate last = first.plusMonths(1).minusDays(1);
            String stime = first + " 00:00:00";
            String etime = last + " 23:59:59";

            List<String> stcds = cjStcds();
            Map<String, Object[]> maxZMap = cjPeakMap(stRiverRData.selectListByTime(stcds, stime, etime), true);
            Map<String, Object[]> maxQMap = cjPeakMap(stFlowRData.selectHis(stcds, stime, etime), false);
            // 去年同期最大流量：ST_FLOW_R 目前只有今年数据，历史迁移过来后自动生效
            Map<String, Object[]> lastMaxQMap = cjPeakMap(stFlowRData.selectHis(stcds,
                    first.minusYears(1) + " 00:00:00", last.minusYears(1) + " 23:59:59"), false);

            Map<String, Double> nearMaxMap = monthavgTypeMap(m, "近十年同期最高水位均值");
            Map<String, Double> wrzMap = wrzMap();

            StringBuilder sb = new StringBuilder();
            sb.append(m).append("月，长江中下游水位");

            // 首句：整体比近十年同期偏高/偏低（各站差值取平均）
            int cmpCount = 0;
            double diffSum = 0;
            for (String[] s : CJ_TABLE_STATIONS) {
                Object[] z = maxZMap.get(s[1]);
                Double nearMax = nearMaxMap.get(s[1]);
                if (z != null && nearMax != null) {
                    diffSum += (Double) z[0] - nearMax;
                    cmpCount++;
                }
            }
            if (cmpCount > 0) {
                double avgDiff = diffSum / cmpCount;
                String trend = avgDiff < -0.05 ? "略低" : (avgDiff > 0.05 ? "略高" : "基本持平");
                sb.append("比近十年同期均值").append(trend).append("，");
            }

            // 超警戒：有 WRZ 的站逐个比，没有 WRZ 数据时按「均未出现」表述
            int overWarn = 0;
            for (String[] s : CJ_TABLE_STATIONS) {
                Object[] z = maxZMap.get(s[1]);
                Double wrz = wrzMap.get(s[1]);
                if (z != null && wrz != null && (Double) z[0] > wrz) {
                    overWarn++;
                }
            }
            sb.append(overWarn == 0 ? "均未出现超警戒水位。" : "有" + overWarn + "站出现超警戒水位。");

            for (String[] s : CJ_TABLE_STATIONS) {
                Object[] z = maxZMap.get(s[1]);
                if (z == null) {
                    continue;
                }
                double maxZ = (Double) z[0];
                sb.append(s[2]).append(dayOfMonth((String) z[1])).append("日出现月最高水位")
                        .append(df2.format(maxZ)).append("m");
                Double nearMax = nearMaxMap.get(s[1]);
                if (nearMax != null) {
                    sb.append("，比近十年同期最高水位均值").append(fmtDiff(maxZ, nearMax)).append("m");
                }
                Object[] q = maxQMap.get(s[1]);
                if (q != null) {
                    sb.append("；").append(dayOfMonth((String) q[1])).append("日出现月最大流量")
                            .append(fmtInt((Double) q[0])).append("m3/s");
                    Object[] lastQ = lastMaxQMap.get(s[1]);
                    double lastQv = lastQ != null ? (Double) lastQ[0] : 0;
                    if (lastQv > 0) {
                        double pct = ((Double) q[0] - lastQv) / lastQv * 100;
                        sb.append("，比去年同期最大流量偏").append(pct >= 0 ? "多" : "少")
                                .append(fmtTrim(Math.abs(pct))).append("%");
                    }
                }
                sb.append("。");
            }
            return sb.toString();
        } catch (Exception e) {
            e.printStackTrace();
            return "";
        }
    }

    /**
     * 表5 长江中下游水情统计表。
     *
     * <p>第 0 行是表头年份（8 格，与模板 CT 单元格 1..8 一一对应，null 表示保留模板原文）：
     * 月最高水位{今年年, —, —, —, 去年年} + 月最大流量{今年年, —, 去年年}；
     * 其后每行一个代表站，9 格：站名、月最高水位(今年)、出现日期、警戒水位、超警天数、
     * 月最高水位(去年)、月最大流量(今年)、出现日期、月最大流量(去年)。
     */
    private List<String[]> buildTable5Data(String year, String month) {
        List<String[]> rows = new ArrayList<>();
        try {
            int y = Integer.parseInt(year);
            int m = Integer.parseInt(month);
            int lastYear = y - 1;
            LocalDate first = LocalDate.of(y, m, 1);
            LocalDate last = first.plusMonths(1).minusDays(1);
            String stime = first + " 00:00:00";
            String etime = last + " 23:59:59";

            List<String> stcds = cjStcds();
            List<ST_RIVER_RPojo> curZ = stRiverRData.selectListByTime(stcds, stime, etime);
            Map<String, Object[]> maxZMap = cjPeakMap(curZ, true);
            Map<String, Object[]> lastMaxZMap = cjPeakMap(stRiverRData.selectListByTime(stcds,
                    first.minusYears(1) + " 00:00:00", last.minusYears(1) + " 23:59:59"), true);
            Map<String, Object[]> maxQMap = cjPeakMap(stFlowRData.selectHis(stcds, stime, etime), false);
            Map<String, Object[]> lastMaxQMap = cjPeakMap(stFlowRData.selectHis(stcds,
                    first.minusYears(1) + " 00:00:00", last.minusYears(1) + " 23:59:59"), false);
            Map<String, Double> wrzMap = wrzMap();
            // 「超警天数」按日历日统计，与表4 同口径
            Map<String, Map<String, Double>> dayMaxMap = dailyMaxZ(curZ, String.format("%04d-%02d", y, m));

            // 表头年份行：null 的格子（日期 / 警戒水位 / 超警天数）保留模板文字
            rows.add(new String[] {
                    year + "年", null, null, null, lastYear + "年", year + "年", null, lastYear + "年" });

            for (String[] s : CJ_TABLE_STATIONS) {
                String stcd = s[1];
                Object[] z = maxZMap.get(stcd);
                Object[] lastZ = lastMaxZMap.get(stcd);
                Object[] q = maxQMap.get(stcd);
                Object[] lastQ = lastMaxQMap.get(stcd);
                Double wrz = wrzMap.get(stcd);
                Map<String, Double> dayMax = dayMaxMap.get(stcd);
                rows.add(new String[] {
                        s[0],
                        z != null ? df2.format((Double) z[0]) : "",
                        z != null ? dayOfMonth((String) z[1]) + "日" : "",
                        wrz != null ? fmtWrz(wrz) : "",
                        (dayMax != null && wrz != null) ? String.valueOf(countOverWarnDays(dayMax, wrz)) : "",
                        lastZ != null ? df2.format((Double) lastZ[0]) : "",
                        q != null ? fmtInt((Double) q[0]) : "",
                        q != null ? dayOfMonth((String) q[1]) + "日" : "",
                        lastQ != null ? fmtInt((Double) lastQ[0]) : "",
                });
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return rows;
    }

    private List<String> cjStcds() {
        List<String> stcds = new ArrayList<>();
        for (String[] s : CJ_TABLE_STATIONS) {
            stcds.add(s[1]);
        }
        return stcds;
    }

    /**
     * 长江各站的月最高水位 / 月最大流量及出现时间（水位已做基面转换的站不受影响，
     * 长江 4 站都不在 Z_BASE_CORRECTION_STCDS 里）。
     *
     * <p>缺测值 0 要跳过：ST_FLOW_R 里不少时刻 Q=0（缺测补零），当成峰值会取到月初。
     * 水位不做这个过滤（Z 只在为 null 时跳过）。
     * <p>峰值并列时取**最早**的时刻（汉口 21.31m 从 16日20时持续到 17日2时，报「16日」）。
     */
    private Map<String, Object[]> cjPeakMap(List<?> list, boolean isZ) {
        Map<String, Object[]> result = new HashMap<>();
        if (list == null) {
            return result;
        }
        for (Object o : list) {
            String stcd;
            String tm;
            Double v;
            if (isZ) {
                ST_RIVER_RPojo p = (ST_RIVER_RPojo) o;
                stcd = p.getSTCD();
                tm = p.getTM();
                v = p.getZ();
            } else {
                ST_FLOW_RPojo p = (ST_FLOW_RPojo) o;
                stcd = p.getSTCD();
                tm = p.getTM();
                v = p.getQ();
            }
            if (stcd == null || tm == null || v == null || (!isZ && v <= 0)) {
                continue;
            }
            Object[] cur = result.get(stcd);
            if (cur == null) {
                result.put(stcd, new Object[] { v, tm });
            } else {
                double curV = (Double) cur[0];
                if (v > curV || (v == curV && tm.compareTo((String) cur[1]) < 0)) {
                    result.put(stcd, new Object[] { v, tm });
                }
            }
        }
        return result;
    }

    /** ST_MONTHAVG_R 里某月某 TYPE 的 站码 -> 平均值 */
    private Map<String, Double> monthavgTypeMap(int month, String type) {
        Map<String, Double> map = new HashMap<>();
        for (ST_MONTHAVG_RPojo p : monthavgRData.selectList(null, null, null)) {
            if (p.getSTCD() != null && p.getMONTH() != null && p.getMONTH() == month
                    && p.getAVGZ() != null && type.equals(p.getTYPE())) {
                map.put(p.getSTCD(), p.getAVGZ());
            }
        }
        return map;
    }

    /** 流量取整：31300.0 → 31300 */
    private String fmtInt(Double v) {
        return v != null ? String.valueOf(Math.round(v)) : "";
    }

    /** 最多 1 位小数并去掉尾随 0（28.3 → 28.3，22.0 → 22） */
    private String fmtTrim(double v) {
        String s = new DecimalFormat("0.0").format(v);
        return s.endsWith(".0") ? s.substring(0, s.length() - 2) : s;
    }

    // ===================== 八、预警情况（XQKB_YJQK） =====================

    /** 应急响应级别，从高到低（Ⅰ最高、Ⅳ最低），正文按这个顺序罗列 */
    private static final String[] YJ_LEVELS = { "Ⅰ", "Ⅱ", "Ⅲ", "Ⅳ" };

    /** EMERGENCY_RESPONSE_INFO.DEPTWX 里市级的值（区级记录不计入） */
    private static final String YJ_CITY_DEPT = "市级";

    /** EMERGENCY_RESPONSE_INFO.SIGNAL_STAGE 里「发布」的那一类（另一类是「解除」） */
    private static final String YJ_STAGE_START = "启动";

    /**
     * 预警情况（XQKB_YJQK）：市防汛指挥部当月发布的各级应急响应次数，如
     * 「8月，市防汛指挥部共发布防汛防台预警Ⅱ级应急响应2次，Ⅲ级应急响应3次，Ⅳ级应急响应5次。」
     *
     * <p>数据来自 SWZZ_DATA.EMERGENCY_RESPONSE_INFO，只统计 {@code DEPTWX=市级} 且
     * {@code SIGNAL_STAGE=启动} 的记录 —— 同一事件还有一条「解除」，不计入「发布」次数。
     * 次数为 0 的级别不写；三级都为 0 时写「未发布防汛防台应急响应」。
     *
     * <p>统计窗口取整个日历月（1日0时–末日24时），与表5 长江一致；应急响应是实时事件，
     * 不套水文月的 8 时边界。
     */
    protected String buildYjqkText(String year, String month) {
        try {
            int y = Integer.parseInt(year);
            int m = Integer.parseInt(month);
            LocalDate first = LocalDate.of(y, m, 1);
            LocalDate last = first.plusMonths(1).minusDays(1);

            List<EmergencyResponseInfoPojo> list = emergencyResponseData.selectStageByTime(
                    first + " 00:00:00", last + " 23:59:59");
            Map<String, Integer> counts = new HashMap<>();
            if (list != null) {
                for (EmergencyResponseInfoPojo p : list) {
                    if (!YJ_CITY_DEPT.equals(p.getDEPTWX()) || !YJ_STAGE_START.equals(p.getSIGNAL_STAGE())) {
                        continue;
                    }
                    String level = normalizeYjLevel(p.getSIGNAL_LEVEL());
                    if (level != null) {
                        counts.merge(level, 1, Integer::sum);
                    }
                }
            }

            StringBuilder parts = new StringBuilder();
            for (String level : YJ_LEVELS) {
                Integer c = counts.get(level);
                if (c != null && c > 0) {
                    if (parts.length() > 0) {
                        parts.append("，");
                    }
                    parts.append(level).append("级应急响应").append(c).append("次");
                }
            }

            StringBuilder sb = new StringBuilder();
            sb.append(m).append("月，市防汛指挥部");
            if (parts.length() == 0) {
                sb.append("未发布防汛防台应急响应。");
            } else {
                sb.append("共发布防汛防台预警").append(parts).append("。");
            }
            return sb.toString();
        } catch (Exception e) {
            e.printStackTrace();
            return "";
        }
    }

    /** 响应级别归一化：去掉「级」后缀，非 Ⅰ~Ⅳ 的返回 null */
    private String normalizeYjLevel(String level) {
        if (level == null) {
            return null;
        }
        String s = level.trim();
        if (s.endsWith("级")) {
            s = s.substring(0, s.length() - 1).trim();
        }
        for (String l : YJ_LEVELS) {
            if (l.equals(s)) {
                return l;
            }
        }
        return null;
    }

    /** 8时水位：取列表里 TM 等于指定 8时 的水位，取不到则取该时刻前后最近一条 */    protected Double zAt8(List<ST_RIVER_RPojo> list, String target) {
        ST_RIVER_RPojo best = null;
        long bestDiff = Long.MAX_VALUE;
        for (ST_RIVER_RPojo p : list) {
            if (p.getTM() == null || p.getZ() == null) {
                continue;
            }
            long diff = Math.abs(timeMs(p.getTM()) - timeMs(target));
            if (diff < bestDiff) {
                bestDiff = diff;
                best = p;
            }
        }
        return best != null ? best.getZ() : null;
    }

    private long timeMs(String tm) {
        try {
            return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").parse(tm.length() > 19 ? tm.substring(0, 19) : tm)
                    .getTime();
        } catch (Exception e) {
            return 0;
        }
    }

    /** ST_MONTHAVG_R 里某站某 TYPE 的 AVGZ（近十年同期） */
    private Double monthavgAvg(String stcd, int month, String type) {
        for (ST_MONTHAVG_RPojo p : monthavgRData.selectList(null, null, null)) {
            if (stcd.equals(p.getSTCD()) && p.getMONTH() != null && p.getMONTH() == month
                    && type.equals(p.getTYPE()) && p.getAVGZ() != null) {
                return p.getAVGZ();
            }
        }
        return null;
    }

    /** 2位小数（null 返回空串） */
    protected String fmt2(Double v) {
        return v != null ? df2.format(v) : "";
    }

    /** 差值描述：高X.XX / 低X.XX（对齐「比近十年同期均值高0.16m」） */
    private String fmtDiff(double cur, double avg) {
        double d = cur - avg;
        return (d >= 0 ? "高" : "低") + df2.format(Math.abs(d));
    }

    /** 警戒水位比较措辞：超出 / 略高于 / 低于 */
    private String warnDesc(double z, double wrz) {
        double d = z - wrz;
        if (d >= 0.1) {
            return "超出";
        }
        if (d > 0) {
            return "略高于";
        }
        return "低于";
    }

    /** 近十年同期最高水位比较措辞：高于 / 略高于 / 低于 */
    private String nearDesc(double z, double nearMax) {
        double d = z - nearMax;
        if (d >= 0.1) {
            return "高于";
        }
        if (d > 0) {
            return "略高于";
        }
        return "低于";
    }

    /** "yyyy-MM-dd HH:mm:ss" → "M月D日" */
    protected String fmtMonthDay(String tm) {
        if (tm == null || tm.length() < 10) {
            return tm != null ? tm : "";
        }
        try {
            return Integer.parseInt(tm.substring(5, 7)) + "月" + Integer.parseInt(tm.substring(8, 10)) + "日";
        } catch (Exception e) {
            return tm;
        }
    }

    // ===================== 文字生成 =====================

    /**
     * 总体情况：月均降水量 + 暴雨日期（按每日最大站雨量分级）+ 超警站点数
     */
    private String buildZongtiText(String month, double cityAvgDrp, Double cityManyYearAvg,
            Map<String, Double> dayMaxMap, int totalStations, int overWarnCount) {
        StringBuilder sb = new StringBuilder();
        sb.append(month).append("月，全市月平均降水量").append(df.format(cityAvgDrp)).append("mm");
        if (cityManyYearAvg != null) {
            sb.append("，比常年同期").append(df.format(cityManyYearAvg)).append("mm")
                    .append(compareToManyYear(cityAvgDrp, cityManyYearAvg));
        }
        sb.append("；");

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
            sb.append("特大暴雨").append(teDa.size()).append("次（").append(formatDays(teDa)).append("）。");
        } else if (!da.isEmpty()) {
            sb.append("大暴雨").append(da.size()).append("次（").append(formatDays(da)).append("）。");
        } else if (!bao.isEmpty()) {
            sb.append("暴雨").append(bao.size()).append("次（").append(formatDays(bao)).append("）。");
        }

        // 超警站点数
        // sb.append("全市").append(totalStations).append("个潮（水）位防汛代表站中超警共")
        // .append(overWarnCount).append("站次。");

        return sb.toString();
    }

    /**
     * 降水情况：雨日（含与多年平均雨日比较） + 旬面雨量 + 各等级天数
     */
    private String buildJsqkText(Map<String, Double> dayAvgMap, int rainyDays, Double cityRainyDaysAvg) {
        StringBuilder sb = new StringBuilder();
        sb.append("降水总体        。全市雨日共").append(rainyDays).append("天");
        if (cityRainyDaysAvg != null) {
            sb.append("，比常年同期").append(compareRainyDays(rainyDays, cityRainyDaysAvg)).append("，");
        } else {
            sb.append("。");
        }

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
            else if (v >= 0.1)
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

    /**
     * 面雨量与常年同期比较，返回「多X成」「少X成」「基本持平」（对齐 C# getQXKB_ZONGTI）：
     * 
     * <pre>
     * bili = (当前 - 常年) / 常年 * 10；biliZ = round(bili)；|biliZ| &le; 1 算基本持平，否则多/少成
     * </pre>
     */
    protected String compareToManyYear(double current, double avg) {
        if (avg == 0) {
            return "基本持平";
        }
        double bili = ((current - avg) / avg) * 10;
        int biliZ = (int) Math.rint(bili);
        if (Math.abs(biliZ) <= 1) {
            return "基本持平";
        }
        String ceng = numToChinese(Math.abs(biliZ));
        return bili < 0 ? "少" + ceng + "成" : "多" + ceng + "成";
    }

    /**
     * 雨日与多年平均雨日比较，返回「多X成」「少X成」「基本持平」（对齐 C# getXQYB_JSQKNew）：
     * 成数 = round(|雨日-常年| / 常年 * 10)，成数 > 1 才写多/少，否则基本持平。
     */
    protected String compareRainyDays(int current, double avg) {
        if (avg == 0) {
            return "基本持平";
        }
        double cha = current - avg;
        int ceng = (int) Math.rint(Math.abs(cha / avg) * 10);
        if (ceng > 1) {
            String cengStr = numToChinese(ceng);
            return cha < 0 ? "少" + cengStr + "成" : "多" + cengStr + "成";
        }
        return "基本持平";
    }

    /** 整数转中文数字（0-99，对应 C# NumToChinese 的「成」用法；≥100 回退阿拉伯数字） */
    protected String numToChinese(int n) {
        if (n < 0) {
            n = -n;
        }
        if (n >= 100) {
            return String.valueOf(n);
        }
        String[] digits = { "零", "一", "二", "三", "四", "五", "六", "七", "八", "九" };
        if (n < 10) {
            return digits[n];
        }
        int shi = n / 10, ge = n % 10;
        String s = (shi == 1 ? "" : digits[shi]) + "十";
        if (ge != 0) {
            s += digits[ge];
        }
        return s;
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

        // 暴雨天数分级：按「当日最大站雨量」分级，但只统计面雨量 ≥0.1mm 的雨日
        //（对齐 C#：u.DRP 分级 + u.AVGDRP ≥ 0.1，见非汛期 FXQ 的 appendRainGrade）。
        // 原来只看最大站雨量：一天里只有一个站落几滴（全市面雨量 <0.1）也会被算成小雨/中雨。
        int tcntDaBaoyu = 0, cntDaBaoyu = 0, cntBaoyu = 0, cntDayu = 0, cntZhongyu = 0, cntXiaoyu = 0;
        for (Map.Entry<String, Double> e : dailyRain.dayMaxMap.entrySet()) {
            Double avg = dailyRain.dayAvgMap.get(e.getKey());
            if (avg == null || avg < 0.1 || e.getValue() == null) {
                continue;
            }
            double v = e.getValue();
            if (v >= 200)
                tcntDaBaoyu++;
            else if (v >= 100)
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
        // 0 天的等级不写（客户 2026-11-19 要求），全 0 时给一句「未出现降雨」
        sb.append(joinRainLevels("全市发生", "，", "全市本月未出现降雨。",
                "特大暴雨", tcntDaBaoyu, "大暴雨", cntDaBaoyu, "暴雨", cntBaoyu,
                "大雨", cntDayu, "中雨", cntZhongyu, "小雨", cntXiaoyu));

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
     *
     * @return [站码, 雨量, 起始时间]
     */
    private String[] computeMax60Rain(List<String> stcdList, String year, String month) {
        try {
            int y = Integer.parseInt(year);
            int m = Integer.parseInt(month);
            LocalDate startDate = LocalDate.of(y, m, 1);
            LocalDate endDate = startDate.plusMonths(1).minusDays(1);
            // 60 分钟累计滑动和下推到数据库窗口函数算，只回最大一条；
            // 只查 PID 过滤后的 353 个雨量站，不再把整月全站 5 分钟雨量拉进内存
            List<ST_PPTN_RPojo> list = pptnData.selectMax60Rain(stcdList,
                    startDate + " 00:00:00", endDate + " 23:59:59");
            if (list == null || list.isEmpty()) {
                return null;
            }
            ST_PPTN_RPojo p = list.get(0);
            if (p.getDRP() == null) {
                return null;
            }
            return new String[] { p.getSTCD(), df.format(p.getDRP()), p.getTM() };
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * 计算某天（暴雨场次）的最大60分钟降雨量
     *
     * @return [站码, 雨量, 起始时间]
     */
    private String[] computeDayMax60Rain(String day, List<String> stcdList) {
        try {
            // 60 分钟累计滑动和下推到数据库窗口函数算，只回最大一条；只查 353 个雨量站
            List<ST_PPTN_RPojo> list = pptnData.selectMax60Rain(stcdList,
                    day + " 00:00:00", day + " 23:59:59");
            if (list == null || list.isEmpty()) {
                return null;
            }
            ST_PPTN_RPojo p = list.get(0);
            if (p.getDRP() == null) {
                return null;
            }
            return new String[] { p.getSTCD(), df.format(p.getDRP()), p.getTM() };
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * 生成表2「上海市局部暴雨情况统计表」数据（横向：字段做行，场次做列）
     */
    private List<String[]> buildTable2Data(DailyRainResult dailyRain, Map<String, ST_STBPRP_BPojo> stationMap,
            Map<String, String> stcdToAddvnm, Map<String, String[]> max60ByDay) {
        // 识别暴雨场次（每日最大站雨量 >=50mm 的天，按日期升序）
        List<String> stormDays = new ArrayList<>();
        for (Map.Entry<String, Double> entry : dailyRain.dayMaxMap.entrySet()) {
            if (entry.getValue() >= 50)
                stormDays.add(entry.getKey());
        }
        int n = stormDays.size();
        int totalStations = stationMap.size();

        String[][] max60Arr = new String[n][2];
        for (int i = 0; i < n; i++) {
            String[] m60 = max60ByDay.get(stormDays.get(i));
            max60Arr[i] = m60 != null ? m60 : new String[] { "", "", "" };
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
                // 「覆盖全市面积百分比」= 全市降水笼罩面积 = 有雨站数 / 全部站数（与逐场说明「笼罩面积」同口径）
                int rain = countRainStations(day, dailyRain);
                double percent = totalStations > 0 ? rain * 100.0 / totalStations : 0;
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

    /** 当日有雨（V>0）的站数，用于「笼罩面积 / 覆盖全市面积百分比」 */
    private int countRainStations(String day, DailyRainResult dailyRain) {
        int count = 0;
        Map<String, Double> stRain = dailyRain.dayStationRainMap.get(day);
        if (stRain != null) {
            for (double v : stRain.values()) {
                if (v > 0)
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
    protected double toDouble(String s) {
        if (s == null || s.isEmpty())
            return 0;
        try {
            return Double.parseDouble(s);
        } catch (Exception e) {
            return 0;
        }
    }

    // ===================== 逐场暴雨说明 + 等值面图 =====================

    /**
     * 构建「每场暴雨一段说明 + 一张等值面图」的内容块，对应 C# {@code getXQKB_BYNUMBER}。
     *
     * <p>
     * 与 C# 原版一致：先挑出当月<b>最高暴雨等级</b>，只描述落在该等级区间内的那些场次——
     * 当月有特大暴雨就只写特大暴雨场次，否则有大大暴雨就只写大暴雨场次，否则写全部暴雨场次。
     * 抬头按当天实际等级输出「局部暴雨 / 局部大暴雨 / 局部特大暴雨」（C# 硬编码"局部大暴雨"，这里修掉）。
     */
    private List<ReportData.RainBlock> buildRainBlocks(DailyRainResult dailyRain,
            Map<String, ST_STBPRP_BPojo> stationMap, Map<String, String> stcdToAddvnm,
            Map<String, String[]> max60ByDay, String saveDir) {
        List<ReportData.RainBlock> blocks = new ArrayList<>();

        // 当月最高暴雨等级 → 只描述该等级的场次
        double maxOfAll = 0;
        for (double v : dailyRain.dayMaxMap.values()) {
            if (v >= 50 && v > maxOfAll) {
                maxOfAll = v;
            }
        }
        if (maxOfAll < 50) {
            return blocks; // 无暴雨场次
        }
        double[] range = getLevelRange(maxOfAll); // [下限, 上限)

        int figNo = RAIN_FIG_START_NO;
        for (Map.Entry<String, Double> entry : dailyRain.dayMaxMap.entrySet()) {
            String day = entry.getKey();
            double maxDrp = entry.getValue();
            if (maxDrp < range[0] || maxDrp >= range[1]) {
                continue; // 不在最高等级区间内，不描述
            }
            String text = buildRainstormText(day, maxDrp, dailyRain, stationMap, stcdToAddvnm,
                    max60ByDay.get(day));

            // 当日等值面图：只送有雨量的站，0 值站会把插值面拉平
            Map<String, Double> dayRain = dailyRain.dayStationRainMap.get(day);
            Map<String, Double> positiveRain = new LinkedHashMap<>();
            if (dayRain != null) {
                for (Map.Entry<String, Double> e : dayRain.entrySet()) {
                    if (e.getValue() != null && e.getValue() > 0) {
                        positiveRain.put(e.getKey(), e.getValue());
                    }
                }
            }
            String imgName = fetchRainfallDistributionImage(positiveRain, stationMap, saveDir,
                    RAIN_PIC_LEVELS, RAIN_PIC_COLORS);
            String imgPath = imgName != null ? saveDir + File.separator + imgName : null;

            String caption = "图" + figNo + " " + formatDayCN(day) + "8时~" + formatNextDayNum(day) + "8时降水分布图";
            figNo++;

            blocks.add(new ReportData.RainBlock(text, imgPath, caption));
            System.out.println("[月报调试] 暴雨场次 " + day + " 最大日雨量=" + df.format(maxDrp)
                    + " 等值面图=" + (imgPath != null ? "成功" : "失败"));
        }
        return blocks;
    }

    /**
     * 单场暴雨说明文字，格式对齐 C# 9月样例：
     * 
     * <pre>
     * 9月18日局部暴雨：9月18日8时至19日8时，全市降水笼罩面积74.9%，面平均雨量10.3mm。
     * 降水最大为宝山区（34.3mm），最小为青浦区（0.5mm），降水量大于50mm达暴雨级别的测站9个，
     * 占比2.5%。最大降水量为宝山区顾村站68.0mm，最大60min降水量为宝山区顾村站52.5mm（23:05-0:05）。
     * </pre>
     */
    private String buildRainstormText(String day, double maxDrp, DailyRainResult dailyRain,
            Map<String, ST_STBPRP_BPojo> stationMap, Map<String, String> stcdToAddvnm,
            String[] max60) {
        int totalStations = stationMap.size();
        Map<String, Double> dayRain = dailyRain.dayStationRainMap.get(day);
        if (dayRain == null) {
            dayRain = Collections.emptyMap();
        }

        // 全市：笼罩面积（有雨站占比）、面平均雨量 —— 与表2「面降水」「覆盖全市面积百分比」同口径
        int rainStationCount = countRainStations(day, dailyRain);
        double coverPct = totalStations > 0 ? rainStationCount * 100.0 / totalStations : 0;
        // 面平均雨量直接取 dayAvgMap（queryDailyRain 已按「全市合计 / 全部站数」算好，与表2 面降水同一来源）
        double avgDrp = dailyRain.dayAvgMap.getOrDefault(day, 0.0);

        // 各区面平均，取最大/最小
        Map<String, double[]> areaAgg = new LinkedHashMap<>(); // 区名 -> [雨量合计, 站数]
        for (String stcd : stationMap.keySet()) {
            String area = stcdToAddvnm.get(stcd);
            if (area == null || area.isEmpty()) {
                continue;
            }
            double[] agg = areaAgg.computeIfAbsent(area, k -> new double[2]);
            agg[0] += dayRain.getOrDefault(stcd, 0.0);
            agg[1] += 1;
        }
        String maxAreaName = "", minAreaName = "";
        double maxAreaAvg = 0, minAreaAvg = 0;
        for (Map.Entry<String, double[]> e : areaAgg.entrySet()) {
            if (e.getValue()[1] <= 0) {
                continue;
            }
            double avg = e.getValue()[0] / e.getValue()[1];
            if (maxAreaName.isEmpty() || avg > maxAreaAvg) {
                maxAreaAvg = avg;
                maxAreaName = e.getKey();
            }
            if (minAreaName.isEmpty() || avg < minAreaAvg) {
                minAreaAvg = avg;
                minAreaName = e.getKey();
            }
        }

        // 达到本级暴雨的站点数/占比（与表2「达到级别站点数」「覆盖全市面积百分比」同口径）
        double lo = getLevelRange(maxDrp)[0];
        String grade = getRainGrade(maxDrp);
        int reach = countReachStations(day, maxDrp, dailyRain);
        double reachPct = totalStations > 0 ? reach * 100.0 / totalStations : 0;

        // 单站最大日雨量
        String maxStcd = dailyRain.dayMaxStationMap.get(day);
        String maxStDesc = describeStation(maxStcd, stationMap, stcdToAddvnm);
        double maxStRain = maxStcd != null ? dayRain.getOrDefault(maxStcd, maxDrp) : maxDrp;

        // 最大 60min 雨量（与表2 同一次计算的结果）
        String m60Desc = "";
        String m60Window = "";
        if (max60 != null && max60[0] != null && !max60[0].isEmpty()) {
            // max60 = [站码, 已格式化的雨量, 窗口起始时间]
            m60Desc = describeStation(max60[0], stationMap, stcdToAddvnm) + max60[1] + "mm";
            m60Window = formatHourMinWindow(max60[2]);
        }

        StringBuilder sb = new StringBuilder();
        sb.append(formatDayCN(day)).append("局部").append(grade).append("：");
        sb.append(formatDayCN(day)).append("8时至").append(formatNextDayNum(day)).append("8时，");
        sb.append("全市降水笼罩面积").append(String.format("%.1f", coverPct)).append("%，");
        sb.append("面平均雨量").append(df.format(avgDrp)).append("mm。");
        sb.append("降水最大为").append(maxAreaName).append("（").append(df.format(maxAreaAvg)).append("mm），");
        sb.append("最小为").append(minAreaName).append("（").append(df.format(minAreaAvg)).append("mm），");
        sb.append("降水量大于").append((int) lo).append("mm达").append(grade).append("级别的测站")
                .append(reach).append("个，占比").append(String.format("%.1f", reachPct)).append("%。");
        sb.append("最大降水量为").append(maxStDesc).append(df.format(maxStRain)).append("mm");
        // 5 分钟雨量缺失时不写这半句，避免出现"最大60min降水量为。"
        if (!m60Desc.isEmpty()) {
            sb.append("，最大60min降水量为").append(m60Desc);
            if (!m60Window.isEmpty()) {
                sb.append("（").append(m60Window).append("）");
            }
        }
        sb.append("。");
        return sb.toString();
    }

    /** "区名+站名+站" 的描述，如 "宝山区顾村站" */
    private String describeStation(String stcd, Map<String, ST_STBPRP_BPojo> stationMap,
            Map<String, String> stcdToAddvnm) {
        if (stcd == null || stcd.isEmpty()) {
            return "";
        }
        String area = stcdToAddvnm.getOrDefault(stcd, "");
        String name = getStationName(stcd, stationMap);
        if (name == null || name.isEmpty()) {
            return "";
        }
        return area + name + "站";
    }

    /** 暴雨等级名（与表2「暴雨级别」同口径） */
    private String getRainGrade(double maxDrp) {
        if (maxDrp >= 200)
            return "特大暴雨";
        else if (maxDrp >= 100)
            return "大暴雨";
        else
            return "暴雨";
    }

    /** "2026-09-18" -> "9月18日" */
    private String formatDayCN(String day) {
        if (day == null || day.length() < 10) {
            return day;
        }
        try {
            return Integer.parseInt(day.substring(5, 7)) + "月" + Integer.parseInt(day.substring(8, 10)) + "日";
        } catch (Exception e) {
            return day;
        }
    }

    /** "2026-09-18" -> "19日"（水文日 8时~次日8时，只带日号不带月份） */
    private String formatNextDayNum(String day) {
        try {
            return LocalDate.parse(day).plusDays(1).getDayOfMonth() + "日";
        } catch (Exception e) {
            return day;
        }
    }

    /** "2026-09-18 23:05:00" -> "23:05-0:05"（H:mm 不补零，对齐 C# 样例） */
    private String formatHourMinWindow(String startTime) {
        if (startTime == null || startTime.length() < 16) {
            return "";
        }
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            Date start = sdf.parse(startTime.length() > 19 ? startTime.substring(0, 19) : startTime);
            Date end = new Date(start.getTime() + 60 * 60 * 1000L);
            SimpleDateFormat hm = new SimpleDateFormat("H:mm");
            return hm.format(start) + "-" + hm.format(end);
        } catch (Exception e) {
            return "";
        }
    }

    /**
     * 调用外部API生成等值面图
     *
     * @return 文件名，失败返回 null
     */
    private String fetchRainfallDistributionImage(Map<String, Double> stationSumMap,
            Map<String, ST_STBPRP_BPojo> stationMap, String saveDir) {
        return fetchRainfallDistributionImage(stationSumMap, stationMap, saveDir,
                Arrays.asList(0.01, 100.0, 200.0, 300.0),
                Arrays.asList("#62FF62", "#00A600", "#00F7F7", "#0080FF"));
    }

    /**
     * 调用外部API生成雨量分布图（与水情快报降水分布图相同方法）
     *
     * @param levels 色阶分界值
     * @param colors 对应颜色
     * @return 文件名，失败返回 null
     */
    private String fetchRainfallDistributionImage(Map<String, Double> stationSumMap,
            Map<String, ST_STBPRP_BPojo> stationMap, String saveDir,
            List<Double> levels, List<String> colors) {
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
            requestBody.put("levels", levels != null ? levels : RAIN_PIC_LEVELS);
            requestBody.put("colors", colors != null ? colors : RAIN_PIC_COLORS);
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
    protected List<String[]> buildAreaRainTable(Map<String, Double> stationSumMap, Map<String, Double> manyYearAreaMap,
            Map<String, ST_STBPRP_BPojo> stationMap, Map<String, String> stcdToAddvnm) {
        List<String[]> tableData = new ArrayList<>();

        // 全市行（第一行）
        tableData.add(buildCityRow(stationSumMap, manyYearAreaMap, stationMap));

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
                    stationSumMap, manyYearAreaMap, stationMap));
        }
        // 按面雨量（row[1]）降序排序
        areaRows.sort((a, b) -> Double.compare(toDouble(b[1]), toDouble(a[1])));
        tableData.addAll(areaRows);
        return tableData;
    }

    private String[] buildCityRow(Map<String, Double> stationSumMap, Map<String, Double> manyYearAreaMap,
            Map<String, ST_STBPRP_BPojo> stationMap) {
        String[] row = new String[7];
        row[0] = "全市";

        double sum = 0;
        int cnt = 0;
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

        row[1] = cnt > 0 ? df.format(sum / cnt) : "";
        // 多年平均面雨量：直接取 ST_RAINYDAY_R「全市(310000)」的多年平均
        Double cityMy = manyYearAreaMap.get("全市");
        row[2] = cityMy != null ? df.format(cityMy) : "";
        row[3] = maxDrp > 0 ? df.format(maxDrp) : "";
        row[4] = getStationName(maxStation, stationMap);
        row[5] = minDrp != Double.MAX_VALUE ? df.format(minDrp) : "";
        row[6] = getStationName(minStation, stationMap);
        return row;
    }

    private String[] buildAreaRow(String area, List<String> stcds, Map<String, Double> stationSumMap,
            Map<String, Double> manyYearAreaMap, Map<String, ST_STBPRP_BPojo> stationMap) {
        String[] row = new String[7];
        row[0] = area;

        double sum = 0;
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
        }

        row[1] = df.format(sum / stcds.size());
        // 多年平均面雨量：分区名归一化后取（queryManyYearAreaRain 已按归一化名归好）
        Double areaMy = manyYearAreaMap.get(normalizeAreaName(area));
        row[2] = areaMy != null ? df.format(areaMy) : "";
        row[3] = df.format(maxDrp);
        row[4] = getStationName(maxStation, stationMap);
        row[5] = df.format(minDrp);
        row[6] = getStationName(minStation, stationMap);
        return row;
    }

    protected String getStationName(String stcd, Map<String, ST_STBPRP_BPojo> stationMap) {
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

        // 3. 填充数据（用 CT 结构，绕过 XWPFTable 缓存）
        for (int i = 0; i < rows && i < ctRows.size(); i++) {
            CTRow ctRow = ctRows.get(i);
            String[] rowData = data.get(i);
            for (int j = 0; j < rowData.length && j < ctRow.sizeOfTcArray(); j++) {
                setCellTextByCT(ctRow.getTcArray(j), rowData[j]);
            }
        }
    }

    /** 纵向填充表3（一行一站），区域列（第0列）相邻相同值竖向合并 */
    protected void fillTable3(XWPFDocument doc, int tableIndex, List<String[]> data) {
        if (data == null || data.isEmpty()) {
            return;
        }
        List<XWPFTable> tables = doc.getTables();
        if (tableIndex >= tables.size()) {
            return;
        }
        XWPFTable table = tables.get(tableIndex);

        // 模板表3 自带 9 列表头（第0行），数据行从第1行起逐行新增
        for (String[] rowData : data) {
            XWPFTableRow newRow = table.createRow();
            for (int j = 0; j < 9; j++) {
                String val = (j < rowData.length && rowData[j] != null) ? rowData[j] : "";
                setCellText(newRow.getCell(j), val);
            }
        }

        // 区域列（第0列）竖向合并：相邻行区域值相同则合并
        List<XWPFTableRow> rows = table.getRows();
        String prev = null;
        for (int i = 1; i < rows.size(); i++) {
            String region = (i - 1 < data.size() && data.get(i - 1)[0] != null) ? data.get(i - 1)[0] : "";
            boolean same = (prev != null && prev.equals(region));
            setVMerge(rows.get(i).getCell(0), !same);
            if (same) {
                setCellText(rows.get(i).getCell(0), "");
            }
            prev = region;
        }
    }

    /**
     * 填表4（太湖流域水位统计表）。
     *
     * <p>模板已排好 2 行表头 + 5 个代表站行，且表头「月最高水位」下 2026年 那格 gridSpan=2
     * （水位值 + 出现日期）、警戒水位列竖向合并 —— 行内单元格数不齐，所以只能按 CT 单元格下标回填，
     * 不能像表3 那样重建行。
     *
     * @param data 第 0 行 = 表头年份（5 格：今年、去年、今年、平超天数、去年）；其后每行一个代表站，7 格
     */
    private void fillTable4(XWPFDocument doc, int tableIndex, List<String[]> data) {
        List<XWPFTable> tables = doc.getTables();
        if (tableIndex >= tables.size()) {
            return;
        }
        List<CTRow> rows = tables.get(tableIndex).getCTTbl().getTrList();
        if (rows.size() < data.size() + 1) {
            return;
        }
        // 表头年份行（模板第1行）：CT 单元格 1..5 依次为 今年 / 去年 / 今年 / 平超天数 / 去年
        String[] head = data.get(0);
        List<CTTc> headCells = rows.get(1).getTcList();
        for (int j = 0; j < head.length && j + 1 < headCells.size(); j++) {
            setCellTextByCT(headCells.get(j + 1), head[j]);
        }
        // 代表站行（模板第2行起）：CT 单元格 1..7
        for (int i = 1; i < data.size(); i++) {
            List<CTTc> cells = rows.get(i + 1).getTcList();
            String[] vals = data.get(i);
            for (int j = 0; j < vals.length && j + 1 < cells.size(); j++) {
                setCellTextByCT(cells.get(j + 1), vals[j]);
            }
        }
    }

    /**
     * 填表5（长江中下游水情统计表）。
     *
     * <p>模板表头两行：「月最高水位」gridSpan=5、「月最大流量」gridSpan=3，第 1 行 9 格依次为
     * 站名(竖合并) / 今年年 / 日期 / 警戒水位 / 超警天数 / 去年年 / 今年年 / 日期 / 去年年。
     * 数据行 9 格与第 1 行一一对应，所以直接按 CT 下标整行回填。
     *
     * @param data 第 0 行为表头年份（8 格，对应模板第 1 行 CT 单元格 1..8，null 保留模板原文）；
     *             其后每行一个代表站，9 格
     */
    private void fillTable5(XWPFDocument doc, int tableIndex, List<String[]> data) {
        List<XWPFTable> tables = doc.getTables();
        if (tableIndex >= tables.size()) {
            return;
        }
        List<CTRow> rows = tables.get(tableIndex).getCTTbl().getTrList();
        if (rows.size() < data.size() + 1) {
            return;
        }
        // 表头年份行：模板第 1 行，CT 单元格 1..8
        String[] head = data.get(0);
        List<CTTc> headCells = rows.get(1).getTcList();
        for (int j = 0; j < head.length && j + 1 < headCells.size(); j++) {
            if (head[j] != null) {
                setCellTextByCT(headCells.get(j + 1), head[j]);
            }
        }
        // 代表站行：模板第 2 行起，9 格
        for (int i = 1; i < data.size(); i++) {
            List<CTTc> cells = rows.get(i + 1).getTcList();
            String[] vals = data.get(i);
            for (int j = 0; j < vals.length && j < cells.size(); j++) {
                setCellTextByCT(cells.get(j), vals[j] != null ? vals[j] : "");
            }
        }
        // 模板预留的代表站行比实际统计的多（如徐六泾），把多出来的整行删掉。
        // 保留 0..data.size()：第 0 行表头、第 1 行子表头（站名/日期/警戒水位…）、其后 data.size()-1 个代表站
        // 用 XWPFTable.removeRow 同时维护内部 rows 列表和 CT，避免裸 CT removeTr 留下孤儿段落，
        // 否则后面 disableAsianAutoSpace 遍历表格时会撞上 XmlValueDisconnectedException
        XWPFTable table = tables.get(tableIndex);
        for (int i = table.getRows().size() - 1; i > data.size(); i--) {
            table.removeRow(i);
        }
    }

    /** 在单元格写入文本（清空原有 run，写入第一个 run） */
    protected void setCellText(XWPFTableCell cell, String text) {
        List<XWPFParagraph> paras = cell.getParagraphs();
        XWPFParagraph p;
        if (paras == null || paras.isEmpty()) {
            p = cell.addParagraph();
        } else {
            p = paras.get(0);
        }
        List<XWPFRun> runs = p.getRuns();
        if (runs == null || runs.isEmpty()) {
            p.createRun().setText(text != null ? text : "");
        } else {
            runs.get(0).setText(text != null ? text : "", 0);
            for (int k = 1; k < runs.size(); k++) {
                runs.get(k).setText("", 0);
            }
        }
    }

    /** 设置单元格竖向合并：restart=true 合并起点，false 续合并（continue） */
    protected void setVMerge(XWPFTableCell cell, boolean restart) {
        CTTc ctTc = cell.getCTTc();
        CTTcPr tcPr = ctTc.isSetTcPr() ? ctTc.getTcPr() : ctTc.addNewTcPr();
        CTVMerge vMerge = tcPr.isSetVMerge() ? tcPr.getVMerge() : tcPr.addNewVMerge();
        vMerge.setVal(restart ? STMerge.RESTART : STMerge.CONTINUE);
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

    /**
     * 设置表格字体（仿宋_GB2312、小五），表头（第一行）+ 第一列加粗。
     *
     * <p>
     * 两个坑：
     * <ol>
     * <li>POI 的 {@code XWPFRun.setFontSize(int)} 参数单位是"磅"，内部会 ×2 存成半磅。
     * 传 18 得到的是 18pt（小二）而不是小五。小五 = 9pt = 18 半磅，因此这里直接写 CT 的 w:sz。</li>
     * <li>不能走 XWPFTableRow#getTableCells()：它取的是行对象的缓存，fillTable2 用
     * {@code ctRow.addNewTc()} 新增的单元格不在缓存里，会漏掉（表现为表2 新增的场次列字号/加粗不一致）。
     * 直接遍历 CT 结构可覆盖全部单元格。</li>
     * </ol>
     */
    protected void setTableFontAndBold(XWPFTable table) {
        String fontName = "仿宋_GB2312";
        BigInteger szHalfPoint = BigInteger.valueOf(18); // 小五 = 9pt = 18 半磅
        List<CTRow> rows = table.getCTTbl().getTrList();
        for (int i = 0; i < rows.size(); i++) {
            List<CTTc> cells = rows.get(i).getTcList();
            for (int j = 0; j < cells.size(); j++) {
                boolean bold = (i == 0) || (j == 0);
                for (CTP p : cells.get(j).getPList()) {
                    for (CTR r : p.getRList()) {
                        CTRPr rPr = r.isSetRPr() ? r.getRPr() : r.addNewRPr();
                        CTOnOff b = rPr.isSetB() ? rPr.getB() : rPr.addNewB();
                        b.setVal(bold ? STOnOff.TRUE : STOnOff.FALSE);
                        CTHpsMeasure sz = rPr.isSetSz() ? rPr.getSz() : rPr.addNewSz();
                        sz.setVal(szHalfPoint);
                        CTFonts fonts = rPr.isSetRFonts() ? rPr.getRFonts() : rPr.addNewRFonts();
                        fonts.setAscii(fontName);
                        fonts.setHAnsi(fontName);
                        fonts.setEastAsia(fontName);
                    }
                }
            }
        }
    }

    /**
     * 固定表格列宽（列宽不随内容伸缩）。
     *
     * <p>
     * Word 表格默认 {@code tblLayout=autofit}，会按内容自己重算列宽 —— 只写
     * {@code tblGrid}/{@code tcW} 是不生效的。必须显式设成 {@code fixed}，
     * 并让 tblW、tblGrid、每一行的 tcW 三者一致，才会照着给定值渲染。
     *
     * <p>
     * tcW 用 CT 遍历写：{@code XWPFTable.createRow()} / {@code ctRow.addNewTc()} 新增的行列
     * 不在 XWPF 行缓存里（见 {@link #setTableFontAndBold}）。
     *
     * @param colWidths 各列宽度（twips），逐列对应；列数多于数组时最后一列宽度沿用
     */
    protected void setTableFixedWidth(XWPFTable table, int[] colWidths) {
        if (colWidths == null || colWidths.length == 0) {
            return;
        }
        CTTbl ctTbl = table.getCTTbl();
        CTTblPr tblPr = ctTbl.getTblPr();
        CTTblLayoutType layout = tblPr.isSetTblLayout() ? tblPr.getTblLayout() : tblPr.addNewTblLayout();
        layout.setType(STTblLayoutType.FIXED);

        int total = 0;
        for (int w : colWidths) {
            total += w;
        }
        CTTblWidth tblW = tblPr.isSetTblW() ? tblPr.getTblW() : tblPr.addNewTblW();
        tblW.setW(BigInteger.valueOf(total));
        tblW.setType(STTblWidth.DXA);

        CTTblGrid grid = ctTbl.getTblGrid();
        for (int j = grid.sizeOfGridColArray(); j < colWidths.length; j++) {
            grid.addNewGridCol();
        }
        for (int j = 0; j < grid.sizeOfGridColArray(); j++) {
            grid.getGridColArray(j).setW(BigInteger.valueOf(colWidths[Math.min(j, colWidths.length - 1)]));
        }

        for (CTRow row : ctTbl.getTrList()) {
            List<CTTc> tcList = row.getTcList();
            for (int j = 0; j < tcList.size(); j++) {
                CTTcPr tcPr = tcList.get(j).isSetTcPr() ? tcList.get(j).getTcPr() : tcList.get(j).addNewTcPr();
                CTTblWidth tcW = tcPr.isSetTcW() ? tcPr.getTcW() : tcPr.addNewTcW();
                tcW.setW(BigInteger.valueOf(colWidths[Math.min(j, colWidths.length - 1)]));
                tcW.setType(STTblWidth.DXA);
            }
        }
    }

    /** 表2 列宽：第0列字段名固定宽，其余场次列均分剩余宽度 */
    private int[] buildTable2Widths(int cols) {
        int[] widths = new int[cols];
        widths[0] = W_TABLE2_FIRST_COL;
        if (cols > 1) {
            int rest = (TABLE_TOTAL_W - W_TABLE2_FIRST_COL) / (cols - 1);
            for (int j = 1; j < cols; j++) {
                widths[j] = rest;
            }
        }
        return widths;
    }

    // ===================== 逐场暴雨：写回 $XQKB_BYNUMBER$ 段落 =====================

    /**
     * 把逐场暴雨内容写回模板的 {@code $XQKB_BYNUMBER$} 段落：删掉占位段落，
     * 在原位置按「说明文字 / 居中等值面图 / 居中图题」三行一组，逐场展开。
     *
     * <p>
     * 段落样式从占位段落自身克隆（正文=仿宋_GB2312 四号、首行缩进2字符），
     * 图片和图题段落改成居中，与模板中 图1/图2/图3 的题注一致。
     */
    private void fillRainstormSection(XWPFDocument doc, List<ReportData.RainBlock> blocks) throws Exception {
        XWPFParagraph anchor = null;
        for (XWPFParagraph p : doc.getParagraphs()) {
            String t = p.getText();
            if (t != null && t.contains("$XQKB_BYNUMBER$")) {
                anchor = p;
                break;
            }
        }
        if (anchor == null) {
            return; // 模板没有该占位段落，不动
        }
        // 占位段落的 pPr/rPr 作为正文样式模板
        CTPPPrHolder style = new CTPPPrHolder(anchor);

        XWPFParagraph last = anchor;
        for (ReportData.RainBlock block : blocks) {
            last = insertAfter(doc, last, p -> {
                p.getCTP().setPPr(style.textPPr());
                if (block.getText() != null) {
                    addStyledRun(p, block.getText(), style.fontName(), style.textSzHalf(), false);
                }
            });

            if (block.getImagePath() != null && new File(block.getImagePath()).exists()) {
                ResultHolder<XWPFRun> picRun = new ResultHolder<>();
                last = insertAfter(doc, last, p -> {
                    p.getCTP().setPPr(style.centerPPr());
                    XWPFRun run = p.createRun();
                    picRun.value = run;
                });
                XWPFRun run = picRun.value;
                try (FileInputStream fis = new FileInputStream(block.getImagePath())) {
                    run.addPicture(fis, XWPFDocument.PICTURE_TYPE_PNG, block.getImagePath(),
                            RAIN_PIC_W_EMU, RAIN_PIC_H_EMU);
                }
            }

            if (block.getCaption() != null && !block.getCaption().isEmpty()) {
                last = insertAfter(doc, last, p -> {
                    p.getCTP().setPPr(style.centerPPr());
                    addStyledRun(p, block.getCaption(), style.fontName(), style.captionSzHalf(), false);
                });
            }
        }

        // 删掉占位段落本身（内容已全部展开在后面）
        int pos = doc.getPosOfParagraph(anchor);
        doc.removeBodyElement(pos);
    }

    /** 把段落样式从模板占位段落里抽出来，避免每段都去 copy 一遍 CT */
    private static class CTPPPrHolder {
        private final CTPPr pPr;
        private final String fontName;
        private final int textSzHalf;
        private final int captionSzHalf;

        CTPPPrHolder(XWPFParagraph anchor) {
            CTPPr src = anchor.getCTP().getPPr();
            this.pPr = src != null ? (CTPPr) src.copy() : CTPPr.Factory.newInstance();
            // 正文：取占位段落 run 的字体和字号（模板为 仿宋_GB2312 / sz=28 半磅 = 四号）
            String font = "仿宋_GB2312";
            int sz = 28;
            if (!anchor.getRuns().isEmpty()) {
                CTRPr rPr = anchor.getRuns().get(0).getCTR().getRPr();
                if (rPr != null && rPr.isSetRFonts() && rPr.getRFonts().getEastAsia() != null) {
                    font = rPr.getRFonts().getEastAsia();
                }
                if (rPr != null && rPr.isSetSz() && rPr.getSz().getVal() != null) {
                    sz = rPr.getSz().getVal().intValue();
                }
            }
            this.fontName = font;
            this.textSzHalf = sz;
            // 图题比正文小一号，对齐模板 图1/图2/图3 题注的 sz=24（小四）
            this.captionSzHalf = 24;
        }

        CTPPr textPPr() {
            return (CTPPr) pPr.copy();
        }

        /** 居中且去掉首行缩进的段落属性（图片、图题用） */
        CTPPr centerPPr() {
            CTPPr copy = (CTPPr) pPr.copy();
            if (copy.isSetInd()) {
                copy.unsetInd();
            }
            CTJc jc = copy.isSetJc() ? copy.getJc() : copy.addNewJc();
            jc.setVal(STJc.CENTER);
            return copy;
        }

        String fontName() {
            return fontName;
        }

        int textSzHalf() {
            return textSzHalf;
        }

        int captionSzHalf() {
            return captionSzHalf;
        }
    }

    /** 在 after 段落之后插入一个新段落，用 filler 填充后返回它 */
    private XWPFParagraph insertAfter(XWPFDocument doc, XWPFParagraph after,
            java.util.function.Consumer<XWPFParagraph> filler) {
        XmlCursor cursor = after.getCTP().newCursor();
        cursor.toEndToken();
        while (cursor.toNextToken() != XmlCursor.TokenType.START) {
            // 找到下一个 START 标记（下一个段落/表格）
        }
        XWPFParagraph created = doc.insertNewParagraph(cursor);
        filler.accept(created);
        return created;
    }

    /** 简单容器，用于在 lambda 里往外带值 */
    private static class ResultHolder<T> {
        T value;
    }

    /**
     * 加一个指定字体/字号的 run。
     *
     * <p>
     * 字号直接落 CT 的 {@code w:sz}（半磅）：{@code XWPFRun.setFontSize(int)} 的参数是"磅"，
     * 内部会 ×2，混用极易把四号写成小二，见 {@link #setTableFontAndBold}。
     */
    private void addStyledRun(XWPFParagraph p, String text, String fontName, int szHalfPoint, boolean bold) {
        XWPFRun run = p.createRun();
        run.setText(text);
        CTRPr rPr = run.getCTR().isSetRPr() ? run.getCTR().getRPr() : run.getCTR().addNewRPr();
        CTFonts fonts = rPr.isSetRFonts() ? rPr.getRFonts() : rPr.addNewRFonts();
        fonts.setAscii(fontName);
        fonts.setHAnsi(fontName);
        fonts.setEastAsia(fontName);
        rPr.addNewSz().setVal(BigInteger.valueOf(szHalfPoint));
        rPr.addNewSzCs().setVal(BigInteger.valueOf(szHalfPoint));
        if (bold) {
            CTOnOff b = rPr.isSetB() ? rPr.getB() : rPr.addNewB();
            b.setVal(STOnOff.TRUE);
        }
    }

    protected void centerTable(XWPFDocument doc, int tableIndex) {
        List<XWPFTable> tables = doc.getTables();
        if (tableIndex >= tables.size())
            return;
        XWPFTable table = tables.get(tableIndex);
        for (XWPFTableRow row : table.getRows()) {
            for (XWPFTableCell cell : row.getTableCells()) {
                // 不能调 cell.setVerticalAlignment()：POI 4.1.0 里它每次都 addNewVAlign()，
                // 模板单元格本来就有 <w:vAlign> 时会变成两个重复元素（Word 里属于非法结构）。
                CTTc ctTc = cell.getCTTc();
                CTTcPr tcPr = ctTc.isSetTcPr() ? ctTc.getTcPr() : ctTc.addNewTcPr();
                CTVerticalJc va = tcPr.isSetVAlign() ? tcPr.getVAlign() : tcPr.addNewVAlign();
                va.setVal(STVerticalJc.CENTER);
                for (XWPFParagraph p : cell.getParagraphs()) {
                    p.setAlignment(ParagraphAlignment.CENTER);
                }
            }
        }
    }

    /** 日数据计算结果 */
    protected static class DailyRainResult {
        Map<String, Double> dayMaxMap = new LinkedHashMap<>(); // 日期 -> 当日最大站雨量
        Map<String, Double> dayAvgMap = new LinkedHashMap<>(); // 日期 -> 当日面雨量
        Map<String, String> dayMaxStationMap = new LinkedHashMap<>(); // 日期 -> 当日最大站雨量的站码
        Map<String, Map<String, Double>> dayStationRainMap = new LinkedHashMap<>(); // 日期 -> (站码 -> 日雨量)
    }
}
