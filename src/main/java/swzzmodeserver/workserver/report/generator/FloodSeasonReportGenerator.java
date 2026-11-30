package swzzmodeserver.workserver.report.generator;

import org.apache.poi.xwpf.usermodel.ParagraphAlignment;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFTableCell;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.apache.poi.xwpf.usermodel.XWPFTableRow;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTR;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTP;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTRow;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTTbl;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTTblGrid;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTTblGridCol;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTTc;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTText;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import swzzmodeserver.tools.DocxReplaceUtil;
import swzzmodeserver.tools.SqkbChartUtils;
import swzzmodeserver.workserver.data.swzzflood.ST_MONTHAVG_RData;
import swzzmodeserver.workserver.data.swzzflood.ST_RAINYDAY_RData;
import swzzmodeserver.workserver.data.swzzrtsq.RTSQST_PPTN_RData;
import swzzmodeserver.workserver.data.swzzrtsq.RTSQST_STBPRP_BData;
import swzzmodeserver.workserver.data.swzzrtsq.ST_FLOW_RData;
import swzzmodeserver.workserver.data.swzzrtsq.ST_RVAV_RData;
import swzzmodeserver.workserver.data.swzzrtsq.ST_PSTAT_RData;
import swzzmodeserver.workserver.data.swzzrtsq.ST_STBPRP_B_QUData;
import swzzmodeserver.workserver.pojo.swzzflood.ST_MONTHAVG_RPojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_FLOW_RPojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_PPTN_RPojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_RVAV_RPojo;
import swzzmodeserver.workserver.pojo.swzzflood.ST_RAINYDAY_RPojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_PSTAT_RPojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_STBPRP_BPojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_STBPRP_B_QUPojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.TideTjPojo;
import swzzmodeserver.workserver.report.AbstractReportGenerator;
import swzzmodeserver.workserver.report.ReportRequest;
import swzzmodeserver.workserver.server.swzzrtsq.TideTjServer;

import java.io.File;
import java.io.FileOutputStream;
import java.math.BigInteger;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 汛期总结报告 生成器（reportType="汛期报"）。
 *
 * <p>
 * 时间范围 = 报表年份 6月1日 ~ 9月30日（前端传 year，后端拼区间）。
 * 结构：封面 / 总体情况 / 一降水 / 二潮（水）位 / 三流量 / 四梅雨 / 五台风 / 六小结 / 落款。
 * 12 张表 + 5 张图，数据层大量复用月报 / 梅雨期报。
 */
@Component
public class FloodSeasonReportGenerator extends AbstractReportGenerator {

    @Autowired
    private ST_STBPRP_B_QUData quData;

    @Autowired
    private RTSQST_STBPRP_BData stationData;

    @Autowired
    private ST_PSTAT_RData pstatData;

    @Autowired
    private RTSQST_PPTN_RData pptnData;

    @Autowired
    private TideTjServer tideTjServer;

    /** ST_RAINYDAY_R：多年平均面雨量来源（与月报同口径，STCD=310000 为全市） */
    @Autowired
    private ST_RAINYDAY_RData rainydayRData;

    /** ST_MONTHAVG_R：多年平均高潮位 / 多年平均月最高潮位（与月报同口径） */
    @Autowired
    private ST_MONTHAVG_RData monthavgRData;

    /** ST_FLOW_R：5 分钟瞬时流量，日平均后求月平均/汛期平均 */
    @Autowired
    private ST_FLOW_RData flowRData;

    /** ST_RVAV_R：整编日平均流量，仅用于「比 2025 年汛期」的同期对比 */
    @Autowired
    private ST_RVAV_RData rvavRData;

    @Value("${http.urlPath.dzxmTraeApi}")
    private String dzxmTraeApi;

    private static final DecimalFormat df = new DecimalFormat("0.0");
    private static final DecimalFormat df2 = new DecimalFormat("0.00");

    /** 雨量站点 PID（与月报/梅雨期报一致） */
    private static final String RAIN_PID = "201901101419326076-1-1";

    /** 潮（水）位防汛代表站分组 PID（与梅雨期报同一口径，约 45 站） */
    private static final String PID_TIDE_REPRESENT = "2026031114184492913-3";

    /** 汛期四个月 */
    private static final int[] MONTHS = { 6, 7, 8, 9 };

    /** ST_MONTHAVG_R 类型（月报/梅雨期报同口径） */
    private static final String TYPE_AVG_HIGH = "多年月平均高潮位";
    private static final String TYPE_AVG_MAX = "多年平均月最高潮位";

    /** 潮位代表站（表2-1、表2-2）：黄浦江干流及沿江沿海 */
    private static final List<TideStationDef> TS_MAIN = Arrays.asList(
            new TideStationDef("黄浦江干流", "黄浦公园", "63401500"),
            new TideStationDef("黄浦江干流", "吴淞口", "63401750"),
            new TideStationDef("杭州湾", "芦潮港", "63405800"),
            new TideStationDef("杭州湾", "金山嘴", "63405900"),
            new TideStationDef("长江口", "堡镇", "62701500"),
            new TideStationDef("长江口", "高桥", "62701710"));

    /** 潮位代表站（表2-3）：黄浦江上游及苏州河（7 站，无夏字圩） */
    private static final List<TideStationDef> TS_UP = Arrays.asList(
            new TideStationDef("上游干流", "米市渡", "63401100"),
            new TideStationDef("上游边界", "金泽", "63403200"),
            new TideStationDef("上游边界", "枫围", "63402500"),
            new TideStationDef("上游支流", "泖甸", "63403100"),
            new TideStationDef("上游支流", "洙泾", "63402300"),
            new TideStationDef("上游支流", "东团", "63402910"),
            new TideStationDef("苏州河", "北新泾", "63405150"));

    /** 潮位代表站（表2-4）：黄浦江上游及苏州河（8 站，多夏字圩） */
    private static final List<TideStationDef> TS_UP_MONTH = Arrays.asList(
            new TideStationDef("上游干流", "米市渡", "63401100"),
            new TideStationDef("上游边界", "金泽", "63403200"),
            new TideStationDef("上游边界", "枫围", "63402500"),
            new TideStationDef("上游支流", "泖甸", "63403100"),
            new TideStationDef("上游支流", "洙泾", "63402300"),
            new TideStationDef("上游支流", "东团", "63402910"),
            new TideStationDef("上游支流", "夏字圩", "63402700"),
            new TideStationDef("苏州河", "北新泾", "63405150"));

    /** 水利片代表站（表2-5、表2-6） */
    private static final List<TideStationDef> TS_SLP = Arrays.asList(
            new TideStationDef("青松片", "青浦南门", "63404000"),
            new TideStationDef("青松片", "陈坊桥", "63404100"),
            new TideStationDef("商榻片", "商榻", "63403800"),
            new TideStationDef("嘉宝北片", "嘉定南门", "63405480"),
            new TideStationDef("太北片", "莲盛", "63403130"),
            new TideStationDef("太南片", "朱枫闸", "63422860"),
            new TideStationDef("浦南东片", "张堰", "63401900"),
            new TideStationDef("浦东片", "祝桥", "63425700"),
            new TideStationDef("浦东片", "南桥", "63404500"),
            new TideStationDef("浦东片", "书院", "63404830"),
            new TideStationDef("浦东片", "赵桥", "63404970"),
            new TideStationDef("淀北片", "虹桥", "63404700"),
            new TideStationDef("淀南片", "北桥", "63425120"),
            new TideStationDef("蕴南片", "志丹泵站", "63404710"),
            new TideStationDef("崇明岛片", "崇明新城", "62724645"),
            // 客户端「横沙民星」实际取横沙新民站(62701620)的数据：最高2.43/平均2.01/超警1天与成品一致
            new TideStationDef("横沙岛片", "横沙民星", "62701620"));

    /** 潮位站定义（区域 + 站名 + 站码） */
    private static class TideStationDef {
        final String area;
        final String name;
        final String stcd;

        TideStationDef(String area, String name, String stcd) {
            this.area = area;
            this.name = name;
            this.stcd = stcd;
        }
    }

    /** 流量代表站（表3-1 顺序，与客户成品一致） */
    private static final List<FlowStationDef> FLOW_STATIONS = Arrays.asList(
            new FlowStationDef("松浦大桥", "63401120"),
            new FlowStationDef("夏字圩", "63402700"),
            new FlowStationDef("黄渡", "63405100"),
            new FlowStationDef("三角渡", "63402600"),
            new FlowStationDef("练塘", "63403190"),
            new FlowStationDef("河祝", "63402950"),
            new FlowStationDef("蒋古渡", "63402450"),
            new FlowStationDef("东团", "63402910"));

    /** 流量站定义（站名 + 站码） */
    private static class FlowStationDef {
        final String name;
        final String stcd;

        FlowStationDef(String name, String stcd) {
            this.name = name;
            this.stcd = stcd;
        }
    }

    /** 判定遥测异常流量的阈值（m³/s）：正常站瞬时流量远小于该值，蒋古渡等站存在 -70 万、+3.6 万的坏值 */
    private static final double MAX_SANE_Q = 10000.0;

    /** ST_MONTHAVG_R 的「多年平均月均值流量」类型 */
    private static final String TYPE_AVG_FLOW = "多年平均月均值流量";

    /** 潮位章节数据（extractData 算好，fillTemplate 落表） */
    private List<String[]> tideRows21;
    private List<String[]> tideRows22;
    private List<String[]> tideRows23;
    private List<String[]> tideRows24;
    private List<String[]> tideRows25;
    private List<String[]> tideRows26;
    private Map<String, TideTjPojo> tideSeasonMap = Collections.emptyMap();
    private final Map<Integer, Map<String, TideTjPojo>> tideMonthMap = new HashMap<>();
    private final Map<String, Map<Integer, Double>> cnHighMap = new HashMap<>();
    private final Map<String, Map<Integer, Double>> cnMaxMap = new HashMap<>();
    /** 汛期起止，用于判定「历史最高」是否已被本汛期刷新 */
    private String seasonStime;
    private String seasonEtime;

    /** 潮（水）位防汛代表站（PID 口径）统计：总数 / 超历史 / 超保证 / 超警戒，总体情况用 */
    private int pidTideTotal;
    private int pidTideHist;
    private int pidTideGr;
    private int pidTideWrz;

    /** 降水章节算好的中间量，留给「总体情况」「六、小结」（它们要在潮位/流量之后才生成） */
    private Map<String, Double> ztSeasonSumMap;
    private Map<Integer, Map<String, Double>> ztMonthSumMap;
    private Map<Integer, DailyRainResult> ztMonthDailyRain;
    private List<String[]> ztAreaRainTable;
    private Map<String, Double> ztChangNianRain;
    private String[] ztSeasonMax60;
    /** 雨量站基础信息（小结里要写单站最大/最小雨量站名与区县） */
    private Map<String, ST_STBPRP_BPojo> ztStationMap;
    private Map<String, String> ztStcdToAddvnm;

    /** 流量章节数据：站码 -> 月 -> 平均流量 / 站码 -> 汛期平均流量 */
    private final Map<String, Map<Integer, Double>> flowMonthMap = new HashMap<>();
    private final Map<String, Double> flowSeasonMap = new HashMap<>();
    /** 站码 -> 月 -> 多年同期平均流量 */
    private final Map<String, Map<Integer, Double>> cnFlowMap = new HashMap<>();
    /** 上一年汛期平均流量（站码 -> 值），取不到则为空 */
    private final Map<String, Double> lastYearFlowMap = new HashMap<>();
    private List<String[]> flowRows31;
    private List<String[]> flowRows32;
    /** 报表年份（「比 2025 年」等文字里用） */
    private int reportYear;

    @Override
    public String getReportType() {
        return "汛期报";
    }

    @Override
    protected String getTemplateName() {
        return "FloodSeasonReport.docx";
    }

    @Override
    protected String getOutputDirName() {
        return "flood_season";
    }

    @Override
    protected ReportData extractData(ReportRequest params) throws Exception {
        // 前端传汛期起止时间 stime/etime（yyyy-MM-dd），后端按区间取数
        LocalDate startDate = parseDate(params.getStime());
        LocalDate endDate = parseDate(params.getEtime());
        if (startDate == null || endDate == null) {
            throw new RuntimeException("请传入汛期起止时间 stime 和 etime，格式 yyyy-MM-dd");
        }
        if (endDate.isBefore(startDate)) {
            throw new RuntimeException("etime 不能早于 stime");
        }
        String year = String.valueOf(startDate.getYear());

        ReportData data = new ReportData();
        int qihao = calculateNextQihao(params);

        // 封面占位符
        data.addPlaceholder("XQKB_YEAR", year);
        data.addPlaceholder("XQKB_QIHAO", String.valueOf(qihao));
        data.addPlaceholder("XQKB_TM", new SimpleDateFormat("yyyy年M月d日").format(new Date()));
        data.setTitle(year + "年汛期上海地区水雨情概况");
        data.addPlaceholder("XQKB_TITLE", year + "年汛期上海地区水雨情概况");

        // 表 / 图标题
        data.addPlaceholder("XQKB_BIAO1_1_TITLE", year + "年汛期各区雨量统计表");
        data.addPlaceholder("XQKB_BIAO1_2_TITLE", year + "年6月上海市局部暴雨情况统计表");
        data.addPlaceholder("XQKB_BIAO1_3_TITLE", year + "年7月上海市局部暴雨情况统计表");
        data.addPlaceholder("XQKB_BIAO1_4_TITLE", year + "年8月上海市局部暴雨情况统计表");
        data.addPlaceholder("XQKB_BIAO1_5_TITLE", year + "年9月上海市局部暴雨情况统计表");
        data.addPlaceholder("XQKB_BIAO2_1_TITLE", "汛期黄浦江干流及沿江沿海主要潮位站情况表");
        data.addPlaceholder("XQKB_BIAO2_3_TITLE", "汛期黄浦江上游及苏州河潮位情况表");
        data.addPlaceholder("XQKB_BIAO2_4_TITLE", "汛期各月黄浦江上游及苏州河潮位情况表");
        data.addPlaceholder("XQKB_BIAO2_5_TITLE", "汛期各水利片代表站水位情况表");
        data.addPlaceholder("XQKB_BIAO2_6_TITLE", "汛期各月各水利片代表站水位情况表");
        data.addPlaceholder("XQKB_BIAO3_1_TITLE", year + "年汛期流量统计表");
        data.addPlaceholder("XQKB_BIAO3_2_TITLE", year + "年汛期三支流量及其占比");
        data.addPlaceholder("XQKB_TU1_1_TITLE", year + "年汛期雨量与多年同期对比图");
        data.addPlaceholder("XQKB_TU1_2_TITLE", year + "年汛期雨量分布图");
        data.addPlaceholder("XQKB_TU3_1_TITLE", year + "年汛期流量对比图");
        data.addPlaceholder("XQKB_TU4_1_TITLE", year + "年梅雨期降水量分布图");

        // 一、降水章节
        buildRainSection(data, year, startDate, endDate);

        // 二、潮（水）位章节
        buildTideSection(data, startDate, endDate);

        // 三、流量章节
        buildFlowSection(data, startDate, endDate);

        // 总体情况：降水 + 潮位 + 流量都算完后再生成（客户成品是一个自然段，模板拆成 ZT0~ZT5）
        buildZongtiSection(data, ztSeasonSumMap, ztMonthSumMap, ztMonthDailyRain,
                ztAreaRainTable, ztChangNianRain, ztSeasonMax60);

        // 六、小结：1/2/4 条数据驱动自动生成，3（梅雨）、5（台风）只留序号由客户补
        buildXiaojieSection(data, startDate, endDate);

        // 其余章节（梅雨/台风）由客户补充，占位符留空
        for (String key : Arrays.asList(
                "XQKB_MEIYU1", "XQKB_MEIYU2", "XQKB_MEIYU3", "XQKB_TF_INTRO", "XQKB_TF_2609",
                "XQKB_TF_2613")) {
            data.addPlaceholder(key, "");
        }
        // 图4-1（梅雨期降水分布图）属梅雨章节，由客户补插，这里留一句可见的插入提示
        data.addPlaceholder("XQKB_TU4_1", "（此处插入图4-1）");

        return data;
    }

