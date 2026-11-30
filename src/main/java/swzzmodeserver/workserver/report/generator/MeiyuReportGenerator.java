package swzzmodeserver.workserver.report.generator;

import org.apache.poi.xwpf.usermodel.ParagraphAlignment;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.apache.poi.xwpf.usermodel.XWPFTableCell;
import org.apache.poi.xwpf.usermodel.XWPFTableRow;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTTbl;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTTblGrid;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTTblGridCol;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTTblLayoutType;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTTblPr;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTTblWidth;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTRow;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTTc;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTTcPr;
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
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTDecimalNumber;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.STJc;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.STOnOff;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.STTblLayoutType;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.STMerge;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.STTblWidth;
import java.math.BigInteger;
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
import swzzmodeserver.workserver.data.swzzflood.MY_FLOODData;
import swzzmodeserver.workserver.data.swzzflood.ST_MONTHAVG_RData;
import swzzmodeserver.workserver.data.swzzflood.ST_YEARAVG_RData;
import swzzmodeserver.workserver.pojo.swzzflood.MY_FLOODPojo;
import swzzmodeserver.workserver.pojo.swzzflood.ST_MONTHAVG_RPojo;
import swzzmodeserver.workserver.pojo.swzzflood.ST_YEARAVG_RPojo;
import swzzmodeserver.workserver.data.swzzrtsq.RTSQST_PPTN_RData;
import swzzmodeserver.workserver.data.swzzrtsq.RTSQST_RVFCCH_BData;
import swzzmodeserver.workserver.data.swzzrtsq.RTSQST_STBPRP_BData;
import swzzmodeserver.workserver.data.swzzrtsq.ST_PSTAT_RData;
import swzzmodeserver.workserver.data.swzzrtsq.ST_RVAV_RData;
import swzzmodeserver.workserver.data.swzzrtsq.ST_STBPRP_B_QUData;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_PPTN_RPojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_PSTAT_RPojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_RVAV_RPojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_STBPRP_BPojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_STBPRP_B_QUPojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.TideTjPojo;
import swzzmodeserver.workserver.report.AbstractReportGenerator;
import swzzmodeserver.workserver.report.ReportRequest;
import swzzmodeserver.workserver.server.swzzrtsq.TideTjServer;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 梅雨期水雨情总结 生成器（reportType="梅雨期报"）。
 *
 * <p>与「水情月报」同属水情通报系列，但：
 * <ul>
 * <li>时间范围是「入梅日 ~ 出梅日」跨月区间（前端传 stime/etime），不是自然月；</li>
 * <li>表1 各区降水量只有 6 列（无「多年平均面雨量」列）；</li>
 * <li>表3 主要水位代表站按 地理区位 分 5 组（长江口/杭州湾/黄浦江干流段/黄浦江上游支流/水利控制片）；</li>
 * <li>没有 太湖流域 / 长江中下游 / 预警 章节；</li>
 * <li>「与常年比较」：入梅/出梅常年已给（6月19日/7月10日，见 {@link #ruichuMeiCompare}）；
 *     潮位/流量「比常年」仍缺数据源，先留空（待客户提供常年资料）。</li>
 * </ul>
 *
 * <p>数据来源与月报一致：降水 ST_PSTAT_R（STTDRCD='1' 日数据按区间累加）、
 * 站点 ST_STBPRP_B、潮位 TideTjServer、流量 ST_RVAV_R。
 */
@Component
public class MeiyuReportGenerator extends AbstractReportGenerator {

    @Autowired
    private ST_STBPRP_B_QUData quData;

    @Autowired
    private RTSQST_STBPRP_BData stationData;

    @Autowired
    private ST_PSTAT_RData pstatData;

    @Autowired
    private ST_RVAV_RData rvavRData;

    @Autowired
    private RTSQST_RVFCCH_BData rvfcchData;

    @Autowired
    private RTSQST_PPTN_RData pptnData;

    @Autowired
    private TideTjServer tideTjServer;

    @Autowired
    private MY_FLOODData myFloodData;

    @Autowired
    private ST_MONTHAVG_RData monthavgRData;

    @Autowired
    private ST_YEARAVG_RData yearavgRData;

    @Value("${http.urlPath.dzxmTraeApi}")
    private String dzxmTraeApi;

    private static final DecimalFormat df = new DecimalFormat("0.0");
    private static final DecimalFormat df2 = new DecimalFormat("0.00");

    /** 雨量站点 PID */
    private static final String RAIN_PID = "201901101419326076-1-1";

    /**
     * 潮（水）位防汛代表站分组 PID：表3 的站、潮位详述里的「全市 N 个代表站/超警 M 站次」
     * 都以这一组为准（与 /GetWaterViewNew/queryTideTj 同一口径）。
     */
    private static final String PID_TIDE_REPRESENT = "2026031114184492913-3";

    /**
     * 表3 地理区位 / 子片区 -> 站码。数组顺序即表内顺序，整体照客户 2026 年样例排：
     * 长江口、杭州湾、黄浦江干流段、黄浦江上游支流这 4 组只有一级（子片区留空，表里首格跨两格），
     * 水利控制片是「大类 + 子片区」两级。
     * PID 里若有这里没列到的新站，会按 PID 顺序补到表尾并打日志，不会静默丢站。
     */
    private static final String[][] TIDE_STATION_GROUPS = {
            { "62701710", "长江口", "" },           // 高桥
            { "63404572", "长江口", "" },           // 三甲港闸(外)
            { "62701500", "长江口", "" },           // 堡镇
            { "60117550", "长江口", "" },           // 崇明南门
            { "63405800", "杭州湾", "" },           // 芦潮港
            { "63405900", "杭州湾", "" },           // 金山嘴
            { "63401750", "黄浦江干流段", "" },     // 吴淞口
            { "63401500", "黄浦江干流段", "" },     // 黄浦公园
            { "63404400", "黄浦江干流段", "" },     // 沙港
            { "63401100", "黄浦江干流段", "" },     // 米市渡
            { "63403800", "黄浦江上游支流", "" },   // 商榻
            { "63403100", "黄浦江上游支流", "" },   // 泖甸
            { "63403200", "黄浦江上游支流", "" },   // 金泽
            { "63402910", "黄浦江上游支流", "" },   // 东团
            { "63402500", "黄浦江上游支流", "" },   // 枫围
            { "63402460", "黄浦江上游支流", "" },   // 茹塘
            { "63402300", "黄浦江上游支流", "" },   // 洙泾
            { "63405480", "水利控制片", "嘉宝北片" }, // 嘉定南门
            { "63405460", "水利控制片", "嘉宝北片" }, // 罗店
            { "63404710", "水利控制片", "蕰南片" },   // 志丹泵站
            { "63404770", "水利控制片", "蕰南片" },   // 江湾
            { "63404740", "水利控制片", "蕰南片" },   // 抚顺路桥
            { "63404700", "水利控制片", "淀北片" },   // 虹桥新桥
            { "63404750", "水利控制片", "淀北片" },   // 新泾闸（内）
            { "63404730", "水利控制片", "淀北片" },   // 三江路桥
            { "63425120", "水利控制片", "淀南片" },   // 北桥
            { "63404000", "水利控制片", "青松片" },   // 青浦南门
            { "63404100", "水利控制片", "青松片" },   // 陈坊桥
            { "63404830", "水利控制片", "浦东片" },   // 书院
            { "63425700", "水利控制片", "浦东片" },   // 祝桥
            { "63404970", "水利控制片", "浦东片" },   // 赵桥
            { "63404565", "水利控制片", "浦东片" },   // 杜行
            { "63404500", "水利控制片", "浦东片" },   // 奉贤南桥
            { "63404902", "水利控制片", "浦东片" },   // 奉城
            { "63401900", "水利控制片", "浦南东片" }, // 张堰
            { "63403130", "水利控制片", "太北片" },   // 莲盛
            { "63422860", "水利控制片", "太南片" },   // 朱枫闸
            { "62724645", "水利控制片", "崇明岛片" }, // 崇明新城
            { "62701560", "水利控制片", "长兴岛片" }, // 长兴跃进港
            { "62701620", "水利控制片", "横沙岛片" }, // 横沙新民
            { "63405200", "水利控制片", "片界河道" }, // 曹家渡
            { "63405150", "水利控制片", "片界河道" }, // 北新泾
            { "63405100", "水利控制片", "片界河道" }, // 黄渡
            { "63405000", "水利控制片", "片界河道" }, // 赵屯
    };

    /**
     * PID 里有、但客户 44 站口径不纳入的站：石洞口 HS020006 与三甲港闸(外)同 ORDERBYID，
     * 客户样例表3 没它，且其 6 月平均高潮位（约 2.48）明显异常、会把长江口组常年比较带偏。
     */
    private static final Set<String> TIDE_EXCLUDED_STCDS = new HashSet<>(Arrays.asList("HS020006"));

    /**
     * 表3「区」列：客户样例是短区名（浦东、崇明、静安…），而 ST_STBPRP_B.ADDVNM 给的是
     * 「浦东新区」「崇明区」，市中心几个站干脆只写「中心城区」。这里去掉「区/新区」后缀，
     * 并把只到「中心城区」的那几个站按下表补到具体区（取自客户 2026 年梅雨期报）。
     */
    private static final Map<String, String> TIDE_DISTRICT_OVERRIDE = new HashMap<>();
    static {
        TIDE_DISTRICT_OVERRIDE.put("63401500", "黄浦"); // 黄浦公园
        TIDE_DISTRICT_OVERRIDE.put("63405200", "静安"); // 曹家渡
        TIDE_DISTRICT_OVERRIDE.put("63405150", "长宁"); // 北新泾
        TIDE_DISTRICT_OVERRIDE.put("63404710", "静安"); // 志丹泵站
        TIDE_DISTRICT_OVERRIDE.put("63404770", "虹口"); // 江湾
        TIDE_DISTRICT_OVERRIDE.put("63404740", "普陀"); // 抚顺路桥
        TIDE_DISTRICT_OVERRIDE.put("63404750", "闵行"); // 新泾闸（内）
    }

    /** 「浦东新区」→浦东、「崇明区」→崇明；「中心城区」保留原样 */
    private String shortDistrict(String stcd, String addvnm) {
        String override = TIDE_DISTRICT_OVERRIDE.get(stcd);
        if (override != null) {
            return override;
        }
        if (addvnm == null || addvnm.trim().isEmpty()) {
            return "";
        }
        String d = addvnm.trim();
        if ("中心城区".equals(d)) {
            return d;
        }
        if (d.endsWith("新区")) {
            return d.substring(0, d.length() - 2);
        }
        if (d.length() > 1 && d.endsWith("区")) {
            return d.substring(0, d.length() - 1);
        }
        return d;
    }

    /** 代表站总数 / 超警站次：buildTideTable 跑完 selectTideTj 后写在这里，潮位文字直接用，避免重复查 */
    private int tideStationTotal;
    private int tideOverWarnTimes;

    /** buildTideTable 算好的 站码→潮位统计，潮位详述文字复用（避免重复 selectTideTj） */
    private Map<String, TideTjPojo> tideMapCache = new HashMap<>();

    /** 潮位详述文字的代表站（客户 2026 样例逐站名单，[站名(带河名前缀), 站码]） */
    private static final String[][] SWQK_GL_STATIONS = {
            { "杭州湾芦潮港站", "63405800" },
            { "黄浦江干流吴淞口站", "63401750" },
            { "黄浦公园站", "63401500" },
            { "米市渡站", "63401100" },
    };
    private static final String[][] SWQK_ZLSZ_STATIONS = {
            { "黄浦江上游支流掘石港洙泾站", "63402300" },
            { "拦路港泖甸站", "63403100" },
            { "大蒸塘东团站", "63402910" },
            { "黄良浦港枫围站", "63402500" },
            { "苏州河北新泾站", "63405150" },
    };
    private static final String[][] SWQK_SLP_STATIONS = {
            { "青松片青浦南门", "63404000" },
            { "嘉宝北片嘉定南门", "63405480" },
            { "浦南东片张堰", "63401900" },
            { "浦东片南桥", "63404500" },
    };

    /** SWQK 里点名的水利片（平均水位偏高/偏低）：[当前站码, 常年站码, 片名]。
     *  商榻片偏高；横沙岛片当前站是横沙新民、常年基准用横沙民星（客户 2026-11-05 口径）。 */
    private static final String[][] SLP_WATER_LEVEL_STATIONS = {
            { "63403800", "63403800", "商榻片" },
            { "62701620", "62701600", "横沙岛片" },
    };

    /** 表2 场次列列宽：第一列字段名固定宽，其余场次列均分剩余宽度 */

    /** 表3 主要水位代表站 9 列列宽 */
    /** 表3 主要水位代表站 9 个网格列列宽（对齐客户样例：地理区位 504+1210，共占两格） */
    private static final int[] W_TABLE3 = { 504, 1210, 1542, 820, 967, 1103, 857, 979, 789 };

    @Override
    public String getReportType() {
        return "梅雨期报";
    }

    @Override
    protected String getTemplateName() {
        return "MeiyuReport.docx";
    }

    @Override
    protected String getOutputDirName() {
        return "meiyu";
    }

    @Override
    protected ReportData extractData(ReportRequest params) throws Exception {
        // 入梅/出梅（stime/etime，格式 yyyy-MM-dd 或 yyyy-MM-dd HH:mm:ss）
        String stime = params.getStime();
        String etime = params.getEtime();
        String nowYear = new SimpleDateFormat("yyyy").format(new Date());
        String year = (stime != null && stime.length() >= 10) ? stime.substring(0, 4) : nowYear;
        LocalDate startDate = parseDate(stime);
        LocalDate endDate = parseDate(etime);
        if (startDate == null || endDate == null) {
            throw new RuntimeException("请传入入梅日(stime)和出梅日(etime)，格式 yyyy-MM-dd");
        }
        if (endDate.isBefore(startDate)) {
            throw new RuntimeException("出梅日不能早于入梅日");
        }
        int meiyuDays = (int) java.time.temporal.ChronoUnit.DAYS.between(startDate, endDate) + 1; // 含首尾
        int startMonth = startDate.getMonthValue();
        int startDay = startDate.getDayOfMonth();
        int endMonth = endDate.getMonthValue();
        int endDay = endDate.getDayOfMonth();

        ReportData data = new ReportData();

        // 期号
        int qihao = calculateNextQihao(params);

        // 封面占位符
        data.setTitle(year + "年上海地区梅雨期水雨情总结");
        data.addPlaceholder("XQKB_YEAR", year);
        data.addPlaceholder("XQKB_QIHAO", String.valueOf(qihao));
        data.addPlaceholder("XQKB_TM", new SimpleDateFormat("yyyy年M月d日").format(new Date()));
        data.addPlaceholder("XQKB_TITLE", year + "年上海地区梅雨期水雨情总结");

        // 1. 雨量站点列表 + 站点信息
        List<String> stcdList = getRainStcdList();
        Map<String, ST_STBPRP_BPojo> stationMap = new HashMap<>();
        Map<String, String> stcdToAddvnm = buildStationMaps(stcdList, stationMap);

        // 2. 各站梅雨期累计雨量（日数据按区间累加）
        Map<String, Double> stationSumMap = queryRainSumInRange(stcdList, startDate, endDate);

        // 3. 逐日雨量
        DailyRainResult dailyRain = queryDailyRain(stcdList, startDate, endDate);

        // 4. 表1 各区降水量（6 列）
        List<String[]> areaRainTable = buildAreaRainTable(stationSumMap, stationMap, stcdToAddvnm);
        data.setTableData(areaRainTable);

        // 5. 各暴雨场次最大60min雨量（表2 + 逐场说明共用）
        Map<String, String[]> max60ByDay = new LinkedHashMap<>();
        for (Map.Entry<String, Double> e : dailyRain.dayMaxMap.entrySet()) {
            if (e.getValue() >= 50) {
                String[] m60 = computeDayMax60Rain(e.getKey(), stcdList);
                max60ByDay.put(e.getKey(), m60 != null ? m60 : new String[] { "", "", "" });
            }
        }

        // 6. 表2 局部暴雨情况统计表
        data.setTable2Data(buildTable2Data(dailyRain, stationMap, stcdToAddvnm, max60ByDay));
        data.addPlaceholder("XQKB_MAXBYTITLE", year + "年梅雨期上海市局部暴雨情况统计表");

        // 7. 表3 主要水位代表站（地理区位 5 组）
        data.setTable3Data(buildTideTable(startDate, endDate));
        data.addPlaceholder("XQKB_SWTJTILE", year + "年梅雨期上海地区主要水位代表站统计表");

        // 8. 图表目录
        String chartSaveDir = templateFilePath + File.separator + getOutputDirName();

        // 图1 日平均雨量柱状图
        String dailyBarChartPath = SqkbChartUtils.generateDailyRainBarChart(dailyRain.dayAvgMap, chartSaveDir);
        if (dailyBarChartPath != null) {
            data.addImage("XQKB_YURIPIC", dailyBarChartPath, "");
            data.addPlaceholder("XQKB_YURITITLE", year + "年梅雨期上海地区日平均降水量柱状图");
        }

        // 图2 降水量分布图
        String dzmImage = fetchRainfallDistributionImage(stationSumMap, stationMap, chartSaveDir);
        if (dzmImage != null) {
            data.addImage("XQKB_DZMPIC", chartSaveDir + File.separator + dzmImage, "");
            data.addPlaceholder("XQKB_DZMTITLE", year + "年梅雨期降水量分布图");
        }

        // 图3 各日最大雨量柱状图
        String maxDayChartPath = SqkbChartUtils.generateDailyRainBarChart(dailyRain.dayMaxMap, chartSaveDir);
        if (maxDayChartPath != null) {
            data.addImage("XQKB_MAXDAYPIC", maxDayChartPath, "");
            data.addPlaceholder("XQKB_MAXDAYTITLE", year + "年梅雨期上海市日最大降水量柱状图");
        }

        // 9. 表1/表2 标题占位符
        data.addPlaceholder("XQKB_DYBTITLE", year + "年上海市各区降水量统计表");

        // 10. 文字段落
        data.addPlaceholder("XQYB_ZONGTI", buildZongtiText(year, startMonth, startDay, endMonth, endDay, meiyuDays,
                stationSumMap, dailyRain, startDate, endDate));
        data.addPlaceholder("XQKB_JSQK", buildJsqkText(startMonth, startDay, endMonth, endDay, meiyuDays, dailyRain));
        data.addPlaceholder("XQKB_JSQKKJ", buildJsqkkjText(areaRainTable));
        data.addPlaceholder("XQKB_BYNOTE", buildBynoteText(dailyRain, stationMap, stcdList, startDate, endDate));

        // 11. 潮位详述文字（比常年部分先留空）
        data.addPlaceholder("XQKB_SWQK", buildSwqkText(startDate, endDate));
        data.addPlaceholder("XQKB_SWQKGL", buildSwqkglText(startDate, endDate));
        data.addPlaceholder("XQKB_SWQKZLSZ", buildSwqkzlszText(startDate, endDate));
        data.addPlaceholder("XQKB_SWQSLP", buildSwqslpText(startDate, endDate));

        // 12. 流量
        data.addPlaceholder("XQKB_LL", buildLlText(startDate, endDate));

        // 13. 逐场暴雨（图4 起）：口径与月报一致，「日最大雨量 ≥50mm」挑场次；每场配一张当天等值面图。
        data.setRainBlocks(buildRainBlocks(dailyRain, stationMap, stcdToAddvnm, max60ByDay, chartSaveDir));

        return data;
    }

    @Override
    protected void fillTemplate(XWPFDocument doc, ReportData data) throws Exception {
        DocxReplaceUtil.replaceText(doc, data.getPlaceholders());

        // 逐场暴雨：说明文字 + 等值面图 + 图题（替换 $XQKB_BYNUMBER$ 段落）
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

        // 表1 各区降水量（第一个表格，模板只留表头行，数据行按表头行克隆）
        if (data.getTableData() != null && !data.getTableData().isEmpty()) {
            fillTable1(doc, 0, data.getTableData());
            centerTable(doc, 0);
        }

        // 表2 局部暴雨（第二个表格，横向：字段做行，场次做列）
        if (data.getTable2Data() != null && !data.getTable2Data().isEmpty()) {
            fillTable2(doc, 1, data.getTable2Data());
            centerTable(doc, 1);
        }

        // 表3 主要水位代表站（第三个表格，纵向：一行一站，地理区位列竖向合并）
        if (data.getTable3Data() != null && !data.getTable3Data().isEmpty()) {
            fillTable3(doc, 2, data.getTable3Data());
            centerTable(doc, 2);
            setTable3FixedWidth(doc.getTables().get(2));
        }

        // 等值面出图服务不可用时，图片/图题占位符替换不上，整段删掉，
        // 成品里不能留下「$XQKB_DZMPIC$」这种原始占位符
        removeUnresolvedPlaceholders(doc);

        DocxReplaceUtil.disableAsianAutoSpace(doc);
        DocxReplaceUtil.forceHeaderFooterFont(doc, "宋体");
    }

    /** 删除正文里仍残留 $XQKB_XXX$ 占位符的段落（目前只剩「图2 降水量分布图」这类出图占位符） */
    private void removeUnresolvedPlaceholders(XWPFDocument doc) {
        List<XWPFParagraph> paragraphs = new ArrayList<>(doc.getParagraphs());
        List<Integer> positions = new ArrayList<>();
        for (XWPFParagraph p : paragraphs) {
            String text = p.getText();
            if (text != null && text.contains("$XQKB_")) {
                int pos = doc.getPosOfParagraph(p);
                if (pos >= 0) {
                    positions.add(pos);
                }
            }
        }
        // 从后往前删，避免删掉前面的段落后下标错位
        Collections.sort(positions, Collections.reverseOrder());
        for (Integer pos : positions) {
            doc.removeBodyElement(pos);
        }
    }

    @Override
    public String buildFileName(ReportRequest params, int qihao, ReportData data) {
        String year = new SimpleDateFormat("yyyy").format(new Date());
        String timestamp = new SimpleDateFormat("yyyyMMddHHmmss").format(new Date());
        return year + "年上海地区梅雨期水雨情总结_" + timestamp + ".docx";
    }

    // ===================== 数据查询 =====================

    /** 解析日期，兼容 "yyyy-MM-dd" 与 "yyyy-MM-dd HH:mm:ss" */
    private LocalDate parseDate(String s) {
        if (s == null || s.trim().isEmpty()) {
            return null;
        }
        String t = s.trim();
        try {
            return LocalDate.parse(t.length() > 10 ? t.substring(0, 10) : t, DateTimeFormatter.ISO_LOCAL_DATE);
        } catch (Exception e) {
            return null;
        }
    }

    /** 查雨量站点列表 */
    private List<String> getRainStcdList() {
        List<String> pidList = Arrays.asList(RAIN_PID.split(","));
        List<ST_STBPRP_B_QUPojo> quList = quData.queryList(null, null, null, pidList);
        return quList.stream()
                .map(ST_STBPRP_B_QUPojo::getSTCD)
                .filter(s -> s != null && !s.isEmpty())
                .collect(Collectors.toList());
    }

    /** 构建 stcd -> 行政区 映射（中心城区合并），与月报一致 */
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

    /** 各站梅雨期累计雨量（STTDRCD='1' 日数据按区间累加） */
    private Map<String, Double> queryRainSumInRange(List<String> stcdList, LocalDate startDate, LocalDate endDate) {
        Map<String, Double> stationSumMap = new LinkedHashMap<>();
        try {
            List<String> sttdrcd = Arrays.asList("1");
            List<ST_PSTAT_RPojo> list = pstatData.selectListDay(stcdList,
                    startDate + " 00:00:00", endDate + " 23:59:59", sttdrcd);
            if (list != null) {
                for (ST_PSTAT_RPojo pojo : list) {
                    if (pojo.getSTCD() == null || pojo.getACCP() == null) {
                        continue;
                    }
                    stationSumMap.merge(pojo.getSTCD(), pojo.getACCP(), Double::sum);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return stationSumMap;
    }

    /** 逐日雨量统计（日最大站雨量 / 日面雨量 / 日最大站 / 逐站日雨量） */
    private DailyRainResult queryDailyRain(List<String> stcdList, LocalDate startDate, LocalDate endDate) {
        DailyRainResult result = new DailyRainResult();
        try {
            List<String> sttdrcd = Arrays.asList("1");
            String stimeStr = startDate + " 00:00:00";
            String etimeStr = endDate + " 23:59:59";
            List<ST_PSTAT_RPojo> list = pstatData.selectListDay(stcdList, stimeStr, etimeStr, sttdrcd);

            Map<String, List<Double>> dayRainMap = new LinkedHashMap<>();
            Map<String, Map<String, Double>> dayStationRainMap = new LinkedHashMap<>();
            if (list != null) {
                for (ST_PSTAT_RPojo pojo : list) {
                    if (pojo.getIDTM() == null || pojo.getACCP() == null) {
                        continue;
                    }
                    String day = pojo.getIDTM().length() >= 10 ? pojo.getIDTM().substring(0, 10) : pojo.getIDTM();
                    dayRainMap.computeIfAbsent(day, k -> new ArrayList<>()).add(pojo.getACCP());
                    dayStationRainMap.computeIfAbsent(day, k -> new HashMap<>()).put(pojo.getSTCD(), pojo.getACCP());
                }
            }

            result.dayMaxMap = new TreeMap<>();
            result.dayAvgMap = new TreeMap<>();
            result.dayMaxStationMap = new TreeMap<>();
            int totalStn = (stcdList != null) ? stcdList.size() : 0;
            for (Map.Entry<String, List<Double>> entry : dayRainMap.entrySet()) {
                double max = entry.getValue().stream().mapToDouble(Double::doubleValue).max().orElse(0.0);
                double sum = entry.getValue().stream().mapToDouble(Double::doubleValue).sum();
                double avg = totalStn > 0 ? sum / totalStn : 0.0;
                result.dayMaxMap.put(entry.getKey(), max);
                result.dayAvgMap.put(entry.getKey(), avg);
                Map<String, Double> stRain = dayStationRainMap.get(entry.getKey());
                if (stRain != null && !stRain.isEmpty()) {
                    String maxStcd = stRain.entrySet().stream().max(Map.Entry.comparingByValue()).get().getKey();
                    result.dayMaxStationMap.put(entry.getKey(), maxStcd);
                }
            }
            // 补全区间内缺失日期（值为 0），保证柱状图连续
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

    // ===================== 表1 各区降水量（6 列） =====================

    /** 表1：每行 [区域, 面雨量, 最大点雨量, 最大点雨量站, 最小点雨量, 最小点雨量站] */
    private List<String[]> buildAreaRainTable(Map<String, Double> stationSumMap,
            Map<String, ST_STBPRP_BPojo> stationMap, Map<String, String> stcdToAddvnm) {
        List<String[]> tableData = new ArrayList<>();
        tableData.add(buildCityRow(stationSumMap, stationMap));

        Map<String, List<String>> areaStcdMap = new LinkedHashMap<>();
        for (String stcd : stationSumMap.keySet()) {
            String area = stcdToAddvnm.getOrDefault(stcd, "未知");
            if ("未知".equals(area)) {
                continue;
            }
            areaStcdMap.computeIfAbsent(area, k -> new ArrayList<>()).add(stcd);
        }
        List<String[]> areaRows = new ArrayList<>();
        for (Map.Entry<String, List<String>> entry : areaStcdMap.entrySet()) {
            areaRows.add(buildAreaRow(entry.getKey(), entry.getValue(), stationSumMap, stationMap));
        }
        areaRows.sort((a, b) -> Double.compare(toDouble(b[1]), toDouble(a[1])));
        tableData.addAll(areaRows);
        return tableData;
    }

    private String[] buildCityRow(Map<String, Double> stationSumMap, Map<String, ST_STBPRP_BPojo> stationMap) {
        String[] row = new String[6];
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
        row[2] = maxDrp > 0 ? df.format(maxDrp) : "";
        row[3] = getStationName(maxStation, stationMap);
        row[4] = minDrp != Double.MAX_VALUE ? df.format(minDrp) : "";
        row[5] = getStationName(minStation, stationMap);
        return row;
    }

    private String[] buildAreaRow(String area, List<String> stcds, Map<String, Double> stationSumMap,
            Map<String, ST_STBPRP_BPojo> stationMap) {
        String[] row = new String[6];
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
        row[1] = stcds.isEmpty() ? "" : df.format(sum / stcds.size());
        row[2] = df.format(maxDrp);
        row[3] = getStationName(maxStation, stationMap);
        row[4] = df.format(minDrp);
        row[5] = getStationName(minStation, stationMap);
        return row;
    }

    // ===================== 表2 局部暴雨 =====================

    private List<String[]> buildTable2Data(DailyRainResult dailyRain, Map<String, ST_STBPRP_BPojo> stationMap,
            Map<String, String> stcdToAddvnm, Map<String, String[]> max60ByDay) {
        List<String> stormDays = new ArrayList<>();
        for (Map.Entry<String, Double> entry : dailyRain.dayMaxMap.entrySet()) {
            if (entry.getValue() >= 50) {
                stormDays.add(entry.getKey());
            }
        }
        int n = stormDays.size();
        int totalStations = stationMap.size();

        String[][] max60Arr = new String[n][2];
        for (int i = 0; i < n; i++) {
            String[] m60 = max60ByDay.get(stormDays.get(i));
            max60Arr[i] = m60 != null ? m60 : new String[] { "", "", "" };
        }

        String[] fieldNames = { "暴雨场次", "发生日期", "面降水", "最大日雨量", "最大日雨量站",
                "最大60min雨量", "最大60min雨量站", "暴雨级别", "达到级别站点数", "达到暴雨级别区", "暴雨覆盖面积百分比" };

        List<String[]> tableData = new ArrayList<>();
        for (int f = 0; f < 11; f++) {
            String[] row = new String[n + 1];
            row[0] = fieldNames[f];
            for (int i = 0; i < n; i++) {
                row[i + 1] = buildTable2Cell(f, i, stormDays.get(i), dailyRain, stationMap, stcdToAddvnm,
                        max60Arr[i], totalStations);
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
                if (maxDrp >= 200) {
                    return "特大暴雨";
                } else if (maxDrp >= 100) {
                    return "大暴雨";
                } else {
                    return "暴雨";
                }
            case 8:
                return String.valueOf(countReachStations(day, maxDrp, dailyRain));
            case 9:
                return getReachAreas(day, maxDrp, dailyRain, stcdToAddvnm);
            case 10: {
                int rain = countRainStations(day, dailyRain);
                double percent = totalStations > 0 ? rain * 100.0 / totalStations : 0;
                return String.format("%.1f", percent) + "%";
            }
            default:
                return "";
        }
    }

    private double[] getLevelRange(double maxDrp) {
        if (maxDrp >= 200) {
            return new double[] { 200, Double.MAX_VALUE };
        } else if (maxDrp >= 100) {
            return new double[] { 100, 200 };
        } else {
            return new double[] { 50, 100 };
        }
    }

    private int countReachStations(String day, double maxDrp, DailyRainResult dailyRain) {
        double[] range = getLevelRange(maxDrp);
        int count = 0;
        Map<String, Double> stRain = dailyRain.dayStationRainMap.get(day);
        if (stRain != null) {
            for (double v : stRain.values()) {
                if (v >= range[0] && v < range[1]) {
                    count++;
                }
            }
        }
        return count;
    }

    private int countRainStations(String day, DailyRainResult dailyRain) {
        int count = 0;
        Map<String, Double> stRain = dailyRain.dayStationRainMap.get(day);
        if (stRain != null) {
            for (double v : stRain.values()) {
                if (v > 0) {
                    count++;
                }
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
                    if (!area.isEmpty()) {
                        areas.add(area);
                    }
                }
            }
        }
        return String.join("、", areas);
    }

    // ===================== 表3 主要水位代表站 =====================

    /**
     * 表3：站 = 潮（水）位防汛代表站 PID {@link #PID_TIDE_REPRESENT}（44~45 站），
     * 分组/顺序见 {@link #TIDE_STATION_GROUPS}，数值走 TideTjServer.selectTideTj（与 queryTideTj 接口同源）。
     */
    private List<String[]> buildTideTable(LocalDate startDate, LocalDate endDate) {
        List<String[]> tableData = new ArrayList<>();
        try {
            String stime = startDate + " 00:00:00";
            String etime = endDate + " 23:59:59";

            // 代表站站码（ST_STBPRP_B_QU 已按 ORDERBYID 排序），站名优先用 QU 里的代表站名
            Set<String> pidStcds = new LinkedHashSet<>();
            Map<String, String> quNameMap = new HashMap<>();
            List<ST_STBPRP_B_QUPojo> quList = quData.selectList("", "", null, PID_TIDE_REPRESENT, null);
            if (quList != null) {
                for (ST_STBPRP_B_QUPojo q : quList) {
                    if (q.getSTCD() != null && !q.getSTCD().isEmpty() && !TIDE_EXCLUDED_STCDS.contains(q.getSTCD())) {
                        pidStcds.add(q.getSTCD());
                        if (q.getSTNM() != null && !q.getSTNM().isEmpty()) {
                            quNameMap.put(q.getSTCD(), q.getSTNM());
                        }
                    }
                }
            }
            tideStationTotal = pidStcds.size();
            if (pidStcds.isEmpty()) {
                return tableData;
            }

            List<TideTjPojo> tideList = tideTjServer.selectTideTj(PID_TIDE_REPRESENT, stime, etime);
            Map<String, TideTjPojo> tideMap = new HashMap<>();
            tideOverWarnTimes = 0;
            if (tideList != null) {
                for (TideTjPojo t : tideList) {
                    if (t.getSTCD() != null) {
                        tideMap.put(t.getSTCD(), t);
                        if (t.getWRZCS() != null) {
                            tideOverWarnTimes += t.getWRZCS();
                        }
                    }
                }
            }
            tideMapCache = tideMap;

            Map<String, ST_STBPRP_BPojo> stMap = new HashMap<>();
            List<ST_STBPRP_BPojo> stList = stationData.selectList(new ArrayList<>(pidStcds), null);
            if (stList != null) {
                for (ST_STBPRP_BPojo s : stList) {
                    if (s.getSTCD() != null) {
                        stMap.put(s.getSTCD(), s);
                    }
                }
            }

            Set<String> grouped = new LinkedHashSet<>();
            for (String[] g : TIDE_STATION_GROUPS) {
                if (!pidStcds.contains(g[0])) {
                    continue; // PID 里已经去掉的站不再出表
                }
                grouped.add(g[0]);
                // 长江口/杭州湾/黄浦江干流段/黄浦江上游支流 子区位为空 → 表里首格跨两格
                addTideRow(tableData, g[1], g[2], g[0], tideMap, stMap, quNameMap);
            }

            // PID 新增、分组表还没收录的站：按 PID 顺序补到表尾，地理区位留空 + 打日志，别静默丢站
            for (String stcd : pidStcds) {
                if (grouped.contains(stcd)) {
                    continue;
                }
                System.out.println("[梅雨期报] 代表站 " + stcd + " 不在 TIDE_STATION_GROUPS 里，地理区位留空，请补分组");
                addTideRow(tableData, "", "", stcd, tideMap, stMap, quNameMap);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return tableData;
    }

    /** 表3 一行：[地理区位, 子区位, 测站名称, 区, 最高, 最高日期, 平均, 警戒, 平超次数] */
    private void addTideRow(List<String[]> tableData, String region, String subRegion, String stcd,
            Map<String, TideTjPojo> tideMap, Map<String, ST_STBPRP_BPojo> stMap,
            Map<String, String> quNameMap) {
        TideTjPojo t = tideMap.get(stcd);
        if (t == null) {
            return;
        }
        ST_STBPRP_BPojo st = stMap.get(stcd);
        String[] row = new String[9];
        row[0] = region;
        row[1] = subRegion;
        // 站名用代表站清单（ST_STBPRP_B_QU）里的名字，ST_STBPRP_B 里常是「高桥（二）」这种
        String quName = quNameMap.get(stcd);
        row[2] = quName != null && !quName.isEmpty() ? quName : (t.getSTNM() != null ? t.getSTNM() : "");
        row[3] = shortDistrict(stcd, st != null ? st.getADDVNM() : null);
        row[4] = t.getMAXZ() != null ? df2.format(t.getMAXZ()) : "";
        row[5] = formatMDash(t.getMAXZTM());
        if (t.getAVGHZ() != null) {
            row[6] = df2.format(t.getAVGHZ());
        } else if (t.getAVGZ() != null) {
            row[6] = df2.format(t.getAVGZ());
        } else {
            row[6] = "";
        }
        row[7] = t.getWRZ() != null ? df2.format(t.getWRZ()) : "";
        row[8] = t.getWRZCS() != null ? String.valueOf(t.getWRZCS()) : "";
        tableData.add(row);
    }

    // ===================== 逐场暴雨（说明 + 等值面图） =====================

    private static final int RAIN_PIC_W_EMU = 2426400;
    private static final int RAIN_PIC_H_EMU = 2242800;

    private List<ReportData.RainBlock> buildRainBlocks(DailyRainResult dailyRain,
            Map<String, ST_STBPRP_BPojo> stationMap, Map<String, String> stcdToAddvnm,
            Map<String, String[]> max60ByDay, String saveDir) {
        List<ReportData.RainBlock> blocks = new ArrayList<>();
        // 只描述最高等级场次（有特大暴雨只写特大，否则有大暴雨只写大暴雨，否则写全部暴雨）
        double maxOfAll = 0;
        for (double v : dailyRain.dayMaxMap.values()) {
            if (v >= 50 && v > maxOfAll) {
                maxOfAll = v;
            }
        }
        double[] range = getLevelRange(maxOfAll);
        int figNum = 4; // 图1/图2/图3 已用，逐场暴雨等值面图从图4 起
        for (Map.Entry<String, Double> e : dailyRain.dayMaxMap.entrySet()) {
            if (e.getValue() < range[0] || e.getValue() >= range[1]) {
                continue;
            }
            String day = e.getKey();
            double maxDrp = e.getValue();
            String[] m60 = max60ByDay.get(day);
            String text = buildRainstormText(day, maxDrp, dailyRain, stationMap, stcdToAddvnm, m60, range);
            // 等值面图：当天各站累计雨量（出图接口不通时返回 null，只出文字，不阻断）
            String imagePath = null;
            String caption = null;
            Map<String, Double> dayRain = dailyRain.dayStationRainMap.get(day);
            if (dayRain != null && !dayRain.isEmpty()) {
                String img = fetchRainfallDistributionImage(dayRain, stationMap, saveDir,
                        Arrays.asList(0.01, 25.0, 50.0, 100.0),
                        Arrays.asList("#62FF62", "#00A600", "#00F7F7", "#0080FF"));
                if (img != null) {
                    imagePath = saveDir + File.separator + img;
                    caption = "图" + figNum + "  " + formatMonthDay(day) + "雨量图";
                    figNum++;
                }
            }
            blocks.add(new ReportData.RainBlock(text, imagePath, caption));
        }
        return blocks;
    }

    private String buildRainstormText(String day, double maxDrp, DailyRainResult dailyRain,
            Map<String, ST_STBPRP_BPojo> stationMap, Map<String, String> stcdToAddvnm,
            String[] m60, double[] range) {
        String level = range[0] >= 200 ? "特大暴雨" : (range[0] >= 100 ? "大暴雨" : "暴雨");
        StringBuilder sb = new StringBuilder();
        sb.append(formatMonthDay(day)).append("局部").append(level).append("：受梅雨带影响，")
                .append(formatMonthDay(day)).append("全市");
        double avg = dailyRain.dayAvgMap.getOrDefault(day, 0.0);
        sb.append("平均降水量").append(df.format(avg)).append("mm");
        String maxStcd = dailyRain.dayMaxStationMap.get(day);
        sb.append("，单站最大降水量为").append(getStationName(maxStcd, stationMap)).append("站")
                .append(df.format(maxDrp)).append("mm");
        if (m60 != null && m60[1] != null && !m60[1].isEmpty()) {
            sb.append("，最大60min降水量也为该站").append(m60[1]).append("mm");
        }
        sb.append("。");
        return sb.toString();
    }

    // ===================== 潮位详述文字 =====================

    /** 基准月：入梅~出梅里 6 月/7 月谁天数多就用谁的常年（天数相等取 6 月） */
    private int dominantMonth(LocalDate startDate, LocalDate endDate) {
        int june = 0, july = 0;
        LocalDate d = startDate;
        while (!d.isAfter(endDate)) {
            if (d.getMonthValue() == 6) {
                june++;
            } else if (d.getMonthValue() == 7) {
                july++;
            }
            d = d.plusDays(1);
        }
        return june >= july ? 6 : 7;
    }

    /** 读 ST_MONTHAVG_R 指定月份的常年值：多年平均月最高潮位 / 多年月平均高潮位 / 多年平均月均值流量 */
    private void loadChangNianMaps(int baseMonth, Map<String, Double> maxAvg, Map<String, Double> highAvg,
            Map<String, Double> flowAvg) {
        try {
            List<ST_MONTHAVG_RPojo> list = monthavgRData.selectList(null, null, null);
            if (list == null) {
                return;
            }
            for (ST_MONTHAVG_RPojo p : list) {
                if (p.getMONTH() == null || p.getMONTH() != baseMonth || p.getAVGZ() == null || p.getSTCD() == null) {
                    continue;
                }
                if ("多年平均月最高潮位".equals(p.getTYPE())) {
                    maxAvg.put(p.getSTCD(), p.getAVGZ());
                } else if ("多年月平均高潮位".equals(p.getTYPE())) {
                    highAvg.put(p.getSTCD(), p.getAVGZ());
                } else if ("多年平均月均值流量".equals(p.getTYPE())) {
                    flowAvg.put(p.getSTCD(), p.getAVGZ());
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /** 从 TIDE_STATION_GROUPS 里取指定地理区位的站码（长江口/黄浦江干流段 会合并） */
    private List<String> regionStcds(String... regions) {
        Set<String> wanted = new HashSet<>(Arrays.asList(regions));
        List<String> stcds = new ArrayList<>();
        for (String[] g : TIDE_STATION_GROUPS) {
            if (wanted.contains(g[1])) {
                stcds.add(g[0]);
            }
        }
        return stcds;
    }

    /** 各站「平均高潮位 - 多年月平均高潮位」差值，升序 */
    private List<Double> highCha(List<String> stcds, Map<String, Double> highAvg) {
        List<Double> chas = new ArrayList<>();
        for (String stcd : stcds) {
            TideTjPojo t = tideMapCache.get(stcd);
            Double avg = highAvg.get(stcd);
            if (t != null && t.getAVGHZ() != null && avg != null) {
                chas.add(t.getAVGHZ() - avg);
            }
        }
        Collections.sort(chas);
        return chas;
    }

    /** 各站「最高潮位 - 多年平均月最高潮位」差值，升序 */
    private List<Double> maxCha(List<String> stcds, Map<String, Double> maxAvg) {
        List<Double> chas = new ArrayList<>();
        for (String stcd : stcds) {
            TideTjPojo t = tideMapCache.get(stcd);
            Double avg = maxAvg.get(stcd);
            if (t != null && t.getMAXZ() != null && avg != null) {
                chas.add(t.getMAXZ() - avg);
            }
        }
        Collections.sort(chas);
        return chas;
    }

    /** 区间描述：高X.XXm~Y.YYm / 低X.XXm~Y.YYm（不写「持平」，直接给范围，初稿让客户自己改） */
    private String rangeDesc(List<Double> chas) {
        if (chas.isEmpty()) {
            return "";
        }
        double min = chas.get(0);
        double max = chas.get(chas.size() - 1);
        if (min > 0) {
            return "高" + df2.format(min) + "m~" + df2.format(max) + "m";
        }
        if (max < 0) {
            return "低" + df2.format(Math.abs(max)) + "m~" + df2.format(Math.abs(min)) + "m";
        }
        // 跨 0（少见的混合情况）：按净方向，范围从 0 起
        if (max >= -min) {
            return "高0m~" + df2.format(max) + "m";
        }
        return "低0m~" + df2.format(Math.abs(min)) + "m";
    }

    /** 「比常年高X~Xm / 比常年低X~Xm」；无常年数据时留空（不写「持平」） */
    private String biChangNian(List<Double> chas) {
        String r = rangeDesc(chas);
        return r.isEmpty() ? "" : "比常年" + r;
    }

    /** 单值比较：高X.XXm / 低X.XXm / 基本持平 */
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

    /** 潮位站一句：{站名}梅雨期最高潮位X.XXm，比常年同期{高/低Xm/持平}[，超警N次]梅雨期平均高潮位X.XXm，比常年同期{...}。 */
    private String stationTideText(String stnm, String stcd, Map<String, Double> maxAvg, Map<String, Double> highAvg) {
        TideTjPojo t = tideMapCache.get(stcd);
        if (t == null || t.getMAXZ() == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        sb.append(stnm).append("梅雨期最高潮位").append(df2.format(t.getMAXZ())).append("m，比常年同期")
                .append(chaDesc(t.getMAXZ(), maxAvg.get(stcd))).append("，");
        if (t.getWRZCS() != null && t.getWRZCS() > 0) {
            sb.append("超警").append(t.getWRZCS()).append("次，");
        }
        if (t.getAVGHZ() != null) {
            sb.append("梅雨期平均高潮位").append(df2.format(t.getAVGHZ())).append("m，比常年同期")
                    .append(chaDesc(t.getAVGHZ(), highAvg.get(stcd)));
        }
        sb.append("。");
        return sb.toString();
    }

    /** 水位站一句：{站名}梅雨期最高水位X.XXm，比常年同期{...}[，超警N次]梅雨期平均水位X.00m，比常年同期{...}。 */
    private String stationWaterText(String stnm, String stcd, Map<String, Double> maxAvg, Map<String, Double> highAvg) {
        TideTjPojo t = tideMapCache.get(stcd);
        if (t == null || t.getMAXZ() == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        sb.append(stnm).append("梅雨期最高水位").append(df2.format(t.getMAXZ())).append("m，比常年同期")
                .append(chaDesc(t.getMAXZ(), maxAvg.get(stcd))).append("，");
        if (t.getWRZCS() != null && t.getWRZCS() > 0) {
            sb.append("超警").append(t.getWRZCS()).append("次，");
        }
        if (t.getAVGZ() != null) {
            sb.append("梅雨期平均水位").append(df2.format(t.getAVGZ())).append("m，比常年同期")
                    .append(chaDesc(t.getAVGZ(), highAvg.get(stcd)));
        }
        sb.append("。");
        return sb.toString();
    }

    /** 取「平均水位」：潮位站用平均高潮位(AVGHZ)、水位站用平均水位(AVGZ)，与表3「平均」列一致 */
    private Double avgLevel(TideTjPojo t) {
        if (t == null) {
            return null;
        }
        return t.getAVGHZ() != null ? t.getAVGHZ() : t.getAVGZ();
    }

    /** 「水利控制片内，商榻片平均水位比常年同期高Xm，横沙岛片比常年低Xm，其余水利片平均水位与常年相当」 */
    private String slpWaterSummary(Map<String, Double> highAvg) {
        StringBuilder sb = new StringBuilder("水利控制片内，");
        List<String> parts = new ArrayList<>();
        for (String[] s : SLP_WATER_LEVEL_STATIONS) {
            String curStcd = s[0];
            String cnStcd = s[1];
            String name = s[2];
            TideTjPojo t = tideMapCache.get(curStcd);
            Double avg = highAvg.get(cnStcd);
            if (t == null || avg == null) {
                continue; // 无常年数据就跳过，不说它
            }
            Double lv = avgLevel(t);
            if (lv == null) {
                continue;
            }
            parts.add(name + "平均水位比常年同期" + chaDesc(lv, avg));
        }
        if (parts.isEmpty()) {
            return sb.append("平均水位与常年相当").toString();
        }
        return sb.append(String.join("，", parts)).append("，其余水利片平均水位与常年相当").toString();
    }

    /** 「商榻片水位偏高，梅雨期平均水位比常年高Xm，崇明岛片最高水位较高。」 */
    private String slpHighlight(Map<String, Double> maxAvg, Map<String, Double> highAvg) {
        StringBuilder sb = new StringBuilder();
        TideTjPojo shangta = tideMapCache.get("63403800");
        Double stAvg = highAvg.get("63403800");
        if (shangta != null && stAvg != null) {
            Double lv = avgLevel(shangta);
            if (lv != null) {
                sb.append("商榻片水位").append(lv >= stAvg ? "偏高" : "偏低")
                        .append("，梅雨期平均水位比常年").append(chaDesc(lv, stAvg));
            }
        }
        TideTjPojo chongming = tideMapCache.get("62724645");
        Double cmAvg = maxAvg.get("62724645");
        if (chongming != null && chongming.getMAXZ() != null && cmAvg != null && chongming.getMAXZ() > cmAvg) {
            if (sb.length() > 0) {
                sb.append("，");
            }
            sb.append("崇明岛片最高水位较高");
        }
        if (sb.length() > 0) {
            sb.append("。");
        }
        return sb.toString();
    }

    private String buildSwqkText(LocalDate startDate, LocalDate endDate) {
        // tideStationTotal / tideOverWarnTimes 由 buildTideTable（extractData 第 7 步）算好
        Map<String, Double> maxAvg = new HashMap<>();
        Map<String, Double> highAvg = new HashMap<>();
        Map<String, Double> flowAvg = new HashMap<>();
        loadChangNianMaps(dominantMonth(startDate, endDate), maxAvg, highAvg, flowAvg);

        StringBuilder sb = new StringBuilder();
        sb.append("梅雨期，黄浦江上游平均高潮位")
                .append(biChangNian(highCha(regionStcds("黄浦江上游支流"), highAvg)))
                .append("；杭州湾平均高潮位").append(biChangNian(highCha(regionStcds("杭州湾"), highAvg)))
                .append("；长江口、黄浦江中下游干流平均高潮位")
                .append(biChangNian(highCha(regionStcds("长江口", "黄浦江干流段"), highAvg)))
                .append("；").append(slpWaterSummary(highAvg))
                .append("。");
        sb.append("全市").append(tideStationTotal).append("个潮（水）位防汛代表站中超警共")
                .append(tideOverWarnTimes).append("站次。");
        return sb.toString();
    }

    private String buildSwqkglText(LocalDate startDate, LocalDate endDate) {
        Map<String, Double> maxAvg = new HashMap<>();
        Map<String, Double> highAvg = new HashMap<>();
        Map<String, Double> flowAvg = new HashMap<>();
        loadChangNianMaps(dominantMonth(startDate, endDate), maxAvg, highAvg, flowAvg);

        List<String> hz = regionStcds("杭州湾");
        List<String> cjkHpj = regionStcds("长江口", "黄浦江干流段");

        StringBuilder sb = new StringBuilder();
        sb.append("沿江沿海及黄浦江干流：沿江沿海及黄浦江干流最高潮位均出现在天文大潮期间，")
                .append("其中杭州湾梅雨期平均高潮位").append(biChangNian(highCha(hz, highAvg))).append("，")
                .append("最高潮位").append(biChangNian(maxCha(hz, maxAvg))).append("；")
                .append("长江口、黄浦江中下游干流梅雨期平均高潮位").append(biChangNian(highCha(cjkHpj, highAvg))).append("，")
                .append("最高潮位").append(biChangNian(maxCha(cjkHpj, maxAvg))).append("；");
        for (String[] s : SWQK_GL_STATIONS) {
            sb.append(stationTideText(s[0], s[1], maxAvg, highAvg));
        }
        return sb.toString();
    }

    private String buildSwqkzlszText(LocalDate startDate, LocalDate endDate) {
        Map<String, Double> maxAvg = new HashMap<>();
        Map<String, Double> highAvg = new HashMap<>();
        Map<String, Double> flowAvg = new HashMap<>();
        loadChangNianMaps(dominantMonth(startDate, endDate), maxAvg, highAvg, flowAvg);

        StringBuilder sb = new StringBuilder();
        sb.append("黄浦江上游支流及苏州河：黄浦江上游梅雨期最高潮位和平均高潮位")
                .append(biChangNian(highCha(regionStcds("黄浦江上游支流"), highAvg))).append("。");
        for (String[] s : SWQK_ZLSZ_STATIONS) {
            sb.append(stationTideText(s[0], s[1], maxAvg, highAvg));
        }
        return sb.toString();
    }

    private String buildSwqslpText(LocalDate startDate, LocalDate endDate) {
        Map<String, Double> maxAvg = new HashMap<>();
        Map<String, Double> highAvg = new HashMap<>();
        Map<String, Double> flowAvg = new HashMap<>();
        loadChangNianMaps(dominantMonth(startDate, endDate), maxAvg, highAvg, flowAvg);

        StringBuilder sb = new StringBuilder();
        sb.append("水利控制片：水利控制片内水位总体平稳。").append(slpHighlight(maxAvg, highAvg));
        for (String[] s : SWQK_SLP_STATIONS) {
            sb.append(stationWaterText(s[0], s[1], maxAvg, highAvg));
        }
        return sb.toString();
    }

    // ===================== 流量 =====================

    private String buildLlText(LocalDate startDate, LocalDate endDate) {
        StringBuilder sb = new StringBuilder();
        try {
            int days = (int) java.time.temporal.ChronoUnit.DAYS.between(startDate, endDate) + 1;
            List<String> stcds = Arrays.asList("63401120", "63405100"); // 松浦大桥 / 黄渡
            Map<String, Double> curAvg = avgAvq(stcds, startDate, endDate);
            Map<String, Double> lastAvg = avgAvq(stcds, startDate.minusYears(1), endDate.minusYears(1));
            int lastYear = startDate.getYear() - 1;

            Double songpu = curAvg.get("63401120");
            if (songpu != null) {
                double netDischarge = songpu * days * 86400.0 / 1e8;
                sb.append("黄浦江干流松浦大桥站梅雨期净泄水量").append(df2.format(netDischarge)).append("亿m3，平均流量")
                        .append(fmtFlow(songpu)).append("m3/s，比常年同期")
                        .append(pctDescBian(songpu, changNianFlow("63401120", startDate.getYear()))).append("，")
                        .append("比").append(lastYear).append("年梅雨期")
                        .append(pctDescShort(songpu, lastAvg.get("63401120"))).append("。");
            }
            Double huangdu = curAvg.get("63405100");
            if (huangdu != null) {
                double netDischarge = huangdu * days * 86400.0 / 1e8;
                sb.append("苏州河上游黄渡站，净泄水量").append(df2.format(netDischarge)).append("亿m3，平均流量")
                        .append(fmtFlow(huangdu)).append("m3/s，比").append(lastYear).append("年梅雨期")
                        .append(pctDescShort(huangdu, lastAvg.get("63405100"))).append("。");
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return sb.toString();
    }

    /** 百分比比较（比去年/往年）：多X.X% / 少X.X%（基准 null/0 返回空串） */
    private String pctDescShort(double cur, Double avg) {
        if (avg == null || avg == 0) {
            return "";
        }
        double pct = (cur - avg) / avg * 100;
        return (pct > 0 ? "多" : "少") + df.format(Math.abs(pct)) + "%";
    }

    /** 百分比比较（比常年）：偏多X.X% / 偏少X.X%（基准 null/0 返回空串） */
    private String pctDescBian(double cur, Double avg) {
        if (avg == null || avg == 0) {
            return "";
        }
        double pct = (cur - avg) / avg * 100;
        return (pct > 0 ? "偏多" : "偏少") + df.format(Math.abs(pct)) + "%";
    }

    /** 松浦大桥梅雨期常年流量 = ST_YEARAVG_R 里该站 TYPE=「梅雨期平均流量」、年份早于报表年的 AVG 平均值 */
    private Double changNianFlow(String stcd, int reportYear) {
        try {
            List<ST_YEARAVG_RPojo> list = yearavgRData.selectList(stcd, "梅雨期平均流量", null);
            double sum = 0;
            int cnt = 0;
            if (list != null) {
                for (ST_YEARAVG_RPojo p : list) {
                    if (p.getAVG() == null) {
                        continue;
                    }
                    if (p.getYEAR() != null && p.getYEAR() >= reportYear) {
                        continue;
                    }
                    sum += p.getAVG();
                    cnt++;
                }
            }
            return cnt == 0 ? null : sum / cnt;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    private Map<String, Double> avgAvq(List<String> stcds, LocalDate startDate, LocalDate endDate) {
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

    // ===================== 文字构建 =====================

    private String buildZongtiText(String year, int sm, int sd, int em, int ed, int meiyuDays,
            Map<String, Double> stationSumMap, DailyRainResult dailyRain, LocalDate startDate, LocalDate endDate) {
        double cityAvg = 0;
        int cnt = 0;
        for (double v : stationSumMap.values()) {
            cityAvg += v;
            cnt++;
        }
        if (cnt > 0) {
            cityAvg /= cnt;
        }
        int rainyDays = 0;
        for (double v : dailyRain.dayAvgMap.values()) {
            if (v >= 0.1) {
                rainyDays++;
            }
        }
        int bao = 0, da = 0;
        String daDays = "";
        for (Map.Entry<String, Double> e : dailyRain.dayMaxMap.entrySet()) {
            if (e.getValue() >= 100) {
                da++;
                daDays += (daDays.isEmpty() ? "" : "、") + formatMonthDay(e.getKey());
            } else if (e.getValue() >= 50) {
                bao++;
            }
        }

        StringBuilder sb = new StringBuilder();
        sb.append(year).append("年梅雨期雨水情的显著特征为：").append(buildTeyuSummary(startDate, endDate, cityAvg)).append("。")
                .append("全市平均降水量").append(df.format(cityAvg)).append("mm")
                .append(changNianCompare(cityAvg, changNianMeiyuAmount(startDate.getYear()))).append("；")
                .append(ruichuMeiCompare(startDate, endDate)).append("，梅雨期").append(meiyuDays).append("天；")
                .append("全市雨日").append(rainyDays).append("天");
        // 暴雨/大暴雨天数为 0 的等级不写（客户 2026-11-19 要求）
        List<String> baoSegs = new ArrayList<>();
        if (bao > 0) {
            baoSegs.add("暴雨" + bao + "天");
        }
        if (da > 0) {
            baoSegs.add("大暴雨" + da + "天");
        }
        sb.append(baoSegs.isEmpty() ? "，未出现暴雨" : "，其中" + String.join("、", baoSegs));
        if (!daDays.isEmpty()) {
            sb.append("（").append(daDays).append("）");
        }
        sb.append("；").append("黄浦江干流平均流量比常年").append(songpuFlowCompare(startDate, endDate)).append("。");
        return sb.toString();
    }

    /** 「显著特征」摘要：入梅出梅时间 / 梅雨总量 / 空间分布 / 上游来水 / 潮位（照客户样例那 5 句拼） */
    private String buildTeyuSummary(LocalDate startDate, LocalDate endDate, double cityAvg) {
        List<String> feats = new ArrayList<>();

        // 入梅、出梅时间
        LocalDate cnRu = LocalDate.of(startDate.getYear(), CN_RUMEI_MONTH, CN_RUMEI_DAY);
        LocalDate cnChu = LocalDate.of(endDate.getYear(), CN_CHUMEI_MONTH, CN_CHUMEI_DAY);
        long r = java.time.temporal.ChronoUnit.DAYS.between(cnRu, startDate);
        long c = java.time.temporal.ChronoUnit.DAYS.between(cnChu, endDate);
        if (r == 0 && c == 0) {
            feats.add("入梅、出梅时间与常年一致");
        } else if (Math.abs(r) <= 3 && Math.abs(c) <= 3) {
            feats.add("入梅、出梅时间与常年相近");
        } else if (r < 0 && c < 0) {
            feats.add("入梅、出梅时间较常年偏早");
        } else if (r > 0 && c > 0) {
            feats.add("入梅、出梅时间较常年偏晚");
        } else {
            feats.add("入梅、出梅时间与常年相近");
        }

        // 梅雨总量
        Double cnAmount = changNianMeiyuAmount(startDate.getYear());
        if (cnAmount != null && cnAmount > 0) {
            double pct = (cityAvg - cnAmount) / cnAmount * 100.0;
            feats.add(Math.abs(pct) < 10 ? "梅雨总量与常年基本持平" : "梅雨总量较常年" + (pct > 0 ? "偏多" : "偏少"));
        }

        // 空间分布（各区降水有差异，固定说「不均」）
        feats.add("空间分布不均");

        // 上游来水（松浦大桥流量比常年）
        Map<String, Double> flowMap = avgAvq(Arrays.asList("63401120"), startDate, endDate);
        Double flow = flowMap.get("63401120");
        Double flowCn = changNianFlow("63401120", startDate.getYear());
        if (flow != null && flowCn != null && flowCn > 0) {
            feats.add(flow >= flowCn ? "上游来水偏多" : "上游来水偏少");
        }

        // 潮位（各潮位站平均高潮位与常年）
        Map<String, Double> maxAvg = new HashMap<>();
        Map<String, Double> highAvg = new HashMap<>();
        Map<String, Double> flowAvg = new HashMap<>();
        loadChangNianMaps(dominantMonth(startDate, endDate), maxAvg, highAvg, flowAvg);
        List<Double> tideDiffs = highCha(regionStcds("长江口", "杭州湾", "黄浦江干流段", "黄浦江上游支流"), highAvg);
        if (!tideDiffs.isEmpty()) {
            double sum = 0;
            for (double d : tideDiffs) {
                sum += d;
            }
            double avgDiff = sum / tideDiffs.size();
            feats.add(avgDiff > 0.1 ? "潮位偏高" : (avgDiff < -0.1 ? "潮位偏低" : "潮位与常年基本持平"));
        }

        return String.join("、", feats);
    }

    /** 松浦大桥平均流量比常年：偏多/偏少 X%（常年取 ST_YEARAVG_R 梅雨期平均流量） */
    private String songpuFlowCompare(LocalDate startDate, LocalDate endDate) {
        Map<String, Double> flowMap = avgAvq(Arrays.asList("63401120"), startDate, endDate);
        Double flow = flowMap.get("63401120");
        if (flow == null) {
            return "";
        }
        return pctDescBian(flow, changNianFlow("63401120", startDate.getYear()));
    }

    /** 常年入梅/出梅（客户提供：入梅常年6月19日、出梅常年7月10日） */
    private static final int CN_RUMEI_MONTH = 6;
    private static final int CN_RUMEI_DAY = 19;
    private static final int CN_CHUMEI_MONTH = 7;
    private static final int CN_CHUMEI_DAY = 10;

    /** 「入梅、出梅日分别较常年偏早/晚 X 天和 Y 天」；实际=常年则说「与常年一致」 */
    private String ruichuMeiCompare(LocalDate startDate, LocalDate endDate) {
        LocalDate cnRu = LocalDate.of(startDate.getYear(), CN_RUMEI_MONTH, CN_RUMEI_DAY);
        LocalDate cnChu = LocalDate.of(endDate.getYear(), CN_CHUMEI_MONTH, CN_CHUMEI_DAY);
        long r = java.time.temporal.ChronoUnit.DAYS.between(cnRu, startDate);
        long c = java.time.temporal.ChronoUnit.DAYS.between(cnChu, endDate);
        if (r == 0 && c == 0) {
            return "入梅、出梅日与常年一致";
        }
        if (r < 0 && c < 0) {
            return "入梅、出梅日分别较常年偏早" + (-r) + "天和" + (-c) + "天";
        }
        if (r > 0 && c > 0) {
            return "入梅、出梅日分别较常年偏晚" + r + "天和" + c + "天";
        }
        return oneDayCompare("入梅", r) + "，" + oneDayCompare("出梅", c);
    }

    private String oneDayCompare(String label, long diff) {
        if (diff < 0) {
            return label + "较常年偏早" + (-diff) + "天";
        }
        if (diff > 0) {
            return label + "较常年偏晚" + diff + "天";
        }
        return label + "与常年一致";
    }

    /**
     * 常年梅雨量 = MY_FLOOD 里 TYPEID='MY'、年份早于报表年的 DRP 平均值。
     * 表里一行一年的梅雨量；空梅年份也参与平均（用户 2026-11-04 确认）。
     */
    private Double changNianMeiyuAmount(int reportYear) {
        try {
            List<MY_FLOODPojo> list = myFloodData.selectList(null);
            double sum = 0;
            int cnt = 0;
            if (list != null) {
                for (MY_FLOODPojo m : list) {
                    if (!"MY".equals(m.getTYPEID()) || m.getDRP() == null) {
                        continue;
                    }
                    if (m.getYEAR() != null && !m.getYEAR().trim().isEmpty()) {
                        try {
                            if (Integer.parseInt(m.getYEAR().trim()) >= reportYear) {
                                continue; // 只取报表年之前的年份
                            }
                        } catch (NumberFormatException ignore) {
                        }
                    }
                    sum += m.getDRP();
                    cnt++;
                }
            }
            return cnt == 0 ? null : sum / cnt;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /** 「与常年基本持平 / 比常年偏多 X% / 比常年偏少 X%」，偏差在 ±10% 以内算基本持平 */
    private String changNianCompare(double actual, Double changNian) {
        if (changNian == null || changNian <= 0) {
            return "";
        }
        double pct = (actual - changNian) / changNian * 100.0;
        if (Math.abs(pct) < 10.0) {
            return "，与常年基本持平";
        }
        return pct > 0 ? "，比常年偏多" + Math.round(Math.abs(pct)) + "%"
                : "，比常年偏少" + Math.round(Math.abs(pct)) + "%";
    }

    private String buildJsqkText(int sm, int sd, int em, int ed, int meiyuDays, DailyRainResult dailyRain) {
        int rainyDays = 0;
        for (double v : dailyRain.dayAvgMap.values()) {
            if (v >= 0.1) {
                rainyDays++;
            }
        }
        // 各等级天数（按每日面雨量）
        int cnt50_100 = 0, cnt25_50 = 0, cnt10_25 = 0, cnt1_10 = 0;
        for (double v : dailyRain.dayAvgMap.values()) {
            if (v >= 50) {
                cnt50_100++;
            } else if (v >= 25) {
                cnt25_50++;
            } else if (v >= 10) {
                cnt10_25++;
            } else if (v >= 1) {
                cnt1_10++;
            }
        }
        StringBuilder sb = new StringBuilder();
        sb.append(sm).append("月").append(sd).append("日入梅，").append(em).append("月").append(ed).append("日出梅；")
                .append("梅雨期").append(meiyuDays).append("天，全市雨日共").append(rainyDays).append("天。其中，日平均降水量")
                .append("50mm~100mm之间的有").append(cnt50_100).append("天，达25mm~50mm之间的有").append(cnt25_50)
                .append("天，10mm~25mm之间的有").append(cnt10_25).append("天，1mm~10mm之间的有").append(cnt1_10)
                .append("天（见图1）。");
        return sb.toString();
    }

    private String buildJsqkkjText(List<String[]> areaRainTable) {
        StringBuilder sb = new StringBuilder();
        sb.append("降水空间分布不均，               偏多。");
        if (areaRainTable == null || areaRainTable.size() < 2) {
            return sb.toString();
        }
        List<String[]> areaRows = new ArrayList<>();
        for (String[] row : areaRainTable) {
            if (row != null && row.length >= 6 && !"全市".equals(row[0])) {
                areaRows.add(row);
            }
        }
        if (areaRows.isEmpty()) {
            return sb.toString();
        }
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

        String maxDrpArea = "", maxDrpStation = "", maxDrpVal = "";
        String minDrpArea = "", minDrpStation = "", minDrpVal = "";
        double maxDrp = -1, minDrp = Double.MAX_VALUE;
        for (String[] row : areaRows) {
            double drp = toDouble(row[2]);
            if (drp > maxDrp) {
                maxDrp = drp;
                maxDrpArea = row[0];
                maxDrpStation = row[3];
                maxDrpVal = row[2];
            }
            double mdrp = toDouble(row[4]);
            if (mdrp < minDrp) {
                minDrp = mdrp;
                minDrpArea = row[0];
                minDrpStation = row[5];
                minDrpVal = row[4];
            }
        }
        sb.append("最大点雨量为").append(maxDrpArea).append(maxDrpStation).append("站").append(maxDrpVal).append("mm，");
        sb.append("最小点雨量为").append(minDrpArea).append(minDrpStation).append("站").append(minDrpVal)
                .append("mm（见图2、表1）。");
        return sb.toString();
    }

    private String buildBynoteText(DailyRainResult dailyRain, Map<String, ST_STBPRP_BPojo> stationMap,
            List<String> stcdList, LocalDate startDate, LocalDate endDate) {
        int tcntDaBaoyu = 0, cntDaBaoyu = 0, cntBaoyu = 0, cntDayu = 0, cntZhongyu = 0, cntXiaoyu = 0;
        for (double v : dailyRain.dayMaxMap.values()) {
            if (v >= 200) {
                tcntDaBaoyu++;
            } else if (v >= 100) {
                cntDaBaoyu++;
            } else if (v >= 50) {
                cntBaoyu++;
            } else if (v >= 25) {
                cntDayu++;
            } else if (v >= 10) {
                cntZhongyu++;
            } else if (v >= 0.1) {
                cntXiaoyu++;
            }
        }
        StringBuilder sb = new StringBuilder();
        // 0 天的等级不写（客户 2026-11-19 要求），全 0 时给一句「未出现降雨」
        sb.append(joinRainLevels("全市发生", "，", "梅雨期全市未出现降雨。",
                "大暴雨", cntDaBaoyu, "暴雨", cntBaoyu, "大雨", cntDayu,
                "中雨", cntZhongyu, "小雨", cntXiaoyu));

        Map.Entry<String, Double> maxDayEntry = dailyRain.dayMaxMap.entrySet().stream()
                .max(Map.Entry.comparingByValue()).orElse(null);
        if (maxDayEntry != null && maxDayEntry.getValue() > 0) {
            String day = maxDayEntry.getKey();
            String stcd = dailyRain.dayMaxStationMap.get(day);
            sb.append("最大日雨量为").append(getStationName(stcd, stationMap)).append("站")
                    .append(df.format(maxDayEntry.getValue())).append("mm（").append(formatMonthDay(day)).append("），");
        }
        return sb.toString();
    }

    // ===================== 等值面图 =====================

    private String fetchRainfallDistributionImage(Map<String, Double> stationSumMap,
            Map<String, ST_STBPRP_BPojo> stationMap, String saveDir) {
        return fetchRainfallDistributionImage(stationSumMap, stationMap, saveDir,
                Arrays.asList(0.01, 100.0, 200.0, 300.0),
                Arrays.asList("#62FF62", "#00A600", "#00F7F7", "#0080FF"));
    }

    private String fetchRainfallDistributionImage(Map<String, Double> stationSumMap,
            Map<String, ST_STBPRP_BPojo> stationMap, String saveDir,
            List<Double> levels, List<String> colors) {
        CloseableHttpClient httpClient = null;
        CloseableHttpResponse response = null;
        FileOutputStream fos = null;
        try {
            List<Map<String, Object>> stationList = new ArrayList<>();
            for (Map.Entry<String, Double> entry : stationSumMap.entrySet()) {
                String stcd = entry.getKey();
                Double drp = entry.getValue();
                ST_STBPRP_BPojo station = stationMap.get(stcd);
                if (station == null || station.getLTTD() == null || station.getLGTD() == null) {
                    continue;
                }
                Map<String, Object> item = new HashMap<>();
                item.put("lat", station.getLTTD());
                item.put("lon", station.getLGTD());
                item.put("value", String.valueOf(drp));
                stationList.add(item);
            }
            if (stationList.isEmpty()) {
                return null;
            }
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("stations", stationList);
            requestBody.put("levels", levels);
            requestBody.put("colors", colors);
            requestBody.put("interpolation_method", "trigonometric");
            requestBody.put("resolution", 1000);

            com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
            String jsonStr = mapper.writeValueAsString(requestBody);

            httpClient = HttpClients.createDefault();
            HttpPost httpPost = new HttpPost(dzxmTraeApi + "/multi-regions/image");
            httpPost.setHeader("Content-Type", "application/json");
            httpPost.setEntity(new StringEntity(jsonStr, "UTF-8"));

            response = httpClient.execute(httpPost);
            // 出图服务不通时（本地 9090 没起）会返回 404/500 或一段错误 JSON，
            // 不能当图片写进报表，否则成品里是坏图
            if (response.getStatusLine() == null || response.getStatusLine().getStatusCode() != 200) {
                System.out.println("降水分布图接口返回 " + (response.getStatusLine() == null ? "-" : response.getStatusLine()));
                return null;
            }
            HttpEntity entity = response.getEntity();
            if (entity == null || entity.getContent() == null) {
                return null;
            }
            File dir = new File(saveDir);
            if (!dir.exists()) {
                dir.mkdirs();
            }
            String fileName = "rain_distribution_" + System.currentTimeMillis() + ".png";
            String filePath = saveDir + File.separator + fileName;
            fos = new FileOutputStream(filePath);
            byte[] buffer = new byte[8192];
            int bytesRead;
            java.io.InputStream inputStream = entity.getContent();
            int firstLen = 0;
            byte[] head = new byte[8];
            while ((bytesRead = inputStream.read(buffer)) != -1) {
                if (firstLen < 8) {
                    int n = Math.min(8 - firstLen, bytesRead);
                    System.arraycopy(buffer, 0, head, firstLen, n);
                    firstLen += n;
                }
                fos.write(buffer, 0, bytesRead);
            }
            fos.flush();
            fos.close();
            fos = null;
            // PNG 文件头 \x89PNG
            if (firstLen < 8 || (head[0] & 0xFF) != 0x89 || head[1] != 'P' || head[2] != 'N' || head[3] != 'G') {
                System.out.println("降水分布图接口返回的不是 PNG，已丢弃：" + filePath);
                new File(filePath).delete();
                return null;
            }
            return fileName;
        } catch (Exception e) {
            return null;
        } finally {
            try {
                if (fos != null) {
                    fos.close();
                }
                if (response != null) {
                    response.close();
                }
                if (httpClient != null) {
                    httpClient.close();
                }
            } catch (Exception e) {
            }
        }
    }

    // ===================== 工具方法 =====================

    private String getStationName(String stcd, Map<String, ST_STBPRP_BPojo> stationMap) {
        if (stcd == null || stcd.isEmpty()) {
            return "";
        }
        ST_STBPRP_BPojo station = stationMap.get(stcd);
        if (station != null && station.getSTNM() != null) {
            return station.getSTNM();
        }
        return stcd;
    }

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

    /** "yyyy-MM-dd" -> "M月d日" */
    private String formatMonthDay(String day) {
        if (day == null || day.length() < 10) {
            return day;
        }
        try {
            int m = Integer.parseInt(day.substring(5, 7));
            int d = Integer.parseInt(day.substring(8, 10));
            return m + "月" + d + "日";
        } catch (Exception e) {
            return day;
        }
    }

    /** "yyyy-MM-dd" -> "M/d" */
    private String formatMDay(String day) {
        if (day == null || day.length() < 10) {
            return day;
        }
        try {
            int m = Integer.parseInt(day.substring(5, 7));
            int d = Integer.parseInt(day.substring(8, 10));
            return m + "/" + d;
        } catch (Exception e) {
            return day;
        }
    }

    /** "yyyy-MM-dd HH:mm:ss" -> "M/d" */
    private String formatMDash(String tm) {
        if (tm == null || tm.length() < 10) {
            return tm != null ? tm : "";
        }
        try {
            int m = Integer.parseInt(tm.substring(5, 7));
            int d = Integer.parseInt(tm.substring(8, 10));
            return m + "/" + d;
        } catch (Exception e) {
            return tm;
        }
    }

    private String fmtFlow(double v) {
        String s = df.format(v);
        return s.endsWith(".0") ? s.substring(0, s.length() - 2) : s;
    }

    /** 某天最大60min雨量：[站码, 雨量, 起始时间] */
    private String[] computeDayMax60Rain(String day, List<String> stcdList) {
        try {
            List<ST_PPTN_RPojo> list = pptnData.selectListByTime(null, day + " 00:00:00", day + " 23:59:59", null);
            Set<String> stcdSet = new HashSet<>(stcdList);
            list = list != null ? list.stream().filter(p -> stcdSet.contains(p.getSTCD()))
                    .collect(Collectors.toList()) : null;
            if (list == null || list.isEmpty()) {
                return null;
            }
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
                    if (pojo.getTM() == null || pojo.getDRP() == null) {
                        continue;
                    }
                    try {
                        timeRainList.add(new AbstractMap.SimpleEntry<>(sdf.parse(pojo.getTM()).getTime(), pojo.getDRP()));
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

    // ===================== 表格填充 / 格式化（与月报一致） =====================

    private void fillTable2(XWPFDocument doc, int tableIndex, List<String[]> data) {
        if (data == null || data.isEmpty()) {
            return;
        }
        List<XWPFTable> tables = doc.getTables();
        if (tableIndex >= tables.size()) {
            return;
        }
        XWPFTable table = tables.get(tableIndex);
        CTTbl ctTbl = table.getCTTbl();
        CTTblGrid grid = ctTbl.getTblGrid();
        List<CTRow> ctRows = ctTbl.getTrList();

        int cols = data.get(0).length;
        int rows = data.size();

        int curCols = grid.sizeOfGridColArray();

        // 模板里的样例场次列：多了就整列删掉（不能只清空文字，否则会留下空列）
        if (curCols > cols) {
            for (CTRow ctRow : ctRows) {
                for (int j = ctRow.sizeOfTcArray() - 1; j >= cols; j--) {
                    ctRow.removeTc(j);
                }
            }
            for (int j = curCols - 1; j >= cols; j--) {
                grid.removeGridCol(j);
            }
        }

        // 场次比模板多：按最后一列的单元格克隆，格式（边框/字体）与模板一致
        for (int i = curCols; i < cols; i++) {
            CTTblGridCol gc = grid.addNewGridCol();
            gc.setW(BigInteger.valueOf(grid.getGridColArray(i - 1).getW().intValue()));
        }
        for (CTRow ctRow : ctRows) {
            int curTc = ctRow.sizeOfTcArray();
            for (int i = curTc; i < cols; i++) {
                CTTc src = ctRow.getTcArray(curTc - 1);
                ctRow.addNewTc();
                ctRow.setTcArray(i, (CTTc) src.copy());
            }
        }

        for (int i = 0; i < rows && i < ctRows.size(); i++) {
            CTRow ctRow = ctRows.get(i);
            String[] rowData = data.get(i);
            for (int j = 0; j < rowData.length && j < ctRow.sizeOfTcArray(); j++) {
                setCellTextByCT(ctRow.getTcArray(j), rowData[j]);
            }
        }
        syncTableWidth(ctTbl);
    }

    /** 表格宽度 = 各网格列宽之和（删列之后必须重算，否则表格会被拉宽） */
    private void syncTableWidth(CTTbl ctTbl) {
        CTTblGrid grid = ctTbl.getTblGrid();
        int total = 0;
        for (int i = 0; i < grid.sizeOfGridColArray(); i++) {
            total += grid.getGridColArray(i).getW().intValue();
        }
        CTTblPr tblPr = ctTbl.getTblPr();
        CTTblWidth tblW = tblPr.isSetTblW() ? tblPr.getTblW() : tblPr.addNewTblW();
        if (tblW.getType() == STTblWidth.DXA) {
            tblW.setW(BigInteger.valueOf(total));
        }
    }

    private void fillTable3(XWPFDocument doc, int tableIndex, List<String[]> data) {
        if (data == null || data.isEmpty()) {
            return;
        }
        List<XWPFTable> tables = doc.getTables();
        if (tableIndex >= tables.size()) {
            return;
        }
        XWPFTable table = tables.get(tableIndex);
        CTTbl ctTbl = table.getCTTbl();

        // 数据行一律「克隆模板表头行」再改文字，母版自带正确的列宽、单元格边框（表格本身的
        // tblBorders 是 none，线全靠 tcBorders）、方正仿宋_GB2312 五号、居中。
        // 表头首列「地理区位」是 gridSpan=2（一行 8 个 tc）：地理区位只有一级时直接用；
        // 水利控制片是「大类 + 子片区」两级，则把首列拆成两格（一行 9 个 tc）。
        List<CTRow> trList = ctTbl.getTrList();
        CTRow proto = trList.get(0);
        String prevRegion = null;
        String prevSub = null;
        int pos = trList.size();
        for (String[] rowData : data) {
            String region = nvl(rowData[0]);
            String sub = nvl(rowData[1]);
            boolean mergeRegion = sub.isEmpty() || sub.equals(region);
            boolean regionRestart = !region.equals(prevRegion);
            boolean subRestart = mergeRegion || !sub.equals(prevSub) || regionRestart;

            CTRow ctRow = (CTRow) proto.copy();
            List<CTTc> cells = ctRow.getTcList();
            if (mergeRegion) {
                // 只有一级：首格横跨「地理区位」+「子片区」两格网格
                setGridSpan(cells.get(0), 2);
            } else {
                // 拆首格：去掉 gridSpan，右半边用「测站名称」格克隆一份补上
                setGridSpan(cells.get(0), 1);
                CTTc second = (CTTc) cells.get(1).copy();
                CTTcPr secondPr = second.getTcPr();
                if (secondPr != null && secondPr.isSetGridSpan()) {
                    secondPr.unsetGridSpan();
                }
                ctRow.insertNewTc(1);
                ctRow.setTcArray(1, second);
                cells = ctRow.getTcList();
            }

            setCellTextByCT(cells.get(0), regionRestart ? region : "");
            setVMerge(cells.get(0), regionRestart);
            setBold(cells.get(0), true);
            if (!mergeRegion) {
                setCellTextByCT(cells.get(1), subRestart ? sub : "");
                setVMerge(cells.get(1), subRestart);
            }
            for (int j = 2; j < 9; j++) {
                int cellIdx = mergeRegion ? j - 1 : j;
                setCellTextByCT(cells.get(cellIdx), j < rowData.length ? nvl(rowData[j]) : "");
            }
            table.addRow(new XWPFTableRow(ctRow, table), pos);
            pos++;

            prevRegion = region;
            prevSub = sub;
        }
    }

    /** 表1 数据行：模板只留表头一行，每行以表头行为母版克隆后填值 */
    private void fillTable1(XWPFDocument doc, int tableIndex, List<String[]> data) {
        List<XWPFTable> tables = doc.getTables();
        if (tableIndex >= tables.size() || data == null || data.isEmpty()) {
            return;
        }
        XWPFTable table = tables.get(tableIndex);
        List<CTRow> trList = table.getCTTbl().getTrList();
        if (trList.isEmpty()) {
            return;
        }
        CTRow proto = trList.get(0);
        int pos = trList.size();
        for (String[] rowData : data) {
            CTRow ctRow = (CTRow) proto.copy();
            List<CTTc> cells = ctRow.getTcList();
            for (int j = 0; j < cells.size(); j++) {
                setCellTextByCT(cells.get(j), j < rowData.length ? nvl(rowData[j]) : "");
            }
            table.addRow(new XWPFTableRow(ctRow, table), pos);
            pos++;
        }
    }

    /** 给单元格里所有 run 写加粗（表3 首列「地理区位」是粗体） */
    private void setBold(CTTc tc, boolean bold) {
        for (CTP p : tc.getPList()) {
            for (CTR r : p.getRList()) {
                CTRPr rPr = r.isSetRPr() ? r.getRPr() : r.addNewRPr();
                CTOnOff b = rPr.isSetB() ? rPr.getB() : rPr.addNewB();
                b.setVal(bold ? STOnOff.TRUE : STOnOff.FALSE);
            }
        }
    }

    /** 单元格横向跨几格网格（span<=1 表示不跨，直接把 gridSpan 去掉） */
    private void setGridSpan(CTTc tc, int span) {
        CTTcPr tcPr = tc.isSetTcPr() ? tc.getTcPr() : tc.addNewTcPr();
        if (span <= 1) {
            if (tcPr.isSetGridSpan()) {
                tcPr.unsetGridSpan();
            }
            return;
        }
        CTDecimalNumber gs = tcPr.isSetGridSpan() ? tcPr.getGridSpan() : tcPr.addNewGridSpan();
        gs.setVal(BigInteger.valueOf(span));
    }

    private void setVMerge(CTTc tc, boolean restart) {
        CTTcPr tcPr = tc.isSetTcPr() ? tc.getTcPr() : tc.addNewTcPr();
        CTVMerge vMerge = tcPr.isSetVMerge() ? tcPr.getVMerge() : tcPr.addNewVMerge();
        vMerge.setVal(restart ? STMerge.RESTART : STMerge.CONTINUE);
    }

    /** 取 widths 数组从 from 开始连续 span 列之和 */
    private static int sumWidth(int[] widths, int from, int span) {
        int w = 0;
        for (int i = from; i < from + span; i++) {
            w += widths[Math.min(i, widths.length - 1)];
        }
        return w;
    }

    private static String nvl(String s) {
        return s == null ? "" : s;
    }

    private void setCellTextByCT(CTTc tc, String text) {
        List<CTP> pList = tc.getPList();
        if (pList.isEmpty()) {
            return;
        }
        CTP p = pList.get(0);
        List<CTR> rList = p.getRList();
        if (rList.isEmpty()) {
            CTR r = p.addNewR();
            CTText t = r.addNewT();
            t.setStringValue(text != null ? text : "");
            return;
        }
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
     * 表3 定宽：网格列宽取 {@link #W_TABLE3}，单元格按自己跨的网格列求和，
     * 这样「地理区位」跨两格的行和被合并成一格的行宽度才对得上。
     * （按 tc 下标取宽度的写法，跨列的行会整体错位一格）
     */
    private void setTable3FixedWidth(XWPFTable table) {
        CTTbl ctTbl = table.getCTTbl();
        CTTblPr tblPr = ctTbl.getTblPr();
        CTTblLayoutType layout = tblPr.isSetTblLayout() ? tblPr.getTblLayout() : tblPr.addNewTblLayout();
        layout.setType(STTblLayoutType.FIXED);

        int total = 0;
        for (int w : W_TABLE3) {
            total += w;
        }
        CTTblWidth tblW = tblPr.isSetTblW() ? tblPr.getTblW() : tblPr.addNewTblW();
        tblW.setW(BigInteger.valueOf(total));
        tblW.setType(STTblWidth.DXA);

        CTTblGrid grid = ctTbl.getTblGrid();
        while (grid.sizeOfGridColArray() < W_TABLE3.length) {
            grid.addNewGridCol();
        }
        for (int j = 0; j < grid.sizeOfGridColArray(); j++) {
            grid.getGridColArray(j).setW(BigInteger.valueOf(W_TABLE3[Math.min(j, W_TABLE3.length - 1)]));
        }

        for (CTRow row : ctTbl.getTrList()) {
            int gridIdx = 0;
            for (CTTc tc : row.getTcList()) {
                CTTcPr tcPr = tc.isSetTcPr() ? tc.getTcPr() : tc.addNewTcPr();
                int span = tcPr.isSetGridSpan() ? tcPr.getGridSpan().getVal().intValue() : 1;
                CTTblWidth tcW = tcPr.isSetTcW() ? tcPr.getTcW() : tcPr.addNewTcW();
                tcW.setW(BigInteger.valueOf(sumWidth(W_TABLE3, gridIdx, span)));
                tcW.setType(STTblWidth.DXA);
                gridIdx += span;
            }
        }
    }


    private void centerTable(XWPFDocument doc, int tableIndex) {
        List<XWPFTable> tables = doc.getTables();
        if (tableIndex >= tables.size()) {
            return;
        }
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

    // ===================== 逐场暴雨写回 =====================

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
            return;
        }
        // 正文样式沿用占位段落的 pPr/rPr（仿宋_GB2312 四号、首行缩进2字符）
        CTPPrHolder style = new CTPPrHolder(anchor);

        XWPFParagraph last = anchor;
        for (ReportData.RainBlock block : blocks) {
            if (block.getText() != null && !block.getText().isEmpty()) {
                last = insertAfter(doc, last, p -> {
                    p.getCTP().setPPr(style.textPPr());
                    addStyledRun(p, block.getText(), style.fontName(), style.textSzHalf(), false);
                });
            }
            if (block.getImagePath() != null && new File(block.getImagePath()).exists()) {
                last = insertAfter(doc, last, p -> {
                    p.getCTP().setPPr(style.centerPPr());
                    p.createRun();
                });
                XWPFRun run = last.getRuns().get(0);
                try (FileInputStream fis = new FileInputStream(block.getImagePath())) {
                    run.addPicture(fis, XWPFDocument.PICTURE_TYPE_PNG, block.getImagePath(), RAIN_PIC_W_EMU, RAIN_PIC_H_EMU);
                }
            }
            if (block.getCaption() != null && !block.getCaption().isEmpty()) {
                last = insertAfter(doc, last, p -> {
                    p.getCTP().setPPr(style.centerPPr());
                    addStyledRun(p, block.getCaption(), style.fontName(), style.captionSzHalf(), false);
                });
            }
        }
        int pos = doc.getPosOfParagraph(anchor);
        doc.removeBodyElement(pos);
    }

    /** 从占位段落抽取样式（pPr、字体、正文字号、图题字号） */
    private static class CTPPrHolder {
        private final org.openxmlformats.schemas.wordprocessingml.x2006.main.CTPPr pPr;
        private final String fontName;
        private final int textSzHalf;
        private final int captionSzHalf;

        CTPPrHolder(XWPFParagraph anchor) {
            org.openxmlformats.schemas.wordprocessingml.x2006.main.CTPPr src = anchor.getCTP().getPPr();
            this.pPr = src != null
                    ? (org.openxmlformats.schemas.wordprocessingml.x2006.main.CTPPr) src.copy()
                    : org.openxmlformats.schemas.wordprocessingml.x2006.main.CTPPr.Factory.newInstance();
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
            this.captionSzHalf = 24;
        }

        org.openxmlformats.schemas.wordprocessingml.x2006.main.CTPPr textPPr() {
            return (org.openxmlformats.schemas.wordprocessingml.x2006.main.CTPPr) pPr.copy();
        }

        org.openxmlformats.schemas.wordprocessingml.x2006.main.CTPPr centerPPr() {
            org.openxmlformats.schemas.wordprocessingml.x2006.main.CTPPr copy =
                    (org.openxmlformats.schemas.wordprocessingml.x2006.main.CTPPr) pPr.copy();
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

    /** 在 after 段落之后插入新段落，用 filler 填充后返回它 */
    private XWPFParagraph insertAfter(XWPFDocument doc, XWPFParagraph after,
            java.util.function.Consumer<XWPFParagraph> filler) {
        org.apache.xmlbeans.XmlCursor cursor = after.getCTP().newCursor();
        cursor.toEndToken();
        while (cursor.toNextToken() != org.apache.xmlbeans.XmlCursor.TokenType.START) {
            // 定位到下一个段落/表格的起始标记
        }
        XWPFParagraph created = doc.insertNewParagraph(cursor);
        filler.accept(created);
        return created;
    }

    /** 加一个指定字体/字号的 run（字号直接落 CT 半磅） */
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

    /** 日数据计算结果 */
    private static class DailyRainResult {
        Map<String, Double> dayMaxMap = new LinkedHashMap<>();
        Map<String, Double> dayAvgMap = new LinkedHashMap<>();
        Map<String, String> dayMaxStationMap = new LinkedHashMap<>();
        Map<String, Map<String, Double>> dayStationRainMap = new LinkedHashMap<>();
    }
}