    /** 一、降水章节：全市/各区汛期累计雨量 + 表1-1 + 表1-2~1-5 + 图1-2 + 文字 */
    private void buildRainSection(ReportData data, String year, LocalDate startDate, LocalDate endDate) {
        List<String> stcdList = getRainStcdList();
        Map<String, ST_STBPRP_BPojo> stationMap = new HashMap<>();
        Map<String, String> stcdToAddvnm = buildStationMaps(stcdList, stationMap);

        // 全市/各区汛期累计雨量（日数据按区间累加）
        Map<String, Double> seasonSumMap = queryRainSumInRange(stcdList, startDate, endDate);

        // 表1-1 各区雨量统计表（6 列）
        List<String[]> areaRainTable = buildAreaRainTable(seasonSumMap, stationMap, stcdToAddvnm);
        data.setTableData(areaRainTable);

        String chartSaveDir = templateFilePath + File.separator + getOutputDirName();

        // 表1-2~1-5：逐月局部暴雨情况统计表 + 逐月降水文字
        Map<Integer, Map<String, Double>> monthSumMap = new LinkedHashMap<>();
        Map<Integer, DailyRainResult> monthDailyRain = new LinkedHashMap<>();
        Map<Integer, List<String[]>> monthTable2 = new LinkedHashMap<>();
        String[] seasonMax60 = null; // [站码, 雨量, 起始时间]
        double seasonMax60Val = -1;
        for (int m : MONTHS) {
            LocalDate ms = LocalDate.of(Integer.parseInt(year), m, 1);
            LocalDate me = ms.plusMonths(1).minusDays(1);
            DailyRainResult dr = queryDailyRain(stcdList, ms, me);
            monthDailyRain.put(m, dr);
            monthSumMap.put(m, queryRainSumInRange(stcdList, ms, me));

            // 各场次最大60min雨量
            Map<String, String[]> max60ByDay = new LinkedHashMap<>();
            for (Map.Entry<String, Double> e : dr.dayMaxMap.entrySet()) {
                if (e.getValue() >= 50) {
                    String[] m60 = computeDayMax60Rain(e.getKey(), stcdList);
                    max60ByDay.put(e.getKey(), m60 != null ? m60 : new String[] { "", "", "" });
                    if (m60 != null && m60[1] != null && !m60[1].isEmpty()) {
                        double v = toDouble(m60[1]);
                        if (v > seasonMax60Val) {
                            seasonMax60Val = v;
                            seasonMax60 = m60;
                        }
                    }
                }
            }
            monthTable2.put(m, buildTable2Data(dr, stationMap, stcdToAddvnm, max60ByDay));
        }
        data.setTable2Data(monthTable2.get(6));
        data.setTable3Data(monthTable2.get(7));
        data.setTable4Data(monthTable2.get(8));
        data.setTable5Data(monthTable2.get(9));

        // 图1-1 汛期雨量与多年同期对比图
        Map<String, Double> curRain = new LinkedHashMap<>();
        for (int m : MONTHS) {
            curRain.put(m + "月", avgOf(monthSumMap.get(m)));
        }
        curRain.put("汛期", avgOf(seasonSumMap));
        Map<String, Double> changNianRain = queryManyYearCityRain();
        String compareChart = SqkbChartUtils.generateRainCompareChart(curRain, changNianRain,
                year + "年", chartSaveDir);
        if (compareChart != null) {
            data.addImage("XQKB_TU1_1", compareChart, "");
        }

        // 图1-2 汛期雨量分布等值面
        String dzmImage = fetchRainfallDistributionImage(seasonSumMap, stationMap, chartSaveDir);
        if (dzmImage != null) {
            data.addImage("XQKB_TU1_2", chartSaveDir + File.separator + dzmImage, "");
        }

        // 文字（总体情况要等潮位/流量算完再生成，见 extractData）
        ztSeasonSumMap = seasonSumMap;
        ztMonthSumMap = monthSumMap;
        ztMonthDailyRain = monthDailyRain;
        ztAreaRainTable = areaRainTable;
        ztChangNianRain = changNianRain;
        ztSeasonMax60 = seasonMax60;
        ztStationMap = stationMap;
        ztStcdToAddvnm = stcdToAddvnm;
        data.addPlaceholder("XQKB_JS_ZONG", buildJsZongText(seasonSumMap, monthDailyRain));
        data.addPlaceholder("XQKB_JS_TIME", buildJsTimeText(year, monthSumMap));
        data.addPlaceholder("XQKB_JS_KJ", buildJsKjText(areaRainTable));
        data.addPlaceholder("XQKB_BYNOTE", buildBynoteText(monthDailyRain, stationMap));
    }

    /** 分区/全市面雨量 Map 的平均值（全市面雨量） */
    private double avgOf(Map<String, Double> map) {
        if (map == null || map.isEmpty()) {
            return 0.0;
        }
        double sum = 0;
        int cnt = 0;
        for (double v : map.values()) {
            sum += v;
            cnt++;
        }
        return cnt > 0 ? sum / cnt : 0.0;
    }

    /**
     * 全市多年同期（常年）面雨量：ST_RAINYDAY_R 里 STCD=310000、MONTH=6~9、YEAR&gt;=1991。
     *
     * <p>
     * 各月取该月 DRP 的多年平均；汛期取「四个月齐全的年份」的 6-9 月合计再求平均，
     * 避免缺月年份把汛期常年值拉低。
     *
     * @return key 为 "6月"/"7月"/"8月"/"9月"/"汛期"
     */
    private Map<String, Double> queryManyYearCityRain() {
        Map<String, Double> result = new LinkedHashMap<>();
        try {
            Map<Integer, Map<Integer, Double>> yearMonth = new LinkedHashMap<>(); // 年 -> (月 -> 雨量)
            Map<Integer, Double> monthSum = new LinkedHashMap<>();
            Map<Integer, Integer> monthCnt = new LinkedHashMap<>();
            for (int m : MONTHS) {
                List<ST_RAINYDAY_RPojo> list = rainydayRData.selectByMonthYear(m, 1991);
                if (list == null) {
                    continue;
                }
                for (ST_RAINYDAY_RPojo p : list) {
                    if (!"310000".equals(p.getSTCD()) || p.getDRP() == null || p.getYEAR() == null) {
                        continue;
                    }
                    yearMonth.computeIfAbsent(p.getYEAR(), k -> new LinkedHashMap<>()).merge(m, p.getDRP(),
                            Double::sum);
                    monthSum.merge(m, p.getDRP(), Double::sum);
                    monthCnt.merge(m, 1, Integer::sum);
                }
            }
            for (int m : MONTHS) {
                Integer c = monthCnt.get(m);
                if (c != null && c > 0) {
                    result.put(m + "月", monthSum.get(m) / c);
                }
            }
            double seasonSum = 0;
            int seasonCnt = 0;
            for (Map<Integer, Double> ym : yearMonth.values()) {
                if (ym.get(6) == null || ym.get(7) == null || ym.get(8) == null || ym.get(9) == null) {
                    continue;
                }
                seasonSum += ym.get(6) + ym.get(7) + ym.get(8) + ym.get(9);
                seasonCnt++;
            }
            if (seasonCnt > 0) {
                result.put("汛期", seasonSum / seasonCnt);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return result;
    }

    /** 降水综述的统计口径：全市均值、暴雨日计数、单站最大日雨量，特征词与数据句共用 */
    private class RainSummary {
        final double cityAvg;
        final Double seasonCn;
        int tbao, da, bao;
        Map.Entry<String, Double> maxDay;

        RainSummary(Map<String, Double> seasonSumMap,
                Map<Integer, DailyRainResult> monthDailyRain, Map<String, Double> changNianRain) {
            this.cityAvg = avgOf(seasonSumMap);
            this.seasonCn = changNianRain == null ? null : changNianRain.get("汛期");
            if (monthDailyRain != null) {
                for (DailyRainResult dr : monthDailyRain.values()) {
                    for (Map.Entry<String, Double> e : dr.dayMaxMap.entrySet()) {
                        double v = e.getValue();
                        if (v >= 200) {
                            tbao++;
                        } else if (v >= 100) {
                            da++;
                        } else if (v >= 50) {
                            bao++;
                        }
                        if (v > 0 && (maxDay == null || v > maxDay.getValue())) {
                            maxDay = e;
                        }
                    }
                }
            }
        }
    }

    /**
     * 总体情况：客户成品是一个自然段，「总述 + 一是～五是」。
     * 模板里同一段落拆成 6 个占位符，特征词全部按当年数据判定（不写死），
     * 三是（梅雨）、五是（台风）只出标号，内容由客户补充。
     */
    private void buildZongtiSection(ReportData data,
            Map<String, Double> seasonSumMap,
            Map<Integer, Map<String, Double>> monthSumMap,
            Map<Integer, DailyRainResult> monthDailyRain,
            List<String[]> areaRainTable, Map<String, Double> changNianRain, String[] seasonMax60) {
        RainSummary rs = new RainSummary(seasonSumMap, monthDailyRain, changNianRain);

        // 总述：特征词由数据判定；「台风周期长」由客户按台风章节自行补充
        List<String> features = new ArrayList<>();
        addIfNotEmpty(features, rainTotalWord(rs));
        addIfNotEmpty(features, rainStormWord(rs));
        addIfNotEmpty(features, inflowFeatureWord());
        addIfNotEmpty(features, tideShortFeature());
        data.addPlaceholder("XQKB_ZT0", features.isEmpty() ? ""
                : "汛期，本市汛情总体呈现" + String.join("、", features) + "等特征。");

        // 一是 降水
        List<String> rainWords = new ArrayList<>();
        addIfNotEmpty(rainWords, rainTotalWord(rs));
        addIfNotEmpty(rainWords, rainStormWord(rs));
        data.addPlaceholder("XQKB_ZT1", "一是" + String.join("，", rainWords) + "。"
                + buildRainDataText(rs, monthSumMap, areaRainTable, changNianRain, seasonMax60));

        // 二是 潮（水）位
        data.addPlaceholder("XQKB_ZT2", "二是" + tideFeatureWord() + "。" + buildZtTideData());

        // 三是 梅雨 / 五是 台风：只留标号，内容由客户补充
        data.addPlaceholder("XQKB_ZT3", "三是");
        data.addPlaceholder("XQKB_ZT5", "五是");

        // 四是 上游来水
        String inflow = inflowFeatureWord();
        data.addPlaceholder("XQKB_ZT4", "四是" + (inflow.isEmpty() ? "上游来水" : inflow)
                + "。" + buildZtInflowData());
    }

    private void addIfNotEmpty(List<String> list, String s) {
        if (s != null && !s.isEmpty()) {
            list.add(s);
        }
    }

    // ===================== 六、小结 =====================

    /**
     * 六、小结：客户成品是 5 条编号段落。
     * 第 1、2、4 条的数据全部来自库（降水/潮位/流量），自动生成；
     * 第 3 条（梅雨）、第 5 条（台风）由客户补充，这里只留序号。
     */
    private void buildXiaojieSection(ReportData data, LocalDate startDate, LocalDate endDate) {
        RainSummary rs = new RainSummary(ztSeasonSumMap, ztMonthDailyRain, ztChangNianRain);
        int days = (int) (endDate.toEpochDay() - startDate.toEpochDay()) + 1;
        data.addPlaceholder("XQKB_XJ1", buildXjRain(rs));
        data.addPlaceholder("XQKB_XJ2", buildXjTide());
        data.addPlaceholder("XQKB_XJ3", "3.");
        data.addPlaceholder("XQKB_XJ4", buildXjFlow(days));
        data.addPlaceholder("XQKB_XJ5", "5.");
    }

    /** 第 1 条：降水总量/暴雨强度/时空分布/局地特征 + 逐月雨量、极值区与站、暴雨日、最大日雨量与 60min */
    private String buildXjRain(RainSummary rs) {
        List<String> feats = new ArrayList<>();
        addIfNotEmpty(feats, rainTotalWord(rs));
        addIfNotEmpty(feats, rainStormWord(rs));
        addIfNotEmpty(feats, rainSpaceWord());
        addIfNotEmpty(feats, rainLocalWord(rs));

        StringBuilder sb = new StringBuilder("1．");
        sb.append(feats.isEmpty() ? "降水" : String.join("，", feats)).append("。");

        // 全市均值 + 常年
        sb.append("全市平均降水量").append(df.format(rs.cityAvg)).append("mm");
        if (rs.seasonCn != null && rs.seasonCn > 0) {
            sb.append("，比常年同期").append(compareCheng(rs.cityAvg, rs.seasonCn));
        }
        sb.append("。");

        // 6-9 月雨量
        List<String> monthVals = new ArrayList<>();
        for (int m : MONTHS) {
            monthVals.add(df.format(avgOf(ztMonthSumMap.get(m))) + "mm");
        }
        sb.append("6月-9月降水量分别为").append(String.join("、", monthVals)).append("。");

        // 各月与常年比较
        List<String> monthDevs = new ArrayList<>();
        for (int m : MONTHS) {
            String dev = monthDevWord(avgOf(ztMonthSumMap.get(m)),
                    ztChangNianRain == null ? null : ztChangNianRain.get(m + "月"));
            if (!dev.isEmpty()) {
                monthDevs.add(m + "月" + dev);
            }
        }
        if (!monthDevs.isEmpty()) {
            sb.append("降水量与常年同期相比，").append(String.join("，", monthDevs))
                    .append("；");
        }

        // 区域极值 + 单站极值
        String[] maxArea = extremeArea(true);
        String[] minArea = extremeArea(false);
        if (maxArea != null) {
            sb.append("降水最大为").append(maxArea[0]).append(maxArea[1]).append("mm");
        }
        if (minArea != null) {
            sb.append("，最小").append(minArea[0]).append(minArea[1]).append("mm");
        }
        String maxStation = extremeStation(true);
        String minStation = extremeStation(false);
        if (maxStation != null) {
            sb.append("，单站最大为").append(maxStation);
        }
        if (minStation != null) {
            sb.append("，单站最小为").append(minStation);
        }
        sb.append("。");

        // 暴雨日统计：0 天的等级不写（客户 2026-11-19 要求）
        sb.append(joinRainLevels("汛期共发生", "、", "汛期未出现暴雨。",
                "特大暴雨日", rs.tbao, "大暴雨日", rs.da, "暴雨日", rs.bao));

        // 最大日雨量、最大 60min
        if (rs.maxDay != null) {
            sb.append("单站最大日雨量").append(df.format(rs.maxDay.getValue())).append("mm（")
                    .append(formatMonthDay(rs.maxDay.getKey())).append("）");
        }
        if (ztSeasonMax60 != null && ztSeasonMax60[1] != null && !ztSeasonMax60[1].isEmpty()) {
            if (rs.maxDay != null) {
                sb.append("，");
            }
            sb.append("最大60min降水量").append(ztSeasonMax60[1]).append("mm（")
                    .append(format60MinWindow(ztSeasonMax60[2])).append("）");
        }
        sb.append("。");
        return sb.toString();
    }

    /** 第 2 条：潮（水）位——45 站超历史/超保证/超警戒站数 + 代表站最高潮位及超警次数 */
    private String buildXjTide() {
        return "2." + tideFeatureWord() + "。" + buildTideCountSentence() + buildTideStationFacts(true);
    }

    /** 第 4 条：上游来水——松浦大桥、黄渡汛期平均流量/折合水量/比常年 + 逐月流量及成数 */
    private String buildXjFlow(int days) {
        StringBuilder sb = new StringBuilder("4.");
        String inflow = inflowFeatureWord();
        sb.append(inflow.isEmpty() ? "上游来水" : inflow).append("。");
        appendXjFlowClause(sb, "黄浦江干流", "松浦大桥", "63401120", days);
        sb.append("。");
        appendXjFlowClause(sb, "苏州河上游", "黄渡", "63405100", days);
        sb.append("。");
        return sb.toString();
    }

    private void appendXjFlowClause(StringBuilder sb, String prefix, String name, String stcd, int days) {
        Double q = flowSeasonMap.get(stcd);
        Double cn = cnFlowSeason(stcd);
        sb.append(prefix).append(name).append("站断面平均流量为").append(fq(q)).append("m3/s，折合水量")
                .append(f2(flowWater(q, days))).append("亿m3");
        appendClause(sb, flowDevClause(q, cn));
        List<String> vals = new ArrayList<>();
        List<String> devs = new ArrayList<>();
        for (int m : MONTHS) {
            vals.add(fq(flowOf(stcd, m)) + "m3/s");
            devs.add(flowDevShort(flowOf(stcd, m), cnOf(stcd, m)));
        }
        sb.append("，6~9月平均流量分别为").append(String.join("、", vals))
                .append("，分别比常年同期").append(joinFlowDevs(devs));
    }

    /** 四个月同向时只保留第一个方向词：「多19.5%、23.6%、61.3%」；异向时逐项带「多/少」 */
    private String joinFlowDevs(List<String> devs) {
        if (devs.isEmpty()) {
            return "";
        }
        boolean allMore = true;
        boolean allLess = true;
        for (String d : devs) {
            allMore &= d.startsWith("多");
            allLess &= d.startsWith("少");
        }
        if (!allMore && !allLess) {
            return String.join("、", devs);
        }
        List<String> trimmed = new ArrayList<>();
        trimmed.add(devs.get(0));
        for (int i = 1; i < devs.size(); i++) {
            String d = devs.get(i);
            trimmed.add(d.length() > 1 ? d.substring(1) : d);
        }
        return String.join("、", trimmed);
    }

    // ---------------- 六、小结：特征词与极值 ----------------

    /** 「时空分布不均 / 较均匀」：各区面雨量极差 ≥ 全市均值的 30% 记为不均 */
    private String rainSpaceWord() {
        String[] maxArea = extremeArea(true);
        String[] minArea = extremeArea(false);
        if (maxArea == null || minArea == null) {
            return "";
        }
        double mean = avgOf(ztSeasonSumMap);
        if (mean <= 0) {
            return "";
        }
        return (toDouble(maxArea[1]) - toDouble(minArea[1])) / mean >= 0.3
                ? "时空分布不均" : "时空分布较均匀";
    }

    /** 「降雨局地特征显著」：单站最大雨量 ≥ 全市均值的 1.3 倍 */
    private String rainLocalWord(RainSummary rs) {
        Map.Entry<String, Double> max = extremeStationEntry(true);
        if (max == null || rs.cityAvg <= 0) {
            return "";
        }
        return max.getValue() / rs.cityAvg >= 1.3 ? "降雨局地特征显著" : "降雨局地差异较小";
    }

    /** 各区面雨量极值行（[0]=区域名，[1]=雨量），忽略「全市」与 0 值 */
    private String[] extremeArea(boolean max) {
        if (ztAreaRainTable == null) {
            return null;
        }
        String[] best = null;
        for (String[] row : ztAreaRainTable) {
            if (row == null || row.length < 2 || "全市".equals(row[0]) || toDouble(row[1]) <= 0) {
                continue;
            }
            if (best == null || (max
                    ? toDouble(row[1]) > toDouble(best[1])
                    : toDouble(row[1]) < toDouble(best[1]))) {
                best = row;
            }
        }
        return best;
    }

    /** 单站汛期雨量极值条目 */
    private Map.Entry<String, Double> extremeStationEntry(boolean max) {
        if (ztSeasonSumMap == null || ztSeasonSumMap.isEmpty()) {
            return null;
        }
        Map.Entry<String, Double> best = null;
        for (Map.Entry<String, Double> e : ztSeasonSumMap.entrySet()) {
            if (e.getKey() == null || e.getValue() == null || e.getValue() <= 0) {
                continue;
            }
            if (best == null || (max
                    ? e.getValue() > best.getValue()
                    : e.getValue() < best.getValue())) {
                best = e;
            }
        }
        return best;
    }

    /** 「浦东新区的塘桥站1299.5mm」 */
    private String extremeStation(boolean max) {
        Map.Entry<String, Double> best = extremeStationEntry(max);
        if (best == null) {
            return null;
        }
        String addvnm = ztStcdToAddvnm == null ? null : ztStcdToAddvnm.get(best.getKey());
        String name = ztStationMap == null ? "" : getStationName(best.getKey(), ztStationMap);
        if (name != null && !name.isEmpty() && !name.endsWith("站")
                && !name.endsWith("）") && !name.endsWith(")")) {
            name += "站";
        }
        return (addvnm == null || addvnm.isEmpty() ? "" : addvnm + "的") + name
                + df.format(best.getValue()) + "mm";
    }

    /** 逐月「持平 / 偏多六成 / 偏少三成」；成数 ≥10 用「倍」，避免出现「偏多十一成」 */
    private String monthDevWord(double cur, Double cn) {
        if (cn == null || cn <= 0) {
            return "";
        }
        double bili = (cur - cn) / cn * 10;
        int z = (int) Math.rint(bili);
        if (Math.abs(z) <= 1) {
            return "持平";
        }
        String dir = bili < 0 ? "偏少" : "偏多";
        int abs = Math.abs(z);
        if (abs >= 10) {
            return dir + numToChinese(Math.max(1, (int) Math.rint(abs / 10.0))) + "倍";
        }
        return dir + numToChinese(abs) + "成";
    }

    // ---------------- 总体情况：特征词判定 ----------------

    /** 「降水总量多 / 少 / 与常年相当 / 偏多」——按全市均值和常年同期比较的成数判定 */
    private String rainTotalWord(RainSummary rs) {
        if (rs.seasonCn == null || rs.seasonCn <= 0) {
            return "降水";
        }
        int z = chengOf(rs.cityAvg, rs.seasonCn);
        if (Math.abs(z) <= 1) {
            return "降水总量与常年相当";
        }
        return z > 0 ? "降水总量多" : "降水总量少";
    }

    /** 「暴雨强度强 / 较强 / 偏弱」——按特大暴雨日、大暴雨日和单站最大日雨量判定 */
    private String rainStormWord(RainSummary rs) {
        double maxDay = rs.maxDay == null ? 0 : rs.maxDay.getValue();
        if (rs.tbao > 0 || rs.da > 0 || maxDay >= 100) {
            return "暴雨强度强";
        }
        if (rs.bao > 0 || maxDay >= 50) {
            return "暴雨强度较强";
        }
        return "暴雨强度偏弱";
    }

    /** 总述用短句：「水位创新高」等（二是里用 {@link #tideFeatureWord()} 的完整句） */
    private String tideShortFeature() {
        if (pidTideTotal <= 0) {
            return "";
        }
        if (pidTideHist > 0) {
            return "水位创新高";
        }
        if (pidTideGr > 0) {
            return "水位超保证";
        }
        if (pidTideWrz > 0) {
            return "水位超警";
        }
        return "水位总体平稳";
    }

    /** 「二是」的完整特征句：超历史站数 → 超保证 → 超警戒 → 平稳，逐级退化 */
    private String tideFeatureWord() {
        if (pidTideTotal <= 0) {
            return "潮（水）位";
        }
        if (pidTideHist > 0) {
            return "潮（水）位创新高，超警超历史站点多";
        }
        if (pidTideGr > 0) {
            return "潮（水）位超保证站点较多";
        }
        if (pidTideWrz > 0) {
            return "潮（水）位超警站点较多";
        }
        return "潮（水）位总体平稳";
    }

    /** 「上游来水量大 / 偏少 / 总体偏多 / 与常年相当」——看松浦大桥、黄渡与常年的方向 */
    private String inflowFeatureWord() {
        int dSong = chengOf(flowSeasonMap.get("63401120"), cnFlowSeason("63401120"));
        int dHd = chengOf(flowSeasonMap.get("63405100"), cnFlowSeason("63405100"));
        if (dSong > 0 && dHd > 0) {
            return "上游来水量大";
        }
        if (dSong < 0 && dHd < 0) {
            return "上游来水量偏少";
        }
        if (dSong > 0 || dHd > 0) {
            return "上游来水总体偏多";
        }
        if (dSong < 0 || dHd < 0) {
            return "上游来水总体偏少";
        }
        return "上游来水量与常年相当";
    }

    /** 偏差成数（四舍五入到整成）；任一值缺失返回 0 */
    private int chengOf(Double cur, Double cn) {
        if (cur == null || cn == null || cn == 0) {
            return 0;
        }
        return (int) Math.rint((cur - cn) / cn * 10);
    }

    // ---------------- 总体情况：数据句 ----------------

    /** 一是的数据句：全市均量、最大/最小区域、暴雨日、最大日雨量、最大 60min */
    private String buildRainDataText(RainSummary rs, Map<Integer, Map<String, Double>> monthSumMap,
            List<String[]> areaRainTable, Map<String, Double> changNianRain, String[] seasonMax60) {
        StringBuilder sb = new StringBuilder();
        sb.append("全市平均降水量").append(df.format(rs.cityAvg)).append("mm");
        if (rs.seasonCn != null && rs.seasonCn > 0) {
            sb.append("，比常年同期").append(compareCheng(rs.cityAvg, rs.seasonCn));
        }

        // 降水最大 / 最小区域
        if (areaRainTable != null && areaRainTable.size() > 1) {
            String[] maxRow = null, minRow = null;
            for (String[] row : areaRainTable) {
                if (row == null || row.length < 2 || "全市".equals(row[0]) || toDouble(row[1]) <= 0) {
                    continue;
                }
                if (maxRow == null || toDouble(row[1]) > toDouble(maxRow[1])) {
                    maxRow = row;
                }
                if (minRow == null || toDouble(row[1]) < toDouble(minRow[1])) {
                    minRow = row;
                }
            }
            if (maxRow != null) {
                sb.append("，降水最大为").append(maxRow[0]).append(maxRow[1]).append("mm");
            }
            if (minRow != null) {
                sb.append("，最小").append(minRow[0]).append(minRow[1]).append("mm");
            }
        }
        sb.append("。");

        // 某月为常年同期的 N 倍
        String maxMonthRatioDesc = buildMonthRatioDesc(monthSumMap, changNianRain);
        if (!maxMonthRatioDesc.isEmpty()) {
            sb.append(maxMonthRatioDesc).append("，");
        } else {
            sb.append("汛期");
        }

        // 暴雨日 / 大暴雨日 / 特大暴雨日（0 天的等级不写，客户 2026-11-19 要求）
        sb.append(joinRainLevels("", "、", "未出现暴雨。",
                "特大暴雨日", rs.tbao, "大暴雨日", rs.da, "暴雨日", rs.bao));

        // 单站最大日雨量
        if (rs.maxDay != null) {
            sb.append("单站最大日雨量").append(df.format(rs.maxDay.getValue())).append("mm（")
                    .append(formatMonthDay(rs.maxDay.getKey())).append("）");
        }
        // 最大 60min 降水量
        if (seasonMax60 != null && seasonMax60[1] != null && !seasonMax60[1].isEmpty()) {
            if (rs.maxDay != null) {
                sb.append("，");
            }
            sb.append("最大60min降水量").append(seasonMax60[1]).append("mm（")
                    .append(format60MinWindow(seasonMax60[2])).append("）");
        }
        sb.append("。");
        return sb.toString();
    }

    /** 二是的数据句：45 个防汛代表站超历史/超保证/超警戒站数 + 几个代表站 */
    private String buildZtTideData() {
        return buildTideCountSentence() + buildTideStationFacts(false);
    }

    /** 「全市 N 个防汛代表站中 A 站超历史最高水位，B 站超保证水位，C 站超警戒水位。」 */
    private String buildTideCountSentence() {
        if (pidTideTotal <= 0) {
            return "";
        }
        return "全市" + pidTideTotal + "个防汛代表站中"
                + pidTideHist + "站超历史最高水位，"
                + pidTideGr + "站超保证水位，"
                + pidTideWrz + "站超警戒水位。";
    }

    /** 代表站最高（潮）位句子；bayWarnCounts=true 时杭州湾两站也带超警次数 */
    private String buildTideStationFacts(boolean bayWarnCounts) {
        StringBuilder sb = new StringBuilder();
        TideTjPojo bxj = tideSeasonMap.get("63405150");
        TideTjPojo msd = tideSeasonMap.get("63401100");
        if (bxj != null && bxj.getMAXZ() != null) {
            sb.append("苏州河北新泾站最高水位").append(f2(bxj.getMAXZ())).append("m");
            appendPreSeasonHist(sb, bxj);
            sb.append("；");
        }
        if (msd != null && msd.getMAXZ() != null) {
            sb.append("黄浦江上游代表站米市渡最高潮位").append(f2(msd.getMAXZ())).append("m");
            appendPreSeasonHist(sb, msd);
            sb.append("。");
        }

        TideTjPojo lcg = tideSeasonMap.get("63405800");
        TideTjPojo jsz = tideSeasonMap.get("63405900");
        if (lcg != null && jsz != null && lcg.getMAXZ() != null && jsz.getMAXZ() != null) {
            sb.append("杭州湾芦潮港站、金山嘴站最高潮位分别为")
                    .append(f2(lcg.getMAXZ())).append("m、").append(f2(jsz.getMAXZ())).append("m");
            if (bayWarnCounts) {
                appendWarnCounts(sb, lcg, jsz);
            }
            sb.append("。");
        }

        TideTjPojo wsk = tideSeasonMap.get("63401750");
        TideTjPojo hpg = tideSeasonMap.get("63401500");
        if (wsk != null && hpg != null && wsk.getMAXZ() != null && hpg.getMAXZ() != null) {
            sb.append("黄浦江干流吴淞口、黄浦公园最高潮位分别是")
                    .append(f2(wsk.getMAXZ())).append("m、").append(f2(hpg.getMAXZ())).append("m");
            appendWarnCounts(sb, wsk, hpg);
            sb.append("。");
        }
        return sb.toString();
    }

    private void appendWarnCounts(StringBuilder sb, TideTjPojo a, TideTjPojo b) {
        if (a.getWRZCS() != null && b.getWRZCS() != null) {
            sb.append("，分别超警").append(a.getWRZCS()).append("次、").append(b.getWRZCS()).append("次");
        }
    }

    /**
     * 超历史幅度按最新历史最高水位 IVHZ 判定（与表2「超历史幅度」列同一口径）。
     * IVHZ 已含本汛期刷新值，本年破纪录的站 MAXZ == IVHZ、幅度为 0，此时不再输出幅度；
     * 站库里没有 IVHZ 的就不算超历史，不用 OBHTZ 顶替（用户拍板「没有就是没有」）。
     */
    private void appendPreSeasonHist(StringBuilder sb, TideTjPojo p) {
        if (p == null || p.getMAXZ() == null || p.getIVHZ() == null) {
            return;
        }
        if (p.getMAXZ() > p.getIVHZ()) {
            sb.append("，超历史").append(f2(p.getMAXZ() - p.getIVHZ())).append("m");
        }
    }

    /** 四是的数据句：松浦大桥、黄渡汛期平均流量与常年比较 */
    private String buildZtInflowData() {
        StringBuilder sb = new StringBuilder();
        appendInflowClause(sb, "黄浦江干流松浦大桥站", "63401120");
        appendInflowClause(sb, "苏州河黄渡站", "63405100");
        if (sb.length() > 0) {
            sb.append("。");
        }
        return sb.toString();
    }

    private void appendInflowClause(StringBuilder sb, String label, String stcd) {
        Double q = flowSeasonMap.get(stcd);
        Double cn = cnFlowSeason(stcd);
        if (q == null) {
            return;
        }
        if (sb.length() > 0) {
            sb.append("；");
        }
        sb.append(label).append("平均流量").append(fq(q)).append("m³/s");
        if (cn != null && cn > 0) {
            sb.append("，比常年同期").append(compareCheng(q, cn));
        }
    }

    /** 「8月降水为常年同期的2倍」：取各月比值最大且 &gt;= 1.5 的月份 */
    private String buildMonthRatioDesc(Map<Integer, Map<String, Double>> monthSumMap,
            Map<String, Double> changNianRain) {
        int bestMonth = -1;
        double bestRatio = 1.4;
        for (int m : MONTHS) {
            Double cn = changNianRain.get(m + "月");
            if (cn == null || cn <= 0) {
                continue;
            }
            double ratio = avgOf(monthSumMap.get(m)) / cn;
            if (ratio > bestRatio) {
                bestRatio = ratio;
                bestMonth = m;
            }
        }
        if (bestMonth < 0) {
            return "";
        }
        return bestMonth + "月降水为常年同期的" + df.format(Math.round(bestRatio * 10) / 10.0) + "倍";
    }

    /**
     * 最大60min窗口的显示："yyyy-MM-dd HH:mm:ss" → "M月D日HH:mm-HH:mm"。
     *
     * <p>60min 是按 <b>5 分钟实测数据滑动累计</b>求的（窗口 = 起始点及其后 11 个 5 分钟值，共 12 点）。
     * 注意 {@code ST_PPTN_R.TM} 是 5 分钟时段的<b>截止时刻</b>，所以文字里的起始时间要往前推 5 分钟：
     * 窗口实为 [起始点 TM - 5min, 起始点 TM + 55min]，例如 TM 序列 14:00…14:55 显示为
     * "7月19日13:55-14:55"。
     */
    private String format60MinWindow(String startTime) {
        if (startTime == null || startTime.length() < 16) {
            return startTime != null ? startTime : "";
        }
        try {
            SimpleDateFormat in = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            Date tm = in.parse(startTime.length() >= 19 ? startTime : startTime + ":00");
            // TM 是时段截止时刻：第一段实际从 TM-5min 开始，最后一段截止于 TM+55min
            Date begin = new Date(tm.getTime() - 5 * 60 * 1000L);
            Date end = new Date(tm.getTime() + 55 * 60 * 1000L);
            SimpleDateFormat md = new SimpleDateFormat("M月d日");
            SimpleDateFormat hm = new SimpleDateFormat("HH:mm");
            return md.format(begin) + hm.format(begin) + "-" + hm.format(end);
        } catch (Exception e) {
            return startTime;
        }
    }

    /** 「多四成 / 少三成 / 基本持平」（成数 = round(|偏差|/常年×10)，|成数|&lt;=1 为基本持平） */
    private String compareCheng(double current, double avg) {
        if (avg <= 0) {
            return "";
        }
        double bili = (current - avg) / avg * 10;
        int z = (int) Math.rint(bili);
        if (Math.abs(z) <= 1) {
            return "基本持平";
        }
        return (bili < 0 ? "少" : "多") + numToChinese(Math.abs(z)) + "成";
    }

    /** 整数转中文数字（用于「成」），超过 99 回退阿拉伯数字 */
    private String numToChinese(int n) {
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
        return (shi == 1 ? "" : digits[shi]) + "十" + (ge == 0 ? "" : digits[ge]);
    }

    // ===================== 二、潮（水）位 =====================

    private void buildTideSection(ReportData data, LocalDate startDate, LocalDate endDate) {
        seasonStime = startDate + " 00:00:00";
        seasonEtime = endDate + " 23:59:59";
        List<String> allStcds = new ArrayList<>();
        for (List<TideStationDef> list : Arrays.asList(TS_MAIN, TS_UP_MONTH, TS_SLP)) {
            for (TideStationDef d : list) {
                if (!allStcds.contains(d.stcd)) {
                    allStcds.add(d.stcd);
                }
            }
        }

        // 内河站最高/最低水位取整编日极值，避免过程数据跳变与整编成果对不上
        tideSeasonMap = indexTide(tideTjServer.selectTideTjByStcds(allStcds,
                startDate + " 00:00:00", endDate + " 23:59:59", true));
        loadPidTideStats(startDate, endDate);
        loadCnMaps(allStcds);
        tideMonthMap.clear();
        int year = startDate.getYear();
        for (int month : MONTHS) {
            LocalDate from = LocalDate.of(year, month, 1);
            LocalDate to = from.withDayOfMonth(from.lengthOfMonth());
            tideMonthMap.put(month, indexTide(tideTjServer.selectTideTjByStcds(allStcds,
                    from + " 00:00:00", to + " 23:59:59", true)));
        }

        tideRows21 = buildTide21Rows();
        tideRows22 = buildTideMonthRows(TS_MAIN);
        tideRows23 = buildTide23Rows();
        tideRows24 = buildTideMonthRows(TS_UP_MONTH);
        tideRows25 = buildTide25Rows();
        tideRows26 = buildTideMonthRows(TS_SLP);

        data.addPlaceholder("XQKB_SW_ZONG1", buildTideZong1());
        data.addPlaceholder("XQKB_SW_ZONG2", buildTideZong2());
        data.addPlaceholder("XQKB_SW_GL1", buildTideGl1());
        data.addPlaceholder("XQKB_SW_GL2", buildTideGl2());
        data.addPlaceholder("XQKB_SW_UP1", buildTideUp1());
        data.addPlaceholder("XQKB_SW_UP2", buildTideUp2());
        data.addPlaceholder("XQKB_SW_UP3", buildTideUp3());
        data.addPlaceholder("XQKB_SW_SLP", buildTideSlp());
    }

    private Map<String, TideTjPojo> indexTide(List<TideTjPojo> list) {
        Map<String, TideTjPojo> map = new HashMap<>();
        if (list != null) {
            for (TideTjPojo p : list) {
                if (p.getSTCD() != null) {
                    map.put(p.getSTCD(), p);
                }
            }
        }
        return map;
    }

    /**
     * 潮（水）位防汛代表站（PID {@link #PID_TIDE_REPRESENT}，约 45 站）超历史/超保证/超警戒站数。
     *
     * <p>超历史按 {@code IVHZ}（最新历史最高水位，已含本汛期刷新值）判定，与表2「超历史幅度」列同一口径。
     * 本年破纪录的站其 IVHZ 已刷新为 MAXZ，因此用 {@code >=} 判定，才能统计到「本站刷新历史」；
     * 站库里没有 IVHZ 的不计入，不回退 OBHTZ。
     */
    private void loadPidTideStats(LocalDate startDate, LocalDate endDate) {
        pidTideTotal = 0;
        pidTideHist = 0;
        pidTideGr = 0;
        pidTideWrz = 0;
        try {
            Set<String> stcds = new LinkedHashSet<>();
            List<ST_STBPRP_B_QUPojo> quList = quData.selectList("", "", null, PID_TIDE_REPRESENT, null);
            if (quList != null) {
                for (ST_STBPRP_B_QUPojo q : quList) {
                    String stcd = q.getSTCD();
                    if (stcd != null && !stcd.isEmpty()) {
                        stcds.add(stcd);
                    }
                }
            }
            if (stcds.isEmpty()) {
                return;
            }
            pidTideTotal = stcds.size();
            List<TideTjPojo> list = tideTjServer.selectTideTjByStcds(new ArrayList<>(stcds),
                    startDate + " 00:00:00", endDate + " 23:59:59", true);
            if (list == null) {
                return;
            }
            for (TideTjPojo p : list) {
                if (p.getMAXZ() == null) {
                    continue;
                }
                Double hist = p.getIVHZ();
                if (hist != null && p.getMAXZ() >= hist) {
                    pidTideHist++;
                }
                if (p.getGRZ() != null && p.getGRZ() > 0 && p.getMAXZ() > p.getGRZ()) {
                    pidTideGr++;
                }
                if (p.getWRZ() != null && p.getWRZ() > 0 && p.getMAXZ() > p.getWRZ()) {
                    pidTideWrz++;
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /** 多年平均高潮位/最高潮位（ST_MONTHAVG_R，月报同口径） */
    private void loadCnMaps(List<String> stcds) {
        cnHighMap.clear();
        cnMaxMap.clear();
        Set<String> set = new HashSet<>(stcds);
        List<ST_MONTHAVG_RPojo> list = monthavgRData.selectList(null, null, null);
        if (list == null) {
            return;
        }
        for (ST_MONTHAVG_RPojo p : list) {
            if (p.getSTCD() == null || p.getMONTH() == null || p.getAVGZ() == null
                    || !set.contains(p.getSTCD())) {
                continue;
            }
            if (TYPE_AVG_HIGH.equals(p.getTYPE())) {
                cnHighMap.computeIfAbsent(p.getSTCD(), k -> new HashMap<>()).put(p.getMONTH(), p.getAVGZ());
            } else if (TYPE_AVG_MAX.equals(p.getTYPE())) {
                cnMaxMap.computeIfAbsent(p.getSTCD(), k -> new HashMap<>()).put(p.getMONTH(), p.getAVGZ());
            }
        }
    }

    // ---------------- 表格行数据 ----------------

    /** 表2-1：汛期干流及沿江沿海（7 列：最高/时间/平均高潮位/多年平均/警戒/超警幅度/超警次数） */
    private List<String[]> buildTide21Rows() {
        List<String[]> rows = new ArrayList<>();
        for (TideStationDef d : TS_MAIN) {
            TideTjPojo p = tideSeasonMap.get(d.stcd);
            rows.add(new String[] {
                    f2(p == null ? null : p.getMAXZ()),
                    fmtTideTime(p == null ? null : p.getMAXZTM()),
                    f2(avgHigh(p)),
                    f2(cnSeasonHigh(d.stcd)),
                    f2(p == null ? null : p.getWRZ()),
                    exceedDesc(p),
                    countDesc(p == null ? null : p.getWRZCS())
            });
        }
        return rows;
    }

    /** 表2-3：汛期上游及苏州河（8 列：最高/时间/平均/警戒/超警幅度/平超次数/历史最高/超历史幅度） */
    private List<String[]> buildTide23Rows() {
        List<String[]> rows = new ArrayList<>();
        for (TideStationDef d : TS_UP) {
            TideTjPojo p = tideSeasonMap.get(d.stcd);
            String[] row = buildTideSeasonRow(p);
            row[5] = countDesc(p == null ? null : p.getWRZCS());
            rows.add(row);
        }
        return rows;
    }

    /** 表2-5：汛期各水利片（8 列：最高/时间/平均/警戒/超警幅度/平超天数/历史最高/超历史幅度） */
    private List<String[]> buildTide25Rows() {
        List<String[]> rows = new ArrayList<>();
        for (TideStationDef d : TS_SLP) {
            TideTjPojo p = tideSeasonMap.get(d.stcd);
            String[] row = buildTideSeasonRow(p);
            row[5] = countDesc(p == null ? null : p.getWRZTS());
            rows.add(row);
        }
        return rows;
    }

    private String[] buildTideSeasonRow(TideTjPojo p) {
        String[] row = new String[] {
                f2(p == null ? null : p.getMAXZ()),
                fmtTideTime(p == null ? null : p.getMAXZTM()),
                f2(avgHigh(p)),
                f2(p == null ? null : p.getWRZ()),
                exceedDesc(p),
                null,
                obhtzDesc(p),
                obhtzDiffDesc(p)
        };
        // 次数列：表2-3 用「平超警戒次数」WRZCS，表2-5 用「平超天数」WRZTS，由调用方填
        return row;
    }

    /** 表2-2/2-4/2-6：各站 6~9 月的「最高 / 平均」8 列 */
    private List<String[]> buildTideMonthRows(List<TideStationDef> defs) {
        List<String[]> rows = new ArrayList<>();
        for (TideStationDef d : defs) {
            String[] row = new String[8];
            int idx = 0;
            for (int month : MONTHS) {
                TideTjPojo p = tideMonthMap.getOrDefault(month, Collections.emptyMap()).get(d.stcd);
                row[idx++] = f2(p == null ? null : p.getMAXZ());
                row[idx++] = f2(avgHigh(p));
            }
            rows.add(row);
        }
        return rows;
    }

    // ---------------- 数值/时间格式化 ----------------

    private String f2(Double v) {
        return v == null ? "/" : df2.format(v);
    }

    private Double avgHigh(TideTjPojo p) {
        if (p == null) {
            return null;
        }
        return p.getAVGHZ() != null ? p.getAVGHZ() : p.getAVGZ();
    }

    private String exceedDesc(TideTjPojo p) {
        if (p == null || p.getMAXZ() == null || p.getWRZ() == null) {
            return "/";
        }
        double fd = p.getMAXZ() - p.getWRZ();
        return fd > 0 ? f2(fd) : "/";
    }

    /**
     * 报告口径的「历史最高」：直接取 ST_RVFCCH_B.IVHZ（历史最高水位）。
     * 注意：IVHZ 已含本汛期的刷新记录，本年破纪录的站其 IVHZ 等于本汛期最高值，
     * 因此这些站的「超历史幅度」为「/」。如需改为「刷新前的记录（OBHTZ）」口径，
     * 把下面 USE_PRESEASON_HIST 改为 true 即可。
     */
    private static final boolean USE_PRESEASON_HIST = false;

    private Double histMax(TideTjPojo p) {
        if (p == null) {
            return null;
        }
        Double ob = p.getOBHTZ();
        Double iv = p.getIVHZ();
        if (iv == null) {
            return ob;
        }
        if (!USE_PRESEASON_HIST) {
            return iv;
        }
        String ivTm = p.getIVHZTM();
        boolean ivThisSeason = ivTm != null && seasonStime != null && seasonEtime != null
                && ivTm.compareTo(seasonStime) >= 0 && ivTm.compareTo(seasonEtime) <= 0;
        if (ivThisSeason) {
            return ob != null ? ob : iv;
        }
        return ob == null || iv > ob ? iv : ob;
    }

    private String obhtzDesc(TideTjPojo p) {
        Double h = histMax(p);
        return h == null ? "/" : f2(h);
    }

    private String obhtzDiffDesc(TideTjPojo p) {
        Double h = histMax(p);
        if (p == null || p.getMAXZ() == null || h == null) {
            return "/";
        }
        return p.getMAXZ() > h ? f2(p.getMAXZ() - h) : "/";
    }

    private String countDesc(Integer v) {
        return v == null ? "0" : String.valueOf(v);
    }

    /** 2026-08-13 01:00:00 → 2026/8/13 1:00（客户成品风格） */
    private String fmtTideTime(String tm) {
        if (tm == null || tm.length() < 16) {
            return tm == null ? "/" : tm;
        }
        try {
            String s = tm.replace('/', '-');
            return Integer.parseInt(s.substring(0, 4)) + "/"
                    + Integer.parseInt(s.substring(5, 7)) + "/"
                    + Integer.parseInt(s.substring(8, 10)) + " "
                    + Integer.parseInt(s.substring(11, 13)) + ":"
                    + s.substring(14, 16);
        } catch (Exception e) {
            return tm;
        }
    }

    // ---------------- 常年同期比较 ----------------

    private Double cnSeasonHigh(String stcd) {
        Map<Integer, Double> m = cnHighMap.get(stcd);
        if (m == null) {
            return null;
        }
        double sum = 0;
        int n = 0;
        for (int month : MONTHS) {
            Double v = m.get(month);
            if (v != null) {
                sum += v;
                n++;
            }
        }
        return n == 0 ? null : sum / n;
    }

    private Double cnMonthHigh(String stcd, int month) {
        Map<Integer, Double> m = cnHighMap.get(stcd);
        return m == null ? null : m.get(month);
    }

    private Double seasonDiff(String stcd) {
        return diffOf(avgHigh(tideSeasonMap.get(stcd)), cnSeasonHigh(stcd));
    }

    private Double monthDiff(String stcd, int month) {
        TideTjPojo p = tideMonthMap.getOrDefault(month, Collections.emptyMap()).get(stcd);
        return diffOf(avgHigh(p), cnMonthHigh(stcd, month));
    }

    private Double diffOf(Double cur, Double cn) {
        return (cur == null || cn == null) ? null : cur - cn;
    }

    private List<Double> seasonDiffs(List<TideStationDef> defs) {
        List<Double> list = new ArrayList<>();
        for (TideStationDef d : defs) {
            list.add(seasonDiff(d.stcd));
        }
        return list;
    }

    private List<Double> monthDiffs(List<TideStationDef> defs, int month) {
        List<Double> list = new ArrayList<>();
        for (TideStationDef d : defs) {
            list.add(monthDiff(d.stcd, month));
        }
        return list;
    }

    /** 「比常年同期高0.09~0.11m」/「比常年同期低0.08~0.13m」/「与常年同期相当」 */
    private String rangeDesc(List<Double> diffs) {
        List<Double> valid = new ArrayList<>();
        boolean hasAny = false;
        if (diffs != null) {
            for (Double v : diffs) {
                if (v == null) {
                    continue;
                }
                hasAny = true;
                if (Math.abs(v) >= 0.05) {
                    valid.add(v);
                }
            }
        }
        if (!hasAny) {
            return "常年同期资料暂缺";
        }
        if (valid.isEmpty()) {
            return "与常年同期相当";
        }
        boolean allHigh = true;
        boolean allLow = true;
        double min = Double.MAX_VALUE;
        double max = -Double.MAX_VALUE;
        for (double v : valid) {
            if (v < 0) {
                allHigh = false;
            } else {
                allLow = false;
            }
            min = Math.min(min, v);
            max = Math.max(max, v);
        }
        if (allHigh) {
            return "比常年同期高" + rangeNum(min, max);
        }
        if (allLow) {
            return "比常年同期低" + rangeNum(-max, -min);
        }
        return "与常年同期相比有高有低";
    }

    private String rangeNum(double lo, double hi) {
        String a = String.format("%.2f", lo);
        String b = String.format("%.2f", hi);
        return Math.abs(hi - lo) < 0.005 ? a + "m" : a + "~" + b + "m";
    }

    /** 「黄浦江干流月平均高潮位6月、7月与常年同期相当，8月比常年同期高0.27m。」 */
    private String monthlyAreaText(String subject, List<TideStationDef> defs) {
        String[] desc = new String[MONTHS.length];
        for (int i = 0; i < MONTHS.length; i++) {
            desc[i] = rangeDesc(monthDiffs(defs, MONTHS[i]));
        }
        StringBuilder sb = new StringBuilder(subject);
        int i = 0;
        boolean first = true;
        while (i < MONTHS.length) {
            boolean same = "与常年同期相当".equals(desc[i]);
            int j = i;
            if (same) {
                while (j + 1 < MONTHS.length && "与常年同期相当".equals(desc[j + 1])) {
                    j++;
                }
            }
            if (!first) {
                sb.append("，");
            }
            List<String> months = new ArrayList<>();
            for (int k = i; k <= j; k++) {
                months.add(MONTHS[k] + "月");
            }
            sb.append(String.join("、", months)).append(desc[i]);
            first = false;
            i = j + 1;
        }
        sb.append("。");
        return sb.toString();
    }

    /** 按「片/区域」汇总平均差值（多站取平均） */
    private Map<String, Double> areaMonthDiffs(List<TideStationDef> defs, int month) {
        Map<String, List<Double>> acc = new LinkedHashMap<>();
        for (TideStationDef d : defs) {
            acc.computeIfAbsent(d.area, k -> new ArrayList<>());
        }
        for (TideStationDef d : defs) {
            Double v = monthDiff(d.stcd, month);
            if (v != null) {
                acc.get(d.area).add(v);
            }
        }
        Map<String, Double> out = new LinkedHashMap<>();
        for (Map.Entry<String, List<Double>> e : acc.entrySet()) {
            if (!e.getValue().isEmpty()) {
                out.put(e.getKey(), e.getValue().stream().mapToDouble(Double::doubleValue).average().orElse(0));
            }
        }
        return out;
    }

    private Map<String, Double> areaSeasonDiffs(List<TideStationDef> defs) {
        Map<String, List<Double>> acc = new LinkedHashMap<>();
        for (TideStationDef d : defs) {
            acc.computeIfAbsent(d.area, k -> new ArrayList<>());
        }
        for (TideStationDef d : defs) {
            Double v = seasonDiff(d.stcd);
            if (v != null) {
                acc.get(d.area).add(v);
            }
        }
        Map<String, Double> out = new LinkedHashMap<>();
        for (Map.Entry<String, List<Double>> e : acc.entrySet()) {
            if (!e.getValue().isEmpty()) {
                out.put(e.getKey(), e.getValue().stream().mapToDouble(Double::doubleValue).average().orElse(0));
            }
        }
        return out;
    }

    /** 「商榻片、…平均水位比常年偏高…」，其余片与常年相当 */
    private String areaRangeText(Map<String, Double> diffs, String subject, String tail) {
        List<String> highAreas = new ArrayList<>();
        List<String> lowAreas = new ArrayList<>();
        List<String> sameAreas = new ArrayList<>();
        List<Double> highVals = new ArrayList<>();
        List<Double> lowVals = new ArrayList<>();
        for (Map.Entry<String, Double> e : diffs.entrySet()) {
            double v = e.getValue();
            if (Math.abs(v) < 0.05) {
                sameAreas.add(e.getKey());
            } else if (v > 0) {
                highAreas.add(e.getKey());
                highVals.add(v);
            } else {
                lowAreas.add(e.getKey());
                lowVals.add(-v);
            }
        }
        List<String> clauses = new ArrayList<>();
        if (!highAreas.isEmpty()) {
            clauses.add(String.join("、", highAreas) + subject + "比常年同期高"
                    + rangeNum(Collections.min(highVals), Collections.max(highVals)));
        }
        if (!lowAreas.isEmpty()) {
            clauses.add(String.join("、", lowAreas) + subject + "比常年同期低"
                    + rangeNum(Collections.min(lowVals), Collections.max(lowVals)));
        }
        if (clauses.isEmpty()) {
            return "各片" + subject + "与常年同期相当。";
        }
        StringBuilder sb = new StringBuilder(String.join("，", clauses));
        if (!sameAreas.isEmpty()) {
            sb.append("，其余片").append(subject).append("与常年同期相当");
        }
        return sb.append(tail).toString();
    }

    /** 某月各片差异：「6月商榻片月平均水位比常年高0.10m」 */
    private String monthAreaClause(int month, Map<String, Double> diffs, String subject) {
        List<String> highAreas = new ArrayList<>();
        List<String> lowAreas = new ArrayList<>();
        List<Double> highVals = new ArrayList<>();
        List<Double> lowVals = new ArrayList<>();
        for (Map.Entry<String, Double> e : diffs.entrySet()) {
            double v = e.getValue();
            if (Math.abs(v) < 0.05) {
                continue;
            }
            if (v > 0) {
                highAreas.add(e.getKey());
                highVals.add(v);
            } else {
                lowAreas.add(e.getKey());
                lowVals.add(-v);
            }
        }
        StringBuilder sb = new StringBuilder(month + "月");
        List<String> clauses = new ArrayList<>();
        if (!highAreas.isEmpty()) {
            clauses.add(String.join("、", highAreas) + subject + "比常年同期高"
                    + rangeNum(Collections.min(highVals), Collections.max(highVals)));
        }
        if (!lowAreas.isEmpty()) {
            clauses.add(String.join("、", lowAreas) + subject + "比常年同期低"
                    + rangeNum(Collections.min(lowVals), Collections.max(lowVals)));
        }
        if (clauses.isEmpty()) {
            return sb.append("各片").append(subject).append("与常年同期相当").toString();
        }
        return sb.append(String.join("，", clauses)).toString();
    }

    // ---------------- 文字段落 ----------------

    private List<List<TideStationDef>> groupByArea(List<TideStationDef> defs) {
        Map<String, List<TideStationDef>> map = new LinkedHashMap<>();
        for (TideStationDef d : defs) {
            map.computeIfAbsent(d.area, k -> new ArrayList<>()).add(d);
        }
        return new ArrayList<>(map.values());
    }

    private String areaPrefix(String area) {
        if ("上游干流".equals(area)) {
            return "黄浦江上游干流";
        }
        if ("上游边界".equals(area)) {
            return "黄浦江上游边界";
        }
        if ("上游支流".equals(area)) {
            return "黄浦江上游支流";
        }
        return area;
    }

    /**
     * 一组站的一句话（不含句号）。
     * 「杭州湾芦潮港站、金山嘴站最高潮位分别为5.29m、6.01m，分别超警0.49m、0.61m，超警25次、27次」
     */
    private String tideStationSentence(List<TideStationDef> grp, boolean isLevel, boolean includeCount) {
        String lv = isLevel ? "水位" : "潮位";
        boolean one = grp.size() == 1;
        List<String> names = new ArrayList<>();
        List<String> maxVals = new ArrayList<>();
        List<String> fds = new ArrayList<>();
        List<String> counts = new ArrayList<>();
        List<String> obVals = new ArrayList<>();
        boolean hasFd = true;
        boolean hasCount = true;
        boolean hasOb = true;
        for (TideStationDef d : grp) {
            TideTjPojo p = tideSeasonMap.get(d.stcd);
            names.add(d.name + "站");
            maxVals.add(p == null || p.getMAXZ() == null ? "/" : f2(p.getMAXZ()) + "m");
            if (p == null || p.getMAXZ() == null || p.getWRZ() == null || p.getMAXZ() - p.getWRZ() <= 0) {
                hasFd = false;
            } else {
                fds.add(f2(p.getMAXZ() - p.getWRZ()) + "m");
            }
            if (p == null || p.getWRZCS() == null) {
                hasCount = false;
            } else {
                counts.add(String.valueOf(p.getWRZCS()));
            }
            Double h = histMax(p);
            if (p == null || p.getMAXZ() == null || h == null || p.getMAXZ() <= h) {
                hasOb = false;
            } else {
                obVals.add(f2(p.getMAXZ() - h) + "m");
            }
        }
        StringBuilder sb = new StringBuilder(areaPrefix(grp.get(0).area))
                .append(String.join("、", names))
                .append("最高").append(lv);
        if (one) {
            sb.append(maxVals.get(0));
        } else {
            sb.append("分别为").append(String.join("、", maxVals));
        }
        if (hasFd && fds.size() == grp.size()) {
            sb.append(one ? "，超警" : "，分别超警").append(String.join("、", fds));
        }
        if (includeCount && hasCount) {
            sb.append("，超警").append(String.join("次、", counts)).append("次");
        }
        if (hasOb && obVals.size() == grp.size()) {
            sb.append("，超历史").append(String.join("、", obVals));
        }
        return sb.toString();
    }

    private int countHistoric(List<TideStationDef> defs) {
        int n = 0;
        for (TideStationDef d : defs) {
            TideTjPojo p = tideSeasonMap.get(d.stcd);
            Double h = histMax(p);
            if (p != null && p.getMAXZ() != null && h != null && p.getMAXZ() > h) {
                n++;
            }
        }
        return n;
    }

    private int countWithData(List<TideStationDef> defs) {
        int n = 0;
        for (TideStationDef d : defs) {
            TideTjPojo p = tideSeasonMap.get(d.stcd);
            if (p != null && p.getMAXZ() != null) {
                n++;
            }
        }
        return n;
    }

    /** 二、潮（水）位 总述第一段 */
    private String buildTideZong1() {
        TideTjPojo msd = tideSeasonMap.get("63401100");
        TideTjPojo bxj = tideSeasonMap.get("63405150");
        int hist = countHistoric(TS_MAIN) + countHistoric(TS_UP) + countHistoric(TS_SLP);
        StringBuilder sb = new StringBuilder("");
        if (msd != null && msd.getMAXZ() != null) {
            sb.append("黄浦江上游代表站米市渡站最高潮位").append(f2(msd.getMAXZ())).append("m");
            if (msd.getWRZ() != null && msd.getMAXZ() > msd.getWRZ()) {
                sb.append("，超警").append(f2(msd.getMAXZ() - msd.getWRZ())).append("m");
            }
            Double msdHist = histMax(msd);
            if (msdHist != null && msd.getMAXZ() > msdHist) {
                sb.append("，超历史").append(f2(msd.getMAXZ() - msdHist)).append("m");
            }
            sb.append("。");
        }
        if (bxj != null && bxj.getMAXZ() != null) {
            sb.append("苏州河北新泾站最高水位").append(f2(bxj.getMAXZ())).append("m");
            if (bxj.getWRZ() != null && bxj.getMAXZ() > bxj.getWRZ()) {
                sb.append("，超警").append(f2(bxj.getMAXZ() - bxj.getWRZ())).append("m");
            }
            Double bxjHist = histMax(bxj);
            if (bxjHist != null && bxj.getMAXZ() > bxjHist) {
                sb.append("，超历史").append(f2(bxj.getMAXZ() - bxjHist)).append("m");
            }
            sb.append("。");
        }
        if (hist > 0) {
            sb.append("全市").append(hist).append("个代表站最高潮位（水位）超历史。");
        }
        return sb.toString();
    }

    /** 二、潮（水）位 总述第二段（常年同期比较） */
    private String buildTideZong2() {
        List<TideStationDef> upOnly = new ArrayList<>();
        List<TideStationDef> szOnly = new ArrayList<>();
        List<TideStationDef> mainJn = new ArrayList<>();
        List<TideStationDef> hzw = new ArrayList<>();
        for (TideStationDef d : TS_UP) {
            if ("苏州河".equals(d.area)) {
                szOnly.add(d);
            } else {
                upOnly.add(d);
            }
        }
        for (TideStationDef d : TS_MAIN) {
            if ("杭州湾".equals(d.area)) {
                hzw.add(d);
            } else {
                mainJn.add(d);
            }
        }
        StringBuilder sb = new StringBuilder();
        sb.append("黄浦江上游汛期平均高潮位").append(rangeDesc(seasonDiffs(upOnly)))
                .append("，苏州河汛期平均高潮位").append(rangeDesc(seasonDiffs(szOnly))).append("。");
        sb.append("黄浦江干流及长江口汛期平均高潮位").append(rangeDesc(seasonDiffs(mainJn)))
                .append("，杭州湾").append(rangeDesc(seasonDiffs(hzw))).append("。");
        sb.append("水利片").append(areaRangeText(areaSeasonDiffs(TS_SLP), "汛期平均水位", "。"));
        return sb.toString();
    }

    /** （一）黄浦江干流及沿江沿海 极端值段 */
    private String buildTideGl1() {
        List<String> parts = new ArrayList<>();
        for (List<TideStationDef> grp : groupByArea(TS_MAIN)) {
            parts.add(tideStationSentence(grp, false, true));
        }
        return String.join("；", parts) + "。";
    }

    /** （一）黄浦江干流及沿江沿海 常年比较段 */
    private String buildTideGl2() {
        List<TideStationDef> mainJn = new ArrayList<>();
        List<TideStationDef> hzw = new ArrayList<>();
        for (TideStationDef d : TS_MAIN) {
            if ("杭州湾".equals(d.area)) {
                hzw.add(d);
            } else {
                mainJn.add(d);
            }
        }
        StringBuilder sb = new StringBuilder();
        sb.append("黄浦江干流及长江口平均高潮位").append(rangeDesc(seasonDiffs(mainJn)))
                .append("，杭州湾").append(rangeDesc(seasonDiffs(hzw))).append("。");
        sb.append(monthlyAreaText("黄浦江干流月平均高潮位", mainJn));
        sb.append(monthlyAreaText("杭州湾月平均高潮位", hzw));
        sb.append("见表2-1、2-2。");
        return sb.toString();
    }

    /** （二）黄浦江上游及苏州河 总述段 */
    private String buildTideUp1() {
        List<TideStationDef> upOnly = new ArrayList<>();
        for (TideStationDef d : TS_UP) {
            if (!"苏州河".equals(d.area)) {
                upOnly.add(d);
            }
        }
        TideTjPojo msd = tideSeasonMap.get("63401100");
        TideTjPojo bxj = tideSeasonMap.get("63405150");
        StringBuilder sb = new StringBuilder("黄浦江上游及苏州河最高潮位         。");
        int upHist = countHistoric(upOnly);
        if (upHist == countWithData(upOnly) && upHist > 0) {
            sb.append("黄浦江上游全线超历史，");
        } else if (upHist > 0) {
            sb.append("黄浦江上游有").append(upHist).append("个代表站超历史，");
        }
        if (msd != null && msd.getMAXZ() != null) {
            sb.append("米市渡站最高潮位").append(f2(msd.getMAXZ())).append("m");
            if (msd.getWRZ() != null && msd.getMAXZ() > msd.getWRZ()) {
                sb.append("，超警").append(f2(msd.getMAXZ() - msd.getWRZ())).append("m");
            }
            Double msdHist = histMax(msd);
            if (msdHist != null && msd.getMAXZ() > msdHist) {
                sb.append("，超历史").append(f2(msd.getMAXZ() - msdHist)).append("m");
            }
            sb.append("。");
        }
        if (bxj != null && bxj.getMAXZ() != null) {
            sb.append("苏州河北新泾站最高水位").append(f2(bxj.getMAXZ())).append("m");
            if (bxj.getWRZ() != null && bxj.getMAXZ() > bxj.getWRZ()) {
                sb.append("，超警").append(f2(bxj.getMAXZ() - bxj.getWRZ())).append("m");
            }
            Double bxjHist = histMax(bxj);
            if (bxjHist != null && bxj.getMAXZ() > bxjHist) {
                sb.append("，超历史").append(f2(bxj.getMAXZ() - bxjHist)).append("m");
            }
            sb.append("。");
        }
        return sb.toString();
    }

    /** （二）黄浦江上游及苏州河 分站段 */
    private String buildTideUp2() {
        List<String> parts = new ArrayList<>();
        for (List<TideStationDef> grp : groupByArea(TS_UP)) {
            parts.add(tideStationSentence(grp, false, false));
        }
        return String.join("；", parts) + "。";
    }

    /** （二）黄浦江上游及苏州河 常年比较段 */
    private String buildTideUp3() {
        List<TideStationDef> upOnly = new ArrayList<>();
        List<TideStationDef> szOnly = new ArrayList<>();
        for (TideStationDef d : TS_UP) {
            if ("苏州河".equals(d.area)) {
                szOnly.add(d);
            } else {
                upOnly.add(d);
            }
        }
        StringBuilder sb = new StringBuilder();
        sb.append("黄浦江上游平均高潮位").append(rangeDesc(seasonDiffs(upOnly)))
                .append("，苏州河汛期平均高潮位").append(rangeDesc(seasonDiffs(szOnly))).append("。");
        sb.append(monthlyAreaText("黄浦江上游月平均高潮位", upOnly));
        sb.append(monthlyAreaText("苏州河月平均高潮位", szOnly));
        sb.append("见表2-3、2-4。");
        return sb.toString();
    }

    /** （三）各水利片水位 */
    private String buildTideSlp() {
        List<String> noWrz = new ArrayList<>();
        List<String> histAreas = new ArrayList<>();
        List<String> noHistAreas = new ArrayList<>();
        for (List<TideStationDef> grp : groupByArea(TS_SLP)) {
            boolean anyWrz = false;
            boolean allHist = true;
            for (TideStationDef d : grp) {
                TideTjPojo p = tideSeasonMap.get(d.stcd);
                boolean over = p != null && p.getMAXZ() != null && p.getWRZ() != null && p.getMAXZ() > p.getWRZ();
                if (over) {
                    anyWrz = true;
                }
                Double histRef = histMax(p);
                boolean hist = p != null && p.getMAXZ() != null && histRef != null && p.getMAXZ() > histRef;
                if (!hist) {
                    allHist = false;
                }
            }
            String area = grp.get(0).area;
            if (!anyWrz) {
                noWrz.add(area);
            }
            if (allHist) {
                histAreas.add(area);
            } else {
                noHistAreas.add(area);
            }
        }
        StringBuilder sb = new StringBuilder("水利片汛期最高水位         。");
        if (noWrz.isEmpty()) {
            sb.append("水利片代表站均超警戒。");
        } else {
            sb.append("除").append(String.join("、", noWrz)).append("外，水利片代表站均超警戒。");
        }
        if (!histAreas.isEmpty()) {
            sb.append(String.join("、", histAreas)).append("代表站最高水位超历史");
            sb.append(noHistAreas.isEmpty() ? "。" : "，" + String.join("、", noHistAreas) + "未超历史。");
        } else if (!noHistAreas.isEmpty()) {
            sb.append("各片代表站最高水位均未超历史。");
        }
        sb.append("水利片").append(areaRangeText(areaSeasonDiffs(TS_SLP), "汛期平均水位", "。"));
        List<String> clauses = new ArrayList<>();
        for (int month : MONTHS) {
            clauses.add(monthAreaClause(month, areaMonthDiffs(TS_SLP, month), "月平均水位"));
        }
        sb.append(String.join("；", clauses)).append("。");
        sb.append("见表2-5、2-6。");
        return sb.toString();
    }

    // ===================== 三、流量 =====================

    /**
     * 流量章节：表3-1（8 站 × 6/7/8/9 月及汛期）、表3-2（三支流量及占比）、图3-1 和 4 段文字。
     *
     * <p>
     * 口径「日均流量再求月/汛期平均」：主源取整编日平均流量 ST_RVAV_R.AVQ（STTDRCD=1，
     * 数据量小），缺失的站/月（如夏字圩 6-7 月无整编日值）退回 ST_FLOW_R 的日平均；
     * 两者都剔除 |Q| ≥ 10000 的遥测异常值。
     */
    private void buildFlowSection(ReportData data, LocalDate startDate, LocalDate endDate) {
        List<String> stcds = FLOW_STATIONS.stream().map(d -> d.stcd).collect(Collectors.toList());
        int days = (int) (endDate.toEpochDay() - startDate.toEpochDay()) + 1;
        reportYear = startDate.getYear();
        String stime = startDate + " 00:00:00";
        String etime = endDate + " 23:59:59";

        // 主源：整编日平均流量 ST_RVAV_R（selectCompareList 已把 IDTM 减一天还原成数据当日）
        Map<String, List<ST_RVAV_RPojo>> rvavByStcd = new HashMap<>();
        try {
            List<ST_RVAV_RPojo> rvav = rvavRData.selectCompareList(stcds, "1", stime, etime);
            if (rvav != null) {
                for (ST_RVAV_RPojo p : rvav) {
                    if (p.getSTCD() != null && p.getIDTM() != null) {
                        rvavByStcd.computeIfAbsent(p.getSTCD(), k -> new ArrayList<>()).add(p);
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        // 备源：ST_FLOW_R 日平均（仅用于 ST_RVAV_R 缺整编日值的站/月）
        Map<String, List<ST_FLOW_RPojo>> flowByStcd = new HashMap<>();
        try {
            List<ST_FLOW_RPojo> daily = flowRData.selectDayAvgSane(stcds, stime, etime, MAX_SANE_Q);
            if (daily != null) {
                for (ST_FLOW_RPojo p : daily) {
                    if (p.getSTCD() != null && p.getTM() != null) {
                        flowByStcd.computeIfAbsent(p.getSTCD(), k -> new ArrayList<>()).add(p);
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        flowMonthMap.clear();
        flowSeasonMap.clear();
        for (FlowStationDef d : FLOW_STATIONS) {
            Map<Integer, List<Double>> monthDaily = new LinkedHashMap<>();
            List<Double> seasonDaily = new ArrayList<>();
            for (int m : MONTHS) {
                List<Double> vals = rvavDailyInMonth(rvavByStcd.get(d.stcd), m);
                if (vals.isEmpty()) {
                    vals = flowDailyInMonth(flowByStcd.get(d.stcd), m);
                }
                monthDaily.put(m, vals);
                seasonDaily.addAll(vals);
            }
            Map<Integer, Double> monthAvg = new LinkedHashMap<>();
            for (int m : MONTHS) {
                monthAvg.put(m, mean(monthDaily.get(m)));
            }
            flowMonthMap.put(d.stcd, monthAvg);
            flowSeasonMap.put(d.stcd, mean(seasonDaily));
        }

        loadCnFlow();
        loadLastYearFlow(stcds, startDate.getYear() - 1);

        // 表3-1
        flowRows31 = new ArrayList<>();
        for (FlowStationDef d : FLOW_STATIONS) {
            String[] row = new String[5];
            int idx = 0;
            for (int m : MONTHS) {
                row[idx++] = fq(flowMonthMap.get(d.stcd).get(m));
            }
            row[idx] = fq(flowSeasonMap.get(d.stcd));
            flowRows31.add(row);
        }

        // 表3-2：松浦大桥 / 夏字圩 / 三角渡 / 泖港（蒋古渡×2，近似）/ 三支合计
        flowRows32 = new ArrayList<>();
        for (int i = 0; i <= MONTHS.length; i++) {
            Integer month = i < MONTHS.length ? MONTHS[i] : null;
            Double qSong = flowOf("63401120", month);
            Double qXzx = flowOf("63402700", month);
            Double qSjd = flowOf("63402600", month);
            Double qJgd = flowOf("63402450", month);
            Double qMg = qJgd == null ? null : qJgd * 2;
            Double qSum = (qXzx == null || qSjd == null || qMg == null) ? null : qXzx + qSjd + qMg;
            flowRows32.add(new String[] {
                    fq(qSong),
                    fq(qXzx), flowPct(qXzx, qSong),
                    fq(qSjd), flowPct(qSjd, qSong),
                    fq(qMg), flowPct(qMg, qSong),
                    fq(qSum), flowPct(qSum, qSong) });
        }

        // 图3-1 流量对比图（8 站 × 6/7/8/9 月及汛期）
        Map<String, Map<String, Double>> chartData = new LinkedHashMap<>();
        for (FlowStationDef d : FLOW_STATIONS) {
            Map<String, Double> series = new LinkedHashMap<>();
            for (int m : MONTHS) {
                series.put(m + "月", flowMonthMap.get(d.stcd).get(m));
            }
            series.put("汛期", flowSeasonMap.get(d.stcd));
            chartData.put(d.name, series);
        }
        String chartPath = SqkbChartUtils.generateFlowCompareChart(chartData,
                templateFilePath + File.separator + getOutputDirName());
        if (chartPath != null) {
            data.addImage("XQKB_TU3_1", chartPath, "");
        }

        data.addPlaceholder("XQKB_LL_ZONG", buildFlowZong(days));
        data.addPlaceholder("XQKB_LL_UP1", buildFlowUp1(days));
        data.addPlaceholder("XQKB_LL_UP2", buildFlowUp2());
        data.addPlaceholder("XQKB_LL_BIAN1", buildFlowBian1(days));
        data.addPlaceholder("XQKB_LL_BIAN2", buildFlowBian2());
    }

    private Double flowOf(String stcd, Integer month) {
        if (month == null) {
            return flowSeasonMap.get(stcd);
        }
        Map<Integer, Double> m = flowMonthMap.get(stcd);
        return m == null ? null : m.get(month);
    }

    /** 某站某月的整编日平均流量（ST_RVAV_R.AVQ，坏值已在 |Q|&lt;10000 剔除） */
    private List<Double> rvavDailyInMonth(List<ST_RVAV_RPojo> rows, int month) {
        List<Double> vals = new ArrayList<>();
        if (rows == null) {
            return vals;
        }
        for (ST_RVAV_RPojo p : rows) {
            if (p.getIDTM() == null || p.getIDTM().length() < 7 || p.getAVQ() == null) {
                continue;
            }
            if (Math.abs(p.getAVQ()) >= MAX_SANE_Q) {
                continue;
            }
            if (Integer.parseInt(p.getIDTM().substring(5, 7)) == month) {
                vals.add(p.getAVQ());
            }
        }
        return vals;
    }

    /** 某站某月的 ST_FLOW_R 日平均流量（坏值已在 SQL 层用 |Q|&lt;10000 剔除） */
    private List<Double> flowDailyInMonth(List<ST_FLOW_RPojo> rows, int month) {
        List<Double> vals = new ArrayList<>();
        if (rows == null) {
            return vals;
        }
        for (ST_FLOW_RPojo p : rows) {
            if (p.getTM() == null || p.getTM().length() < 7 || p.getQ() == null) {
                continue;
            }
            if (Integer.parseInt(p.getTM().substring(5, 7)) == month) {
                vals.add(p.getQ());
            }
        }
        return vals;
    }

    private Double mean(List<Double> vals) {
        if (vals == null || vals.isEmpty()) {
            return null;
        }
        double sum = 0;
        for (double v : vals) {
            sum += v;
        }
        return sum / vals.size();
    }

    /** 流量格式：≥100 m3/s 取整数，否则保留 1 位小数（与客户成品一致） */
    private String fq(Double v) {
        if (v == null) {
            return "/";
        }
        return Math.abs(v) >= 100 ? String.valueOf(Math.round(v)) : df.format(v);
    }

    private String flowPct(Double v, Double base) {
        if (v == null || base == null || base == 0) {
            return "/";
        }
        return df.format(v / base * 100) + "%";
    }

    /** 折合水量（亿 m3）= 平均流量 × 天数 × 86400 / 1e8 */
    private Double flowWater(Double q, int days) {
        return q == null ? null : q * days * 86400 / 100000000.0;
    }

    /** 多年同期（汛期）平均流量：6~9 月「多年平均月均值流量」的平均 */
    private Double cnFlowSeason(String stcd) {
        Map<Integer, Double> m = cnFlowMap.get(stcd);
        if (m == null || m.isEmpty()) {
            return null;
        }
        double sum = 0;
        int cnt = 0;
        for (int month : MONTHS) {
            Double v = m.get(month);
            if (v != null) {
                sum += v;
                cnt++;
            }
        }
        return cnt == 0 ? null : sum / cnt;
    }

    private void loadCnFlow() {
        cnFlowMap.clear();
        List<ST_MONTHAVG_RPojo> list = null;
        try {
            list = monthavgRData.selectList(null, null, null);
        } catch (Exception e) {
            e.printStackTrace();
        }
        if (list == null) {
            return;
        }
        Set<String> stcdSet = FLOW_STATIONS.stream().map(d -> d.stcd).collect(Collectors.toSet());
        for (ST_MONTHAVG_RPojo p : list) {
            if (p.getSTCD() == null || p.getMONTH() == null || p.getAVGZ() == null
                    || !TYPE_AVG_FLOW.equals(p.getTYPE()) || !stcdSet.contains(p.getSTCD())) {
                continue;
            }
            cnFlowMap.computeIfAbsent(p.getSTCD(), k -> new HashMap<>()).put(p.getMONTH(), p.getAVGZ());
        }
    }

    /** 上一年汛期平均流量（ST_RVAV_R 整编日平均流量，ST_FLOW_R 只保留当年数据） */
    private void loadLastYearFlow(List<String> stcds, int lastYear) {
        lastYearFlowMap.clear();
        try {
            List<ST_RVAV_RPojo> list = rvavRData.selectListByStcdAndPeriodAndTime(stcds, "1",
                    lastYear + "-06-01 00:00:00", lastYear + "-09-30 23:59:59");
            Map<String, List<Double>> map = new HashMap<>();
            if (list != null) {
                for (ST_RVAV_RPojo p : list) {
                    if (p.getSTCD() == null || p.getAVQ() == null || Math.abs(p.getAVQ()) >= MAX_SANE_Q) {
                        continue;
                    }
                    map.computeIfAbsent(p.getSTCD(), k -> new ArrayList<>()).add(p.getAVQ());
                }
            }
            for (Map.Entry<String, List<Double>> e : map.entrySet()) {
                double sum = 0;
                for (double v : e.getValue()) {
                    sum += v;
                }
                lastYearFlowMap.put(e.getKey(), sum / e.getValue().size());
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /** 「比常年同期多 22.9%」/「比常年同期减少 20.4%」/「与常年同期基本持平」 */
    private String flowDevClause(Double cur, Double cn) {
        if (cur == null || cn == null || cn == 0) {
            return "";
        }
        double pct = (cur - cn) / cn * 100;
        if (Math.abs(pct) < 0.5) {
            return "与常年同期基本持平";
        }
        return "比常年同期" + (pct > 0 ? "多" : "减少") + df.format(Math.abs(pct)) + "%";
    }

    /** 「多 1.9%」/「少 8.3%」（月尺度，不带「比常年同期」前缀） */
    private String flowDevShort(Double cur, Double cn) {
        if (cur == null || cn == null || cn == 0) {
            return "/";
        }
        double pct = (cur - cn) / cn * 100;
        if (Math.abs(pct) < 0.5) {
            return "持平";
        }
        return (pct > 0 ? "多" : "少") + df.format(Math.abs(pct)) + "%";
    }

    private String buildFlowZong(int days) {
        Double qSong = flowSeasonMap.get("63401120");
        Double cnSong = cnFlowSeason("63401120");
        Double qHd = flowSeasonMap.get("63405100");
        Double cnHd = cnFlowSeason("63405100");
        StringBuilder sb = new StringBuilder();
        sb.append("黄浦江来水").append(qSong != null && cnSong != null && qSong >= cnSong ? "偏多" : "偏少").append("，");
        sb.append("黄浦江干流松浦大桥站汛期平均流量为").append(fq(qSong)).append("m3/s，");
        sb.append("折合水量").append(f2(flowWater(qSong, days))).append("亿m3");
        appendClause(sb, flowDevClause(qSong, cnSong));
        sb.append("，").append(monthlyFlowSentence()).append("。");
        sb.append("苏州河黄渡断面平均流量").append(fq(qHd)).append("m3/s，");
        sb.append("折合水量").append(f2(flowWater(qHd, days))).append("亿m3");
        appendClause(sb, flowDevClause(qHd, cnHd));
        sb.append("。见表3-1，图3-1。");
        return sb.toString();
    }

    private String buildFlowUp1(int days) {
        Double qSong = flowSeasonMap.get("63401120");
        Double cnSong = cnFlowSeason("63401120");
        StringBuilder sb = new StringBuilder();
        sb.append("黄浦江来水").append(qSong != null && cnSong != null && qSong >= cnSong ? "偏多" : "偏少").append("，");
        sb.append("黄浦江干流松浦大桥站平均流量为").append(fq(qSong)).append("m3/s，");
        sb.append("折合水量").append(f2(flowWater(qSong, days))).append("亿m3");
        appendClause(sb, flowDevClause(qSong, cnSong));
        Double last = lastYearFlowMap.get("63401120");
        if (qSong != null && last != null && last != 0) {
            double pct = (qSong - last) / last * 100;
            sb.append("，比").append(lastYearLabel()).append("年汛期")
                    .append(pct >= 0 ? "多" : "少").append(df.format(Math.abs(pct))).append("%")
                    .append("（").append(lastYearLabel()).append("为").append(fq(last)).append("m3/s）");
        }
        sb.append("。").append(monthlyFlowSentence());
        // 各月比常年
        List<String> devs = new ArrayList<>();
        for (int m : MONTHS) {
            devs.add(flowDevShort(flowOf("63401120", m), cnOf("63401120", m)));
        }
        sb.append("，分别比常年同期").append(String.join("、", devs)).append("。");
        return sb.toString();
    }

    private String buildFlowUp2() {
        Double qXzx = flowSeasonMap.get("63402700");
        Double qSjd = flowSeasonMap.get("63402600");
        Double qJgd = flowSeasonMap.get("63402450");
        Double qSong = flowSeasonMap.get("63401120");
        Double qMg = qJgd == null ? null : qJgd * 2;
        Double qSum = (qXzx == null || qSjd == null || qMg == null) ? null : qXzx + qSjd + qMg;
        StringBuilder sb = new StringBuilder();
        sb.append("夏字圩、三角渡、泖港（其中泖港流量采用蒋古渡流量两倍为近似值）三条支流的平均流量分别为")
                .append(fq(qXzx)).append("m3/s、").append(fq(qSjd)).append("m3/s、").append(fq(qMg))
                .append("m3/s，三支流流量总和为").append(fq(qSum)).append("m3/s，");
        if (qSum != null && qSong != null) {
            sb.append(qSum >= qSong ? "比干流松浦大桥流量略多" : "比干流松浦大桥流量略少");
        } else {
            sb.append("与干流松浦大桥流量大体相当");
        }
        sb.append("。见表3-2、图3-2。");
        return sb.toString();
    }

    private String buildFlowBian1(int days) {
        Double qHd = flowSeasonMap.get("63405100");
        Double cnHd = cnFlowSeason("63405100");
        StringBuilder sb = new StringBuilder();
        sb.append("苏州河上游黄渡站平均流量").append(fq(qHd)).append("m3/s，");
        sb.append("折合水量").append(f2(flowWater(qHd, days))).append("亿m3");
        appendClause(sb, flowDevClause(qHd, cnHd));
        sb.append("。");
        return sb.toString();
    }

    private String buildFlowBian2() {
        Double qXzx = flowSeasonMap.get("63402700");
        Double qSjd = flowSeasonMap.get("63402600");
        Double qLt = flowSeasonMap.get("63403190");
        Double qHz = flowSeasonMap.get("63402950");
        Double qDt = flowSeasonMap.get("63402910");
        Double qJgd = flowSeasonMap.get("63402450");
        StringBuilder sb = new StringBuilder();
        sb.append("黄浦江上游太浦河练塘站平均流量").append(fq(qLt)).append("m3/s，占斜塘夏字圩站净泄量的")
                .append(flowPct(qLt, qXzx)).append("。");
        sb.append("拦路港河祝站平均流量").append(fq(qHz)).append("m3/s，占斜塘夏字圩站净泄量的")
                .append(flowPct(qHz, qXzx)).append("。");
        sb.append("大蒸塘东团站平均流量").append(fq(qDt)).append("m3/s，占园泄泾三角渡站净泄量的")
                .append(flowPct(qDt, qSjd)).append("。");
        sb.append("胥浦塘蒋古渡站平均流量").append(fq(qJgd)).append("m3/s。（见图3-2）");
        return sb.toString();
    }

    /** 「，比常年同期多 22.9%」；无对比数据时不追加 */
    private void appendClause(StringBuilder sb, String clause) {
        if (clause != null && !clause.isEmpty()) {
            sb.append("，").append(clause);
        }
    }

    private String monthlyFlowSentence() {
        List<String> vals = new ArrayList<>();
        for (int m : MONTHS) {
            vals.add(fq(flowOf("63401120", m)) + "m3/s");
        }
        return "6~9月平均流量分别为" + String.join("、", vals);
    }

    private Double cnOf(String stcd, Integer month) {
        Map<Integer, Double> m = cnFlowMap.get(stcd);
        return m == null ? null : m.get(month);
    }

    private String lastYearLabel() {
        return String.valueOf(reportYear - 1);
    }

    @Override
    protected void fillTemplate(XWPFDocument doc, ReportData data) throws Exception {
        DocxReplaceUtil.replaceText(doc, data.getPlaceholders());

        // 图片占位符
        if (data.getImages() != null) {
            for (Map.Entry<String, ReportData.ImageInfo> e : data.getImages().entrySet()) {
                ReportData.ImageInfo img = e.getValue();
                DocxReplaceUtil.replaceImage(doc, e.getKey(), img.getPath(), img.getCaption());
            }
        }

        // 表1-1 各区雨量统计表（第 0 个表，覆盖现有数据行）
        if (data.getTableData() != null && !data.getTableData().isEmpty()) {
            fillTable1(doc, 0, data.getTableData());
        }

        // 表1-2~1-5 各月局部暴雨（第 1~4 个表，横向：字段做行、场次做列）
        if (data.getTable2Data() != null && !data.getTable2Data().isEmpty()) {
            fillTable2(doc, 1, data.getTable2Data());
        }
        if (data.getTable3Data() != null && !data.getTable3Data().isEmpty()) {
            fillTable2(doc, 2, data.getTable3Data());
        }
        if (data.getTable4Data() != null && !data.getTable4Data().isEmpty()) {
            fillTable2(doc, 3, data.getTable4Data());
        }
        if (data.getTable5Data() != null && !data.getTable5Data().isEmpty()) {
            fillTable2(doc, 4, data.getTable5Data());
        }

        // 二、潮（水）位 6 张表（只覆盖第 3 列起的数值，区域/站名保留模板）
        fillTideRows(doc, 5, 1, tideRows21); // 表2-1（表2-2 标题行嵌在同一 XWPF 表 R7）
        fillTideRows(doc, 5, 10, tideRows22); // 表2-2
        fillTideRows(doc, 6, 1, tideRows23); // 表2-3
        fillTideRows(doc, 7, 2, tideRows24); // 表2-4
        fillTideRows(doc, 8, 1, tideRows25); // 表2-5
        fillTideRows(doc, 9, 2, tideRows26); // 表2-6

        // 三、流量 2 张表（站名/时间列保留模板，只覆盖数值列）
        fillTableRows(doc, 10, 2, 1, flowRows31); // 表3-1
        fillTableRows(doc, 11, 2, 1, flowRows32); // 表3-2

        removeUnresolvedPlaceholders(doc);
        DocxReplaceUtil.disableAsianAutoSpace(doc);
        DocxReplaceUtil.forceHeaderFooterFont(doc, "宋体");
    }

    @Override
    public String buildFileName(ReportRequest params, int qihao, ReportData data) {
        String year = (params.getStime() != null && params.getStime().length() >= 4)
                ? params.getStime().substring(0, 4)
                : new SimpleDateFormat("yyyy").format(new Date());
        String timestamp = new SimpleDateFormat("yyyyMMddHHmmss").format(new Date());
        return year + "年汛期上海地区水雨情概况_" + timestamp + ".docx";
    }

    // ===================== 数据查询（复用月报/梅雨期报逻辑） =====================

    private List<String> getRainStcdList() {
        List<String> pidList = Arrays.asList(RAIN_PID.split(","));
        List<ST_STBPRP_B_QUPojo> quList = quData.queryList(null, null, null, pidList);
        return quList.stream()
                .map(ST_STBPRP_B_QUPojo::getSTCD)
                .filter(s -> s != null && !s.isEmpty())
                .collect(Collectors.toList());
    }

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
            result.dayStationRainMap = dayStationRainMap;
        } catch (Exception e) {
            e.printStackTrace();
        }
        return result;
    }

    // ===================== 表1-1 各区雨量（6 列） =====================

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

    // ===================== 表1-2~1-5 局部暴雨（字段做行、场次做列） =====================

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

        String[] fieldNames = { "暴雨场次", "发生日期", "面降水(mm)", "最大日雨量(mm)", "最大日雨量站",
                "最大60min雨量(mm)", "最大60min雨量站", "暴雨级别", "达到级别站点数", "达到暴雨级别区县", "覆盖全市面积百分比" };

        List<String[]> tableData = new ArrayList<>();
        for (int f = 0; f < 11; f++) {
            String[] row = new String[n + 1];
            row[0] = fieldNames[f];
            for (int i = 0; i < n; i++) {
                String[] m60 = max60ByDay.get(stormDays.get(i));
                row[i + 1] = buildTable2Cell(f, i, stormDays.get(i), dailyRain, stationMap, stcdToAddvnm,
                        m60 != null ? m60 : new String[] { "", "", "" }, totalStations);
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
                return df.format(dailyRain.dayAvgMap.getOrDefault(day, 0.0));
            case 3:
                return df.format(maxDrp);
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
                // 覆盖全市面积百分比 = 达暴雨标准（日雨量>=50mm）的站点数 / 全部雨量站数
                // （与客户成品口径一致：按「暴雨」这一级的笼罩范围算，不随当日最高级别变化）
                int rain = countStormStations(day, dailyRain);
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

    /** 当日达到暴雨标准（日雨量 >= 50mm）的站点数，用于「覆盖全市面积百分比」 */
    private int countStormStations(String day, DailyRainResult dailyRain) {
        int count = 0;
        Map<String, Double> stRain = dailyRain.dayStationRainMap.get(day);
        if (stRain != null) {
            for (double v : stRain.values()) {
                if (v >= 50) {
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
        // 客户成品风格：超过 2 个区县时只列前 2 个再跟「等」
        if (areas.size() > 2) {
            List<String> firstTwo = new ArrayList<>(areas).subList(0, 2);
            return String.join("、", firstTwo) + "等";
        }
        return String.join("、", areas);
    }

    // ===================== 降水文字 =====================

    private String buildJsZongText(Map<String, Double> seasonSumMap,
            Map<Integer, DailyRainResult> monthDailyRain) {
        double cityAvg = 0;
        int cnt = 0;
        for (double v : seasonSumMap.values()) {
            cityAvg += v;
            cnt++;
        }
        if (cnt > 0) {
            cityAvg /= cnt;
        }
        int tbao = 0, bao = 0, da = 0;
        for (DailyRainResult dr : monthDailyRain.values()) {
            for (double v : dr.dayMaxMap.values()) {
                if (v >= 200) {
                    tbao++;
                } else if (v >= 100) {
                    da++;
                } else if (v >= 50) {
                    bao++;
                }
            }
        }
        StringBuilder sb = new StringBuilder();
        sb.append("全市平均降水量").append(df.format(cityAvg)).append("mm。")
                .append(joinRainLevels("汛期共发生", "、", "汛期未出现暴雨。",
                        "特大暴雨日", tbao, "大暴雨日", da, "暴雨日", bao));
        return sb.toString();
    }

    private String buildJsTimeText(String year, Map<Integer, Map<String, Double>> monthSumMap) {
        StringBuilder sb = new StringBuilder();
        sb.append("全市6-9月降水量分别为");
        List<String> parts = new ArrayList<>();
        for (int m : MONTHS) {
            Map<String, Double> mMap = monthSumMap.get(m);
            double sum = 0;
            int cnt = 0;
            if (mMap != null) {
                for (double v : mMap.values()) {
                    sum += v;
                    cnt++;
                }
            }
            parts.add(cnt > 0 ? df.format(sum / cnt) + "mm" : "");
        }
        sb.append(String.join("、", parts)).append("。");
        return sb.toString();
    }

    private String buildJsKjText(List<String[]> areaRainTable) {
        StringBuilder sb = new StringBuilder("汛期降水空间分布不均。");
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
        List<String[]> sorted = new ArrayList<>(areaRows);
        sorted.sort((a, b) -> Double.compare(toDouble(b[1]), toDouble(a[1])));
        String maxArea = sorted.get(0)[0];
        String maxAvg = sorted.get(0)[1];
        String minArea = sorted.get(sorted.size() - 1)[0];
        String minAvg = sorted.get(sorted.size() - 1)[1];

        double maxDrp = -1, minDrp = Double.MAX_VALUE;
        String maxDrpArea = "", maxDrpStation = "", maxDrpVal = "";
        String minDrpArea = "", minDrpStation = "", minDrpVal = "";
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
        sb.append("全市降水最大为").append(maxArea).append(maxAvg).append("mm，最少为").append(minArea)
                .append(minAvg).append("mm，单站最大为").append(maxDrpArea).append("的")
                .append(maxDrpStation).append("站").append(maxDrpVal).append("mm，单站最小为")
                .append(minDrpArea).append("的").append(minDrpStation).append("站").append(minDrpVal)
                .append("mm。");
        return sb.toString();
    }

    private String buildBynoteText(Map<Integer, DailyRainResult> monthDailyRain,
            Map<String, ST_STBPRP_BPojo> stationMap) {
        int tbao = 0, da = 0, bao = 0;
        Map.Entry<String, Double> maxEntry = null;
        String maxDay = "";
        for (DailyRainResult dr : monthDailyRain.values()) {
            for (Map.Entry<String, Double> e : dr.dayMaxMap.entrySet()) {
                double v = e.getValue();
                if (v >= 200) {
                    tbao++;
                } else if (v >= 100) {
                    da++;
                } else if (v >= 50) {
                    bao++;
                }
                if (v > 0 && (maxEntry == null || v > maxEntry.getValue())) {
                    maxEntry = e;
                    maxDay = e.getKey();
                }
            }
        }
        StringBuilder sb = new StringBuilder();
        // 分类天数为 0 的不写（客户 2026-11-19 要求）；全部为 0 时只保留总数那句
        sb.append("按日雨量标准统计，汛期全市暴雨日").append(bao + da + tbao).append("天");
        String baoLevels = joinRainLevels("，其中", "、", "",
                "特大暴雨日", tbao, "大暴雨日", da, "暴雨日", bao);
        if (!baoLevels.isEmpty()) {
            sb.append(baoLevels);
        } else {
            sb.append("。");
        }
        if (maxEntry != null && maxEntry.getValue() > 0) {
            String stcd = "";
            for (DailyRainResult dr : monthDailyRain.values()) {
                if (dr.dayMaxStationMap.get(maxDay) != null) {
                    stcd = dr.dayMaxStationMap.get(maxDay);
                    break;
                }
            }
            sb.append("单站最大日雨量为").append(getStationName(stcd, stationMap)).append("站")
                    .append(df.format(maxEntry.getValue())).append("mm（").append(formatMonthDay(maxDay)).append("）。");
        }
        return sb.toString();
    }

    // ===================== 等值面图 =====================

    private String fetchRainfallDistributionImage(Map<String, Double> stationSumMap,
            Map<String, ST_STBPRP_BPojo> stationMap, String saveDir) {
        org.apache.http.impl.client.CloseableHttpClient httpClient = null;
        org.apache.http.client.methods.CloseableHttpResponse response = null;
        FileOutputStream fos = null;
        try {
            List<Map<String, Object>> stationList = new ArrayList<>();
            for (Map.Entry<String, Double> entry : stationSumMap.entrySet()) {
                String stcd = entry.getKey();
                ST_STBPRP_BPojo station = stationMap.get(stcd);
                if (station == null || station.getLTTD() == null || station.getLGTD() == null) {
                    continue;
                }
                Map<String, Object> item = new HashMap<>();
                item.put("lat", station.getLTTD());
                item.put("lon", station.getLGTD());
                item.put("value", String.valueOf(entry.getValue()));
                stationList.add(item);
            }
            if (stationList.isEmpty()) {
                return null;
            }
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("stations", stationList);
            // 汛期累计雨量级（6-9 月合计 470~1300mm）：月报那套 0/100/200/300 全挤在最低色，
            // 所以这里单独给汛期的等级与色卡：0.01 / 600 / 800 / 1000 / 1200
            requestBody.put("levels", Arrays.asList(0.01, 600.0, 800.0, 1000.0, 1200.0));
            requestBody.put("colors", Arrays.asList("#62FF62", "#00A600", "#00F7F7", "#0080FF", "#FF00FF"));
            requestBody.put("interpolation_method", "trigonometric");
            requestBody.put("resolution", 1000);

            com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
            String jsonStr = mapper.writeValueAsString(requestBody);

            httpClient = org.apache.http.impl.client.HttpClients.createDefault();
            org.apache.http.client.methods.HttpPost httpPost = new org.apache.http.client.methods.HttpPost(
                    dzxmTraeApi + "/multi-regions/image");
            httpPost.setHeader("Content-Type", "application/json");
            httpPost.setEntity(new org.apache.http.entity.StringEntity(jsonStr, "UTF-8"));

            response = httpClient.execute(httpPost);
            if (response.getStatusLine() == null || response.getStatusLine().getStatusCode() != 200) {
                return null;
            }
            org.apache.http.HttpEntity entity = response.getEntity();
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
            byte[] head = new byte[8];
            int firstLen = 0;
            java.io.InputStream inputStream = entity.getContent();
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
            if (firstLen < 8 || (head[0] & 0xFF) != 0x89 || head[1] != 'P' || head[2] != 'N' || head[3] != 'G') {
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

    // ===================== 逐场最大60min雨量 =====================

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
                        timeRainList
                                .add(new AbstractMap.SimpleEntry<>(sdf.parse(pojo.getTM()).getTime(), pojo.getDRP()));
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

    // ===================== 表格填充 =====================

    /** 表1-1：覆盖现有数据行（表头第 0 行不动，第 1 行起填 data） */
    private void fillTable1(XWPFDocument doc, int tableIndex, List<String[]> data) {
        List<XWPFTable> tables = doc.getTables();
        if (tableIndex >= tables.size() || data == null || data.isEmpty()) {
            return;
        }
        XWPFTable table = tables.get(tableIndex);
        List<CTRow> trList = table.getCTTbl().getTrList();
        for (int i = 0; i < data.size(); i++) {
            int rowIdx = i + 1; // 跳过表头
            if (rowIdx >= trList.size()) {
                break;
            }
            String[] rowData = data.get(i);
            List<CTTc> cells = trList.get(rowIdx).getTcList();
            for (int j = 0; j < cells.size(); j++) {
                setCellTextByCT(cells.get(j), j < rowData.length ? nvl(rowData[j]) : "");
            }
        }
    }

    /** 表1-2~1-5：字段做行、场次做列（列数随当月暴雨场次变化） */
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
    }

    /**
     * 潮（水）位表：从 template 的第 startRow 行开始逐行覆盖，只写第 3 个 CTTc（下标 2）起的数值列，
     * 区域/测站名称保留模板内容（表头有 gridSpan/vMerge，不能按展开列号写）。
     */
    private void fillTideRows(XWPFDocument doc, int tableIndex, int startRow, List<String[]> rows) {
        // 潮位表前两列是「区域 + 站名」，数值从第 3 列开始
        fillTableRows(doc, tableIndex, startRow, 2, rows);
    }

    private void fillTableRows(XWPFDocument doc, int tableIndex, int startRow, int startCol, List<String[]> rows) {
        if (rows == null || rows.isEmpty()) {
            return;
        }
        List<XWPFTable> tables = doc.getTables();
        if (tableIndex >= tables.size()) {
            return;
        }
        List<CTRow> trList = tables.get(tableIndex).getCTTbl().getTrList();
        for (int i = 0; i < rows.size(); i++) {
            int rowIdx = startRow + i;
            if (rowIdx >= trList.size()) {
                break;
            }
            List<CTTc> cells = trList.get(rowIdx).getTcList();
            String[] vals = rows.get(i);
            for (int j = 0; j < vals.length && j + startCol < cells.size(); j++) {
                setCellTextByCT(cells.get(j + startCol), nvl(vals[j]));
            }
        }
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
        Collections.sort(positions, Collections.reverseOrder());
        for (Integer pos : positions) {
            doc.removeBodyElement(pos);
        }
    }

    // ===================== 工具 =====================

    /** 解析日期，兼容 "yyyy-MM-dd" 与 "yyyy-MM-dd HH:mm:ss" */
    private LocalDate parseDate(String s) {
        if (s == null || s.trim().isEmpty()) {
            return null;
        }
        String t = s.trim();
        try {
            return LocalDate.parse(t.length() > 10 ? t.substring(0, 10) : t);
        } catch (Exception e) {
            return null;
        }
    }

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

    private static String nvl(String s) {
        return s == null ? "" : s;
    }

    /** 逐日雨量统计结果 */
    private static class DailyRainResult {
        Map<String, Double> dayMaxMap = new LinkedHashMap<>();
        Map<String, Double> dayAvgMap = new LinkedHashMap<>();
        Map<String, String> dayMaxStationMap = new LinkedHashMap<>();
        Map<String, Map<String, Double>> dayStationRainMap = new LinkedHashMap<>();
    }
}
