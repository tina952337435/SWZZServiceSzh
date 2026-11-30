package swzzmodeserver.workserver.report.generator;

import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTFonts;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTRPr;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTR;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTP;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTRow;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTTc;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTText;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTTcPr;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTVMerge;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import swzzmodeserver.tools.DocxReplaceUtil;
import swzzmodeserver.tools.SqkbChartUtils;
import swzzmodeserver.workserver.data.swzzdata.EmergencyResponseInfoData;
import swzzmodeserver.workserver.data.swzzflood.ST_MONTHAVG_RData;
import swzzmodeserver.workserver.data.swzzflood.ST_RAINYDAY_RData;
import swzzmodeserver.workserver.data.swzzrtsq.RTSQST_PPTN_RData;
import swzzmodeserver.workserver.data.swzzrtsq.RTSQST_STBPRP_BData;
import swzzmodeserver.workserver.data.swzzrtsq.ST_STBPRP_B_QUData;
import swzzmodeserver.workserver.data.swzzrtsq.RTSQST_TIDE_RData;
import swzzmodeserver.workserver.data.swzzrtsq.ST_FLOW_RData;
import swzzmodeserver.workserver.data.swzzrtsq.ST_PSTAT_RData;
import swzzmodeserver.workserver.data.swzzrtsq.ST_RVAV_RData;
import swzzmodeserver.workserver.pojo.swzzdata.EmergencyResponseInfoPojo;
import swzzmodeserver.workserver.pojo.swzzflood.ST_MONTHAVG_RPojo;
import swzzmodeserver.workserver.pojo.swzzflood.ST_RAINYDAY_RPojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_FLOW_RPojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_PPTN_RPojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_PSTAT_RPojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_RVAV_RPojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_STBPRP_BPojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_STBPRP_B_QUPojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_TIDE_RPojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.TideTjPojo;
import swzzmodeserver.workserver.report.AbstractReportGenerator;
import swzzmodeserver.workserver.report.ReportRequest;
import swzzmodeserver.workserver.server.swzzrtsq.TideTjServer;

import java.io.File;
import java.math.BigInteger;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.util.*;

/**
 * 年度水情通报（reportType="年报"）生成器。
 *
 * <p>结构参照客户成品「2025年水情通报二十（2025年上海地区水雨情概况）」：
 * 封面 / 总体情况 / 一降水 / 二潮（水）位 / 三流量 / 四台风 / 五预警 / 落款。
 * 时间范围 = 报表年全年（1/1–12/31），并按 <b>汛前 1-5 月、汛期 6-9 月、汛后 10-12 月</b>
 * 分三段做对比。数据层复用汛期报 / 月报 / 梅雨期报的口径。
 *
 * <p>梅雨、台风两章按客户要求留空由客户手填；预警只出市防汛指挥部应急响应次数。
 */
@Component
public class AnnualReportGenerator extends AbstractReportGenerator {

    // ===================== 数据访问层 =====================
    @Autowired
    private ST_STBPRP_B_QUData quData;
    // 注：quList 查询用 ST_STBPRP_B_QUData.queryList（与汛期报一致）
    @Autowired
    private RTSQST_STBPRP_BData stationData;
    @Autowired
    private ST_PSTAT_RData pstatData;
    @Autowired
    private RTSQST_PPTN_RData pptnData;
    @Autowired
    private TideTjServer tideTjServer;
    @Autowired
    private ST_RAINYDAY_RData rainydayRData;
    @Autowired
    private ST_MONTHAVG_RData monthavgRData;
    @Autowired
    private ST_FLOW_RData flowRData;
    @Autowired
    private ST_RVAV_RData rvavRData;
    @Autowired
    private RTSQST_TIDE_RData tideRData;
    @Autowired
    private EmergencyResponseInfoData emergencyResponseData;

    @Value("${http.urlPath.dzxmTraeApi}")
    private String dzxmTraeApi;

    // ===================== 常量 =====================
    private static final DecimalFormat df = new DecimalFormat("0.0");
    private static final DecimalFormat df2 = new DecimalFormat("0.00");
    private static final DecimalFormat df0 = new DecimalFormat("0");

    /** 雨量站点 PID（与月报/汛期报一致） */
    private static final String RAIN_PID = "201901101419326076-1-1";

    private static final String TYPE_AVG_HIGH = "多年月平均高潮位";
    private static final String TYPE_AVG_MAX = "多年平均月最高潮位";
    private static final String TYPE_AVG_FLOW = "多年平均月均值流量";

    /** 遥测异常流量阈值（m³/s） */
    private static final double MAX_SANE_Q = 10000.0;

    /**
     * 常年（ST_MONTHAVG_R）站码别名：当前站码 → 常年基准站码。
     *
     * <p>莲盛的常年数据挂在「油墩港闸(闸内)」63403120 上（年均 2.76，与客户样例一致）；
     * 横沙民星的常年数据挂在旧码 62701600（62701620 是横沙新民，常年表里没有）。
     * 朱枫闸 63422860 在常年表里没有任何行，暂留「/」。
     */
    private static final Map<String, String> CN_STCD_ALIAS = new HashMap<>();
    static {
        CN_STCD_ALIAS.put("63403130", "63403120");
        CN_STCD_ALIAS.put("62701620", "62701600");
    }

    /** 时段 */
    private static final String P_YEAR = "全年";
    private static final String P_PRE = "汛前";
    private static final String P_FLOOD = "汛期";
    private static final String P_POST = "汛后";
    private static final String[] PERIODS = { P_YEAR, P_PRE, P_FLOOD, P_POST };
    private static final int[] PRE_MONTHS = { 1, 2, 3, 4, 5 };
    private static final int[] FLOOD_MONTHS = { 6, 7, 8, 9 };
    private static final int[] POST_MONTHS = { 10, 11, 12 };
    private static final int[] YEAR_MONTHS = { 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12 };

    /** 应急响应级别（从高到低） */
    private static final String[] YJ_LEVELS = { "Ⅰ", "Ⅱ", "Ⅲ", "Ⅳ" };
    private static final String YJ_CITY_DEPT = "市级";
    private static final String YJ_STAGE_START = "启动";

    /** 潮位站定义 */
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

    /** 表2-1：沿江沿海 4 站 */
    private static final List<TideStationDef> TS_GL = Arrays.asList(
            new TideStationDef("杭州湾", "芦潮港", "63405800"),
            new TideStationDef("杭州湾", "金山嘴", "63405900"),
            new TideStationDef("长江口", "堡镇", "62701500"),
            new TideStationDef("长江口", "高桥", "62701710"));

    /** 表2-2：黄浦江及苏州河 9 站 */
    private static final List<TideStationDef> TS_HPJ = Arrays.asList(
            new TideStationDef("黄浦江干流", "吴淞口", "63401750"),
            new TideStationDef("黄浦江干流", "黄浦公园", "63401500"),
            new TideStationDef("黄浦江上游", "米市渡", "63401100"),
            new TideStationDef("黄浦江上游", "金泽", "63403200"),
            new TideStationDef("黄浦江上游", "枫围", "63402500"),
            new TideStationDef("黄浦江上游", "泖甸", "63403100"),
            new TideStationDef("黄浦江上游", "洙泾", "63402300"),
            new TideStationDef("黄浦江上游", "东团", "63402910"),
            new TideStationDef("苏州河", "北新泾", "63405150"));

    /** 表2-3：各水利片 16 站 */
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
            new TideStationDef("横沙岛片", "横沙民星", "62701620"));

    /** 表3-1：主要流量站 5 站 */
    private static final List<TideStationDef> FLOW_STATIONS = Arrays.asList(
            new TideStationDef("", "松浦大桥", "63401120"),
            new TideStationDef("", "夏字圩", "63402700"),
            new TideStationDef("", "三角渡", "63402600"),
            new TideStationDef("", "蒋古渡", "63402450"),
            new TideStationDef("", "黄渡", "63405100"));

    // ===================== 运行期数据 =====================
    private int reportYear;
    private String yearStime;
    private String yearEtime;

    private List<String> rainStcds = new ArrayList<>();
    private Map<String, ST_STBPRP_BPojo> stationMap = new HashMap<>();
    private Map<String, String> stcdToAddvnm = new HashMap<>();

    private Map<String, Double> annualStationSum = new LinkedHashMap<>();
    private final Map<String, Map<String, Double>> periodStationSum = new LinkedHashMap<>();
    private final Map<Integer, Map<String, Double>> monthStcdSum = new LinkedHashMap<>();
    private final Map<Integer, Double> monthCityAvg = new LinkedHashMap<>();
    private DailyRainResult yearDaily = new DailyRainResult();

    /** year -> month -> DRP（全市 STCD=310000） */
    private final Map<Integer, Map<Integer, Double>> cnYearMonth = new LinkedHashMap<>();
    private final Map<Integer, Double> cnMonth = new LinkedHashMap<>();
    private Double cnAnnualRain;
    private final Map<String, Double> cnPeriodRain = new LinkedHashMap<>();
    private Double lastYearRain;

    private List<String[]> areaRainRows = new ArrayList<>();
    private Map<String, Double> coverageMap = new LinkedHashMap<>();

    /** 最大60min：[站码, 雨量, 截止时刻] */
    private final Map<String, String[]> max60ByPeriod = new LinkedHashMap<>();

    private Map<String, TideTjPojo> tideYearMap = new HashMap<>();
    private final Map<String, Map<String, TideTjPojo>> tidePeriodMap = new LinkedHashMap<>();
    private final Map<String, Map<Integer, Double>> cnHighMap = new HashMap<>();
    private final Map<String, Map<Integer, Double>> cnMaxMap = new HashMap<>();

    private final Map<String, Map<String, Double>> flowPeriodMap = new LinkedHashMap<>();
    private final Map<String, Map<Integer, Double>> flowMonthMap = new LinkedHashMap<>();
    private final Map<String, Map<Integer, Double>> cnFlowMap = new LinkedHashMap<>();
    /** 上年逐月平均流量（图3-2/3-4 的「距平上年」线） */
    private final Map<String, Map<Integer, Double>> lastYearFlowMonthMap = new LinkedHashMap<>();

    /** 各表数据行（fillTemplate 时落到模板） */
    private List<String[]> table11Rows = new ArrayList<>();
    private List<String[]> table21Rows = new ArrayList<>();
    private List<String[]> table22Rows = new ArrayList<>();
    private List<String[]> table23Rows = new ArrayList<>();
    private List<String[]> table31Rows = new ArrayList<>();
    private List<String[]> table32Rows = new ArrayList<>();

    @Override
    public String getReportType() {
        return "年报";
    }

    @Override
    protected String getTemplateName() {
        return "AnnualReport.docx";
    }

    @Override
    protected String getOutputDirName() {
        return "annual";
    }

    // ===================== 主流程 =====================

    @Override
    protected ReportData extractData(ReportRequest params) throws Exception {
        LocalDate startDate = parseYearStart(params);
        if (startDate == null) {
            throw new RuntimeException("请传入报表年份 year 或 stime（yyyy-MM-dd）");
        }
        reportYear = startDate.getYear();
        yearStime = reportYear + "-01-01 00:00:00";
        yearEtime = reportYear + "-12-31 23:59:59";
        for (String p : PERIODS) {
            periodStationSum.put(p, new LinkedHashMap<>());
            tidePeriodMap.put(p, new HashMap<>());
        }
        for (int m : YEAR_MONTHS) {
            monthStcdSum.put(m, new LinkedHashMap<>());
        }

        ReportData data = new ReportData();
        int qihao = calculateNextQihao(params);

        // 封面 / 标题
        data.addPlaceholder("XQKB_YEAR", String.valueOf(reportYear));
        data.addPlaceholder("XQKB_QIHAO", String.valueOf(qihao));
        data.addPlaceholder("XQKB_TM", new SimpleDateFormat("yyyy年M月d日").format(new Date()));
        data.addPlaceholder("XQKB_TITLE", reportYear + "年上海地区水雨情概况");
        data.setTitle(reportYear + "年上海地区水雨情概况");

        // 图 / 表标题
        data.addPlaceholder("XQKB_TU1_1_TITLE", reportYear + "年降水量分布图");
        data.addPlaceholder("XQKB_TU1_2_TITLE", reportYear + "年上海市各级降水量覆盖面对比图");
        data.addPlaceholder("XQKB_TU1_3_TITLE", reportYear + "年降水量逐月与多年同期对比图");
        data.addPlaceholder("XQKB_TU2_1_TITLE", reportYear + "年杭州湾代表站点逐日最高潮位过程");
        data.addPlaceholder("XQKB_TU2_2_TITLE", reportYear + "年长江口代表站点逐日最高潮位过程");
        data.addPlaceholder("XQKB_TU2_3_TITLE", reportYear + "年黄浦江干流代表站点逐日最高潮位过程图");
        data.addPlaceholder("XQKB_BIAO3_1_TITLE", reportYear + "年主要流量站平均流量统计表");
        data.addPlaceholder("XQKB_TU3_1_TITLE", reportYear + "年主要流量站平均流量对比图");
        data.addPlaceholder("XQKB_TU3_2_TITLE", reportYear + "年黄浦江干流松浦大桥站月平均流量");
        data.addPlaceholder("XQKB_BIAO3_2_TITLE", reportYear + "年三支流量及其占比");
        data.addPlaceholder("XQKB_TU3_3_TITLE", reportYear + "年黄浦江干支流流量对比图");
        data.addPlaceholder("XQKB_TU3_4_TITLE", reportYear + "年苏州河上流黄渡站月平均流量");
        data.addPlaceholder("XQKB_TU4_1_TITLE", "台风路径及降水图");

        // 各章节
        buildRainSection(data);
        buildTideSection(data);
        buildFlowSection(data);
        buildZongtiSection(data);
        buildYjqkSection(data);

        // 梅雨 / 台风：客户手填，留空（不要留 $XQKB_ 占位符，否则空段会被删掉）
        data.addPlaceholder("XQKB_JS_MEIYU_TITLE", "（四）梅雨期情况。");
        data.addPlaceholder("XQKB_MEIYU", "");
        data.addPlaceholder("XQKB_TF", "");

        return data;
    }

    private LocalDate parseYearStart(ReportRequest params) {
        String y = params != null ? params.getYear() : null;
        if (y != null && y.trim().length() >= 4) {
            try {
                return LocalDate.of(Integer.parseInt(y.trim().substring(0, 4)), 1, 1);
            } catch (Exception ignore) {
            }
        }
        String s = params != null ? params.getStime() : null;
        if (s == null || s.length() < 4) {
            return null;
        }
        try {
            return LocalDate.of(Integer.parseInt(s.substring(0, 4)), 1, 1);
        } catch (Exception e) {
            return null;
        }
    }

    // ===================== 一、降水 =====================

    private void buildRainSection(ReportData data) {
        rainStcds = getRainStcdList();
        buildStationMaps(rainStcds);
        loadRainDaily();
        loadChangNianRain();

        areaRainRows = buildAreaRainTable();
        coverageMap = buildCoverage();

        // 表1-1
        table11Rows = new ArrayList<>(areaRainRows);

        // 各区/单站极值
        double cityAvg = avgOf(annualStationSum);

        // 文字：区域分布
        data.addPlaceholder("XQKB_JS_KJ_TITLE", buildJsKjTitle(cityAvg));
        data.addPlaceholder("XQKB_JS_KJ", buildJsKj(cityAvg));
        data.addPlaceholder("XQKB_JS_KJ2", buildJsKj2());

        // 文字：时间分布 + 汛前/汛期/汛后
        data.addPlaceholder("XQKB_JS_TIME_TITLE", buildJsTimeTitle());
        data.addPlaceholder("XQKB_JS_TIME", buildJsTime());
        data.addPlaceholder("XQKB_JS_XQ1", buildXqText(P_PRE, PRE_MONTHS, 1, 5));
        data.addPlaceholder("XQKB_JS_XQ2", buildXqText(P_FLOOD, FLOOD_MONTHS, 6, 9));
        data.addPlaceholder("XQKB_JS_XQ3", buildXqText(P_POST, POST_MONTHS, 10, 12));

        // 文字：暴雨
        data.addPlaceholder("XQKB_JS_BY_TITLE", buildByTitle());
        data.addPlaceholder("XQKB_BYNOTE", buildBynote());

        // 图：降水量分布等值面（全年）
        String chartDir = templateFilePath + File.separator + getOutputDirName();
        String dzm = fetchRainfallDistributionImage(annualStationSum, stationMap, chartDir);
        if (dzm != null) {
            data.addImage("XQKB_TU1_1", chartDir + File.separator + dzm, "");
        }
        // 图1-2 各级降水量笼罩面积占比（3D 饼图）
        String coverageChart = SqkbChartUtils.generateCoveragePieChart(buildCoverageBands(), chartDir);
        if (coverageChart != null) {
            data.addImage("XQKB_TU1_2", coverageChart, "");
        }
        // 图1-3 逐月与常年对比
        Map<String, Double> curMonth = new LinkedHashMap<>();
        Map<String, Double> cnMonthMap = new LinkedHashMap<>();
        for (int m : YEAR_MONTHS) {
            curMonth.put(m + "月", monthCityAvg.get(m));
            cnMonthMap.put(m + "月", cnMonth.get(m));
        }
        String monthChart = SqkbChartUtils.generateAnnualRainCompareChart(curMonth, cnMonthMap,
                String.valueOf(reportYear), chartDir);
        if (monthChart != null) {
            data.addImage("XQKB_TU1_3", monthChart, "");
        }
    }

    private List<String> getRainStcdList() {
        List<String> pidList = Arrays.asList(RAIN_PID.split(","));
        List<ST_STBPRP_B_QUPojo> quList = quData.queryList(null, null, null, pidList);
        if (quList == null) {
            return new ArrayList<>();
        }
        List<String> list = new ArrayList<>();
        for (ST_STBPRP_B_QUPojo q : quList) {
            if (q.getSTCD() != null && !q.getSTCD().isEmpty()) {
                list.add(q.getSTCD());
            }
        }
        return list;
    }

    private void buildStationMaps(List<String> stcdList) {
        stationMap = new HashMap<>();
        stcdToAddvnm = new HashMap<>();
        List<ST_STBPRP_BPojo> stationList = stationData.selectList(stcdList, null);
        String xingzhengArea = "闵行区,宝山区,嘉定区,浦东新区,金山区,松江区,青浦区,奉贤区,崇明区,中心城区,徐汇区,黄浦区,杨浦区,长宁区,普陀区,虹口区,静安区";
        String zhongxinArea = "中心城区,徐汇区,黄浦区,杨浦区,长宁区,普陀区,虹口区,静安区";
        if (stationList != null) {
            for (ST_STBPRP_BPojo s : stationList) {
                stationMap.put(s.getSTCD(), s);
                if (s.getADDVNM() != null) {
                    String addvnm = s.getADDVNM();
                    if (xingzhengArea.contains(addvnm)) {
                        if (zhongxinArea.contains(addvnm)) {
                            addvnm = "中心城区";
                        }
                        stcdToAddvnm.put(s.getSTCD(), addvnm);
                    }
                }
            }
        }
    }

    /** 一次性取全年逐日雨量，按站点/月/时段/日聚合 */
    private void loadRainDaily() {
        annualStationSum = new LinkedHashMap<>();
        yearDaily = new DailyRainResult();
        Map<String, List<Double>> dayRainMap = new LinkedHashMap<>();
        Map<String, Map<String, Double>> dayStationRainMap = new LinkedHashMap<>();
        try {
            List<ST_PSTAT_RPojo> list = pstatData.selectListDay(rainStcds, yearStime, yearEtime,
                    Arrays.asList("1"));
            if (list != null) {
                for (ST_PSTAT_RPojo pojo : list) {
                    if (pojo.getSTCD() == null || pojo.getACCP() == null || pojo.getIDTM() == null) {
                        continue;
                    }
                    String idtm = pojo.getIDTM();
                    double accp = pojo.getACCP();
                    String stcd = pojo.getSTCD();
                    int month = idtm.length() >= 7 ? Integer.parseInt(idtm.substring(5, 7)) : 0;
                    String day = idtm.length() >= 10 ? idtm.substring(0, 10) : idtm;
                    annualStationSum.merge(stcd, accp, Double::sum);
                    if (month >= 1 && month <= 12) {
                        monthStcdSum.get(month).merge(stcd, accp, Double::sum);
                    }
                    String period = periodOfMonth(month);
                    if (period != null) {
                        periodStationSum.get(period).merge(stcd, accp, Double::sum);
                    }
                    dayRainMap.computeIfAbsent(day, k -> new ArrayList<>()).add(accp);
                    dayStationRainMap.computeIfAbsent(day, k -> new HashMap<>()).put(stcd, accp);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        // 逐日极值/面雨量/最大站
        int totalStn = rainStcds.size();
        for (Map.Entry<String, List<Double>> entry : dayRainMap.entrySet()) {
            double max = entry.getValue().stream().mapToDouble(Double::doubleValue).max().orElse(0.0);
            double sum = entry.getValue().stream().mapToDouble(Double::doubleValue).sum();
            double avg = totalStn > 0 ? sum / totalStn : 0.0;
            yearDaily.dayMaxMap.put(entry.getKey(), max);
            yearDaily.dayAvgMap.put(entry.getKey(), avg);
            Map<String, Double> stRain = dayStationRainMap.get(entry.getKey());
            if (stRain != null && !stRain.isEmpty()) {
                String maxStcd = stRain.entrySet().stream().max(Map.Entry.comparingByValue()).get().getKey();
                yearDaily.dayMaxStationMap.put(entry.getKey(), maxStcd);
            }
        }
        yearDaily.dayStationRainMap = dayStationRainMap;
        // 逐月面雨量 = 各站月雨量的平均
        for (int m : YEAR_MONTHS) {
            monthCityAvg.put(m, avgOf(monthStcdSum.get(m)));
        }
        // 各时段最大60min
        max60ByPeriod.clear();
        max60ByPeriod.put(P_YEAR, computeMax60Rain(P_YEAR, yearStime, yearEtime));
        max60ByPeriod.put(P_PRE, computeMax60Rain(P_PRE, reportYear + "-01-01 00:00:00", reportYear + "-05-31 23:59:59"));
        max60ByPeriod.put(P_FLOOD, computeMax60Rain(P_FLOOD, reportYear + "-06-01 00:00:00", reportYear + "-09-30 23:59:59"));
        max60ByPeriod.put(P_POST, computeMax60Rain(P_POST, reportYear + "-10-01 00:00:00", reportYear + "-12-31 23:59:59"));
    }

    private String periodOfMonth(int month) {
        if (month >= 1 && month <= 5) {
            return P_PRE;
        }
        if (month >= 6 && month <= 9) {
            return P_FLOOD;
        }
        if (month >= 10 && month <= 12) {
            return P_POST;
        }
        return null;
    }

    private int[] monthsOfPeriod(String period) {
        if (P_PRE.equals(period)) {
            return PRE_MONTHS;
        }
        if (P_FLOOD.equals(period)) {
            return FLOOD_MONTHS;
        }
        if (P_POST.equals(period)) {
            return POST_MONTHS;
        }
        return YEAR_MONTHS;
    }

    /** 区间最大60min雨量（库内窗口函数） */
    private String[] computeMax60Rain(String period, String stime, String etime) {
        try {
            List<ST_PPTN_RPojo> list = pptnData.selectMax60Rain(rainStcds, stime, etime);
            if (list == null || list.isEmpty() || list.get(0).getDRP() == null) {
                return null;
            }
            ST_PPTN_RPojo p = list.get(0);
            return new String[] { p.getSTCD(), df.format(p.getDRP()), p.getTM() };
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /** 常年：ST_RAINYDAY_R STCD=310000，1991–2020 年各月 DRP */
    private void loadChangNianRain() {
        cnYearMonth.clear();
        cnMonth.clear();
        cnPeriodRain.clear();
        cnAnnualRain = null;
        int baseYear = 1991;
        int endYear = Math.min(2020, reportYear - 1);
        Map<Integer, Double> lastYearMonth = new LinkedHashMap<>();
        for (int m : YEAR_MONTHS) {
            try {
                List<ST_RAINYDAY_RPojo> list = rainydayRData.selectByMonthYear(m, baseYear);
                if (list == null) {
                    continue;
                }
                for (ST_RAINYDAY_RPojo p : list) {
                    if (!"310000".equals(p.getSTCD()) || p.getDRP() == null || p.getYEAR() == null) {
                        continue;
                    }
                    int y = p.getYEAR();
                    if (y == reportYear - 1) {
                        lastYearMonth.put(m, p.getDRP());
                    }
                    if (y > endYear) {
                        continue;
                    }
                    cnYearMonth.computeIfAbsent(y, k -> new LinkedHashMap<>()).put(m, p.getDRP());
                    cnMonth.merge(m, p.getDRP(), Double::sum);
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        // 月常年
        for (int m : YEAR_MONTHS) {
            int cnt = 0;
            for (Map<Integer, Double> ym : cnYearMonth.values()) {
                if (ym.get(m) != null) {
                    cnt++;
                }
            }
            if (cnt > 0) {
                cnMonth.put(m, cnMonth.get(m) / cnt);
            }
        }
        // 全年/时段常年：只在对应月份齐全的年份上求平均
        double annualSum = 0;
        int annualCnt = 0;
        Map<String, double[]> periodAcc = new LinkedHashMap<>();
        for (String p : new String[] { P_PRE, P_FLOOD, P_POST }) {
            periodAcc.put(p, new double[2]);
        }
        for (Map<Integer, Double> ym : cnYearMonth.values()) {
            boolean all12 = true;
            for (int m : YEAR_MONTHS) {
                if (ym.get(m) == null) {
                    all12 = false;
                    break;
                }
            }
            if (all12) {
                double s = 0;
                for (int m : YEAR_MONTHS) {
                    s += ym.get(m);
                }
                annualSum += s;
                annualCnt++;
            }
            for (Map.Entry<String, double[]> e : periodAcc.entrySet()) {
                int[] ms = monthsOfPeriod(e.getKey());
                boolean ok = true;
                double s = 0;
                for (int m : ms) {
                    if (ym.get(m) == null) {
                        ok = false;
                        break;
                    }
                    s += ym.get(m);
                }
                if (ok) {
                    e.getValue()[0] += s;
                    e.getValue()[1]++;
                }
            }
        }
        if (annualCnt > 0) {
            cnAnnualRain = annualSum / annualCnt;
        }
        for (Map.Entry<String, double[]> e : periodAcc.entrySet()) {
            if (e.getValue()[1] > 0) {
                cnPeriodRain.put(e.getKey(), e.getValue()[0] / e.getValue()[1]);
            }
        }
        // 上年全市年雨量（不受基准期上限限制）
        lastYearRain = null;
        if (lastYearMonth.size() == 12) {
            double s = 0;
            for (double v : lastYearMonth.values()) {
                s += v;
            }
            lastYearRain = s;
        }
    }

    // ===================== 表1-1 / 覆盖面 =====================

    private List<String[]> buildAreaRainTable() {
        List<String[]> rows = new ArrayList<>();
        rows.add(buildCityRow());
        Map<String, List<String>> areaStcdMap = new LinkedHashMap<>();
        for (String stcd : annualStationSum.keySet()) {
            String area = stcdToAddvnm.getOrDefault(stcd, "未知");
            if ("未知".equals(area)) {
                continue;
            }
            areaStcdMap.computeIfAbsent(area, k -> new ArrayList<>()).add(stcd);
        }
        List<String[]> areaRows = new ArrayList<>();
        for (Map.Entry<String, List<String>> e : areaStcdMap.entrySet()) {
            areaRows.add(buildAreaRow(e.getKey(), e.getValue()));
        }
        areaRows.sort((a, b) -> Double.compare(toDouble(b[1]), toDouble(a[1])));
        rows.addAll(areaRows);
        return rows;
    }

    private String[] buildCityRow() {
        String[] row = new String[6];
        row[0] = "全市";
        double sum = 0;
        int cnt = 0;
        double max = 0, min = Double.MAX_VALUE;
        String maxStcd = "", minStcd = "";
        for (Map.Entry<String, Double> e : annualStationSum.entrySet()) {
            double v = e.getValue();
            sum += v;
            cnt++;
            if (v > max) {
                max = v;
                maxStcd = e.getKey();
            }
            if (v < min) {
                min = v;
                minStcd = e.getKey();
            }
        }
        row[1] = cnt > 0 ? df.format(sum / cnt) : "";
        row[2] = df.format(max);
        row[3] = stationName(maxStcd);
        row[4] = min != Double.MAX_VALUE ? df.format(min) : "";
        row[5] = stationName(minStcd);
        return row;
    }

    private String[] buildAreaRow(String area, List<String> stcds) {
        String[] row = new String[6];
        row[0] = area;
        double sum = 0, max = 0, min = Double.MAX_VALUE;
        String maxStcd = "", minStcd = "";
        for (String stcd : stcds) {
            Double value = annualStationSum.get(stcd);
            double v = value == null ? 0 : value;
            sum += v;
            if (v > max) {
                max = v;
                maxStcd = stcd;
            }
            if (v < min) {
                min = v;
                minStcd = stcd;
            }
        }
        row[1] = stcds.isEmpty() ? "" : df.format(sum / stcds.size());
        row[2] = df.format(max);
        row[3] = stationName(maxStcd);
        row[4] = df.format(min);
        row[5] = stationName(minStcd);
        return row;
    }

    private Map<String, Double> buildCoverage() {
        Map<String, Double> map = new LinkedHashMap<>();
        int[] thresholds = { 800, 1000, 1200, 1400 };
        int total = annualStationSum.size();
        for (int t : thresholds) {
            int cnt = 0;
            for (double v : annualStationSum.values()) {
                if (v >= t) {
                    cnt++;
                }
            }
            map.put(t + "mm", total > 0 ? cnt * 100.0 / total : 0.0);
        }
        return map;
    }

    /**
     * 各级年雨量区间的站点数（图1-2 饼图用）：≥1600 / 1400-1600 / 1200-1400 /
     * 1000-1200 / 800-1000 / 600-800 / &lt;600，按降序返回，空区间不返回。
     */
    private Map<String, Double> buildCoverageBands() {
        String[] labels = { "1600mm以上", "1400mm-1600mm", "1200mm-1400mm",
                "1000mm-1200mm", "800mm-1000mm", "600mm-800mm", "600mm以下" };
        int[] counts = new int[labels.length];
        for (double v : annualStationSum.values()) {
            if (v >= 1600) {
                counts[0]++;
            } else if (v >= 1400) {
                counts[1]++;
            } else if (v >= 1200) {
                counts[2]++;
            } else if (v >= 1000) {
                counts[3]++;
            } else if (v >= 800) {
                counts[4]++;
            } else if (v >= 600) {
                counts[5]++;
            } else {
                counts[6]++;
            }
        }
        Map<String, Double> map = new LinkedHashMap<>();
        for (int i = 0; i < labels.length; i++) {
            if (counts[i] > 0) {
                map.put(labels[i], (double) counts[i]);
            }
        }
        return map;
    }

    // ===================== 降水文字 =====================

    private String buildJsKjTitle(double cityAvg) {
        String word = compareWord(cityAvg, cnAnnualRain);
        String space = spaceWord();
        return "（一）年降水量" + word + "，" + space + "。";
    }

    private String spaceWord() {
        List<Double> areaAvgs = new ArrayList<>();
        for (int i = 1; i < areaRainRows.size(); i++) {
            areaAvgs.add(toDouble(areaRainRows.get(i)[1]));
        }
        if (areaAvgs.isEmpty()) {
            return "空间分布不均";
        }
        double max = Collections.max(areaAvgs);
        double min = Collections.min(areaAvgs);
        double avg = (max + min) / 2;
        if (avg > 0 && (max - min) / avg >= 0.30) {
            return "空间分布不均";
        }
        return "空间分布较均匀";
    }

    private String buildJsKj(double cityAvg) {
        StringBuilder sb = new StringBuilder();
        sb.append("全年降水量").append(df.format(cityAvg)).append("mm，比常年（1991-2020）")
                .append(pctDesc(cityAvg, cnAnnualRain));
        if (lastYearRain != null) {
            sb.append("，比").append(reportYear - 1).append("年").append(df.format(lastYearRain)).append("mm")
                    .append(pctWordShort(cityAvg, lastYearRain));
        }
        sb.append("。");
        // 行政区极值
        if (areaRainRows.size() > 1) {
            String[] maxRow = areaRainRows.get(1);
            String[] minRow = areaRainRows.get(areaRainRows.size() - 1);
            sb.append("降水").append(spaceWord()).append("（见图1-1），按照行政区，降水量最大为")
                    .append(maxRow[0]).append(maxRow[1]).append("mm，最小为")
                    .append(minRow[0]).append(minRow[1]).append("mm");
            // 单站极值
            String maxStcd = extremeStation(true);
            String minStcd = extremeStation(false);
            if (maxStcd != null) {
                sb.append("，单站最大为").append(stationFullName(maxStcd)).append("站")
                        .append(df.format(annualStationSum.get(maxStcd))).append("mm");
            }
            if (minStcd != null) {
                sb.append("，最小为").append(stationFullName(minStcd)).append("站")
                        .append(df.format(annualStationSum.get(minStcd))).append("mm");
            }
            sb.append("。");
        }
        return sb.toString();
    }

    private String buildJsKj2() {
        StringBuilder sb = new StringBuilder();
        // 1400mm 以上站点主要分布
        Map<String, Integer> areaCnt = new LinkedHashMap<>();
        for (Map.Entry<String, Double> e : annualStationSum.entrySet()) {
            if (e.getValue() >= 1400) {
                String area = stcdToAddvnm.getOrDefault(e.getKey(), "");
                if (!area.isEmpty()) {
                    areaCnt.merge(area, 1, Integer::sum);
                }
            }
        }
        if (!areaCnt.isEmpty()) {
            List<Map.Entry<String, Integer>> list = new ArrayList<>(areaCnt.entrySet());
            list.sort((a, b) -> b.getValue() - a.getValue());
            List<String> names = new ArrayList<>();
            for (int i = 0; i < Math.min(3, list.size()); i++) {
                names.add(list.get(i).getKey());
            }
            sb.append("单站年降水量1400mm以上的站点主要分布在").append(String.join("、", names)).append("。");
        }
        sb.append("800mm、1000mm、1200mm及1400mm以上降水笼罩面积分别占全市面积的");
        sb.append(df.format(coverageMap.getOrDefault("800mm", 0.0))).append("%、")
                .append(df.format(coverageMap.getOrDefault("1000mm", 0.0))).append("%、")
                .append(df.format(coverageMap.getOrDefault("1200mm", 0.0))).append("%、")
                .append(df.format(coverageMap.getOrDefault("1400mm", 0.0))).append("%（见图1-2）。");
        return sb.toString();
    }

    private String buildJsTimeTitle() {
        Double pre = cnPeriodRain.get(P_PRE);
        Double post = cnPeriodRain.get(P_POST);
        double preCur = avgOf(periodStationSum.get(P_PRE));
        double postCur = avgOf(periodStationSum.get(P_POST));
        boolean preLow = pre != null && pre > 0 && preCur < pre;
        boolean postLow = post != null && post > 0 && postCur < post;
        String tail;
        if (preLow && postLow) {
            tail = "汛前、汛后降水量显著偏少";
        } else if (!preLow && !postLow) {
            tail = "汛前、汛后降水量偏多";
        } else {
            tail = "汛前、汛后降水量分布不均";
        }
        return "（二）降水时间分布不均，" + tail + "。";
    }

    private String buildJsTime() {
        int maxMonth = -1;
        double maxRatio = -1;
        int minMonth = -1;
        double minRatio = Double.MAX_VALUE;
        for (int m : YEAR_MONTHS) {
            Double cn = cnMonth.get(m);
            Double cur = monthCityAvg.get(m);
            if (cn == null || cn <= 0 || cur == null) {
                continue;
            }
            double ratio = cur / cn;
            if (ratio > maxRatio) {
                maxRatio = ratio;
                maxMonth = m;
            }
            if (ratio < minRatio) {
                minRatio = ratio;
                minMonth = m;
            }
        }
        StringBuilder sb = new StringBuilder("全年月降水量差异大");
        if (maxMonth > 0) {
            if (maxRatio >= 1.5) {
                sb.append("，").append(maxMonth).append("月是常年同期的")
                        .append(df.format(Math.round(maxRatio * 10) / 10.0)).append("倍");
            } else if (maxRatio >= 1.1) {
                sb.append("，").append(maxMonth).append("月比常年同期偏多")
                        .append(df0.format((maxRatio - 1) * 100)).append("%");
            }
        }
        if (minMonth > 0 && minRatio < 0.9) {
            sb.append("，").append(minMonth).append("月比常年同期偏少")
                    .append(df0.format((1 - minRatio) * 100)).append("%");
        }
        sb.append("。降水月际分布见图1-3。");
        return sb.toString();
    }

    private String buildXqText(String period, int[] months, int m1, int m2) {
        double cur = avgOf(periodStationSum.get(period));
        double annual = avgOf(annualStationSum);
        Double cn = cnPeriodRain.get(period);
        StringBuilder sb = new StringBuilder();
        sb.append(period).append("（").append(m1).append("-").append(m2).append("月）").append("，降水");
        if (cn != null && cn > 0) {
            double ratio = cur / cn;
            if (ratio < 0.7) {
                sb.append("呈现显著偏枯态势");
            } else if (ratio > 1.3) {
                sb.append("显著偏多");
            } else {
                sb.append("总体平稳");
            }
        }
        sb.append("。全市平均降水量").append(df.format(cur)).append("mm");
        if (annual > 0) {
            sb.append("，占全年降水量的").append(df0.format(cur / annual * 100)).append("%");
        }
        if (cn != null) {
            sb.append("，较常年同期").append(pctDesc(cur, cn));
        }
        // 暴雨日
        int stormDays = countStormDays(period);
        sb.append("。暴雨日").append(stormDays).append("天。");
        // 单站最大日雨量
        Map.Entry<String, Double> maxDay = extremeDay(period, true);
        if (maxDay != null) {
            String stcd = yearDaily.dayMaxStationMap.get(maxDay.getKey());
            sb.append("单站最大日降水量为").append(stationFullName(stcd)).append("站")
                    .append(df.format(maxDay.getValue())).append("mm（").append(formatMDay(maxDay.getKey()))
                    .append("）");
        }
        String[] m60 = max60ByPeriod.get(period);
        if (m60 != null && m60[1] != null && !m60[1].isEmpty()) {
            sb.append("，最大60min降水量为").append(stationFullName(m60[0])).append("站")
                    .append(m60[1]).append("mm（").append(format60MinWindow(m60[2])).append("）");
        }
        sb.append("。");
        return sb.toString();
    }

    private String buildByTitle() {
        int storm = countStormDays(null);
        int heavy = countDaysByLevel(200, 100000, null) + countDaysByLevel(100, 200, null);
        String extreme = heavy > 0 ? "极端性强" : "强度一般";
        return "（三）暴雨" + (storm > 0 ? "频发" : "较少") + "，" + extreme + "。";
    }

    private String buildBynote() {
        int tbao = countDaysByLevel(200, 100000, null);
        int da = countDaysByLevel(100, 200, null);
        int bao = countDaysByLevel(50, 100, null);
        int total = tbao + da + bao;
        int floodDa = countDaysByLevel(100, 200, P_FLOOD);
        int floodBao = countDaysByLevel(50, 100, P_FLOOD);
        int nonFloodBao = countDaysByLevel(50, 100, P_PRE) + countDaysByLevel(50, 100, P_POST);
        int floodTbao = countDaysByLevel(200, 100000, P_FLOOD);

        StringBuilder sb = new StringBuilder();
        sb.append("全市共发生").append(total).append("场暴雨等级以上降水");
        List<String> parts = new ArrayList<>();
        if (tbao > 0) {
            parts.add("特大暴雨" + tbao + "场（汛期" + floodTbao + "场）");
        }
        if (da > 0) {
            parts.add("大暴雨" + da + "场（汛期" + floodDa + "场）");
        }
        if (bao > 0) {
            parts.add("暴雨" + bao + "场（汛期" + floodBao + "场、非汛期" + nonFloodBao + "场）");
        }
        if (!parts.isEmpty()) {
            sb.append("，其中").append(String.join("、", parts));
        }
        sb.append("。");

        // 年极值
        Map.Entry<String, Double> maxDay = extremeDay(null, true);
        if (maxDay != null) {
            String stcd = yearDaily.dayMaxStationMap.get(maxDay.getKey());
            sb.append("年最大日降水量为").append(stationFullName(stcd)).append("站")
                    .append(df.format(maxDay.getValue())).append("mm（").append(formatMDay(maxDay.getKey())).append("）");
        }
        String[] m60 = max60ByPeriod.get(P_YEAR);
        if (m60 != null && m60[1] != null && !m60[1].isEmpty()) {
            sb.append("；年最大60min降水量为").append(stationFullName(m60[0])).append("站")
                    .append(m60[1]).append("mm（").append(format60MinWindow(m60[2])).append("）");
        }
        sb.append("。");
        return sb.toString();
    }

    /** 暴雨以上天数：level（含）以上，上限 exclusive */
    private int countDaysByLevel(double low, double high, String period) {
        int cnt = 0;
        for (Map.Entry<String, Double> e : yearDaily.dayMaxMap.entrySet()) {
            String p = periodOfDay(e.getKey());
            if (period != null && !period.equals(p)) {
                continue;
            }
            double v = e.getValue();
            if (v >= low && v < high) {
                cnt++;
            }
        }
        return cnt;
    }

    private int countStormDays(String period) {
        int cnt = 0;
        for (Map.Entry<String, Double> e : yearDaily.dayMaxMap.entrySet()) {
            if (period != null && !period.equals(periodOfDay(e.getKey()))) {
                continue;
            }
            if (e.getValue() >= 50) {
                cnt++;
            }
        }
        return cnt;
    }

    private String periodOfDay(String day) {
        if (day == null || day.length() < 7) {
            return null;
        }
        try {
            return periodOfMonth(Integer.parseInt(day.substring(5, 7)));
        } catch (Exception e) {
            return null;
        }
    }

    private Map.Entry<String, Double> extremeDay(String period, boolean max) {
        Map.Entry<String, Double> best = null;
        for (Map.Entry<String, Double> e : yearDaily.dayMaxMap.entrySet()) {
            if (period != null && !period.equals(periodOfDay(e.getKey()))) {
                continue;
            }
            if (best == null || (max ? e.getValue() > best.getValue() : e.getValue() < best.getValue())) {
                best = e;
            }
        }
        return best;
    }

    // ===================== 二、潮（水）位 =====================

    private void buildTideSection(ReportData data) {
        List<String> allStcds = new ArrayList<>();
        for (List<TideStationDef> list : Arrays.asList(TS_GL, TS_HPJ, TS_SLP)) {
            for (TideStationDef d : list) {
                if (!allStcds.contains(d.stcd)) {
                    allStcds.add(d.stcd);
                }
            }
        }
        tideYearMap = indexTide(tideTjServer.selectTideTjByStcds(allStcds, yearStime, yearEtime, true));
        for (String p : PERIODS) {
            tidePeriodMap.get(p).clear();
        }
        tidePeriodMap.get(P_YEAR).putAll(tideYearMap);
        tidePeriodMap.get(P_PRE).putAll(indexTide(tideTjServer.selectTideTjByStcds(allStcds,
                reportYear + "-01-01 00:00:00", reportYear + "-05-31 23:59:59", true)));
        tidePeriodMap.get(P_FLOOD).putAll(indexTide(tideTjServer.selectTideTjByStcds(allStcds,
                reportYear + "-06-01 00:00:00", reportYear + "-09-30 23:59:59", true)));
        tidePeriodMap.get(P_POST).putAll(indexTide(tideTjServer.selectTideTjByStcds(allStcds,
                reportYear + "-10-01 00:00:00", reportYear + "-12-31 23:59:59", true)));

        loadCnMaps(allStcds);

        // 表
        table21Rows = buildTable21Rows();
        table22Rows = buildTable22Rows();
        table23Rows = buildTable23Rows();

        // 文字
        data.addPlaceholder("XQKB_SW_ZONG", buildSwZong());
        data.addPlaceholder("XQKB_SW_HZW", buildSwGroup(TS_GL.subList(0, 2), true));
        data.addPlaceholder("XQKB_SW_CJK", buildSwGroup(TS_GL.subList(2, 4), true));
        data.addPlaceholder("XQKB_SW_HPJ0", buildSwHpj0());
        data.addPlaceholder("XQKB_SW_HPJ1", buildSwHpj1());
        data.addPlaceholder("XQKB_SW_HPJ2", buildSwHpj2());
        data.addPlaceholder("XQKB_SW_HPJ3", buildSwGroup(TS_HPJ.subList(8, 9), true));
        data.addPlaceholder("XQKB_SW_SLP", buildSwSlp());

        // 图2-1/2-2/2-3 逐日最高潮位过程
        String chartDir = templateFilePath + File.separator + getOutputDirName();
        String c21 = buildTideProcessChart(new String[] { "63405800", "63405900" }, chartDir);
        if (c21 != null) {
            data.addImage("XQKB_TU2_1", c21, "");
        }
        String c22 = buildTideProcessChart(new String[] { "62701500", "62701710" }, chartDir);
        if (c22 != null) {
            data.addImage("XQKB_TU2_2", c22, "");
        }
        // 顺序对齐客户样例：米市渡（蓝）→ 黄浦公园（橙）→ 吴淞口（紫）
        String c23 = buildTideProcessChart(new String[] { "63401100", "63401500", "63401750" }, chartDir);
        if (c23 != null) {
            data.addImage("XQKB_TU2_3", c23, "");
        }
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

    private void loadCnMaps(List<String> stcds) {
        cnHighMap.clear();
        cnMaxMap.clear();
        Set<String> set = new HashSet<>(stcds);
        set.addAll(CN_STCD_ALIAS.values());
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

    private List<String[]> buildTable21Rows() {
        List<String[]> rows = new ArrayList<>();
        for (TideStationDef d : TS_GL) {
            TideTjPojo p = tideYearMap.get(d.stcd);
            rows.add(new String[] {
                    d.area, d.name,
                    f2(p == null ? null : p.getMAXZ()),
                    fmtTideTime(p == null ? null : p.getMAXZTM()),
                    f2(avgHigh(p)),
                    f2(cnAvgHigh(d.stcd, YEAR_MONTHS)),
                    f2(p == null ? null : p.getWRZ()),
                    exceedDesc(p),
                    countDesc(p == null ? null : p.getWRZCS())
            });
        }
        return rows;
    }

    private List<String[]> buildTable22Rows() {
        List<String[]> rows = new ArrayList<>();
        for (TideStationDef d : TS_HPJ) {
            TideTjPojo p = tideYearMap.get(d.stcd);
            rows.add(new String[] {
                    d.name,
                    f2(p == null ? null : p.getMAXZ()),
                    fmtTideTime(p == null ? null : p.getMAXZTM()),
                    "/", // 历史排序：库里无历史年极值序列
                    f2(avgHigh(p)),
                    f2(cnAvgHigh(d.stcd, YEAR_MONTHS)),
                    f2(p == null ? null : p.getWRZ()),
                    exceedDesc(p),
                    countDesc(p == null ? null : p.getWRZCS())
            });
        }
        return rows;
    }

    private List<String[]> buildTable23Rows() {
        List<String[]> rows = new ArrayList<>();
        for (TideStationDef d : TS_SLP) {
            TideTjPojo p = tideYearMap.get(d.stcd);
            rows.add(new String[] {
                    d.area, d.name,
                    f2(p == null ? null : p.getMAXZ()),
                    fmtTideTime(p == null ? null : p.getMAXZTM()),
                    f2(avgLevel(p)),
                    f2(cnAvgHigh(d.stcd, YEAR_MONTHS)),
                    f2(p == null ? null : p.getWRZ()),
                    exceedDesc(p),
                    countDesc(p == null ? null : p.getWRZTS())
            });
        }
        return rows;
    }

    // ===================== 潮位文字 =====================

    private String buildSwZong() {
        StringBuilder sb = new StringBuilder("上海潮位总体");
        List<Double> bayDiffs = yearDiffs(TS_GL.subList(0, 2));
        List<Double> cjkDiffs = yearDiffs(TS_GL.subList(2, 4));
        List<Double> hpjDiffs = yearDiffs(TS_HPJ);
        List<Double> slpDiffs = yearLevelDiffs(TS_SLP);
        sb.append(overallWord(concat(concat(bayDiffs, cjkDiffs), hpjDiffs)));
        sb.append("，杭州湾年平均高潮位").append(rangeDesc(bayDiffs));
        sb.append("，长江口").append(rangeDesc(cjkDiffs));
        sb.append("，黄浦江及苏州河").append(rangeDesc(hpjDiffs));
        sb.append("。水利控制片年平均水位").append(rangeDesc(slpDiffs)).append("。");
        return sb.toString();
    }

    private String overallWord(List<Double> diffs) {
        if (diffs == null || diffs.isEmpty()) {
            return "平稳";
        }
        double sum = 0;
        for (double d : diffs) {
            sum += d;
        }
        double avg = sum / diffs.size();
        if (avg > 0.05) {
            return "偏高";
        }
        if (avg < -0.05) {
            return "偏低";
        }
        return "平稳";
    }

    private String buildSwGroup(List<TideStationDef> defs, boolean tide) {
        StringBuilder sb = new StringBuilder();
        for (TideStationDef d : defs) {
            TideTjPojo p = tideYearMap.get(d.stcd);
            if (p == null || p.getMAXZ() == null) {
                continue;
            }
            sb.append(d.name).append("站年最高").append(tide ? "潮位" : "水位")
                    .append(f2(p.getMAXZ())).append("m（").append(formatMDash(p.getMAXZTM())).append("），年平")
                    .append(tide ? "均高潮位" : "均水位").append(f2(tide ? avgHigh(p) : avgLevel(p)))
                    .append("m");
            Double cn = cnAvgHigh(d.stcd, YEAR_MONTHS);
            Double cur = tide ? avgHigh(p) : avgLevel(p);
            if (cn != null && cur != null) {
                sb.append("，").append(chaDesc(cur, cn));
            }
            double pre = periodDiff(d.stcd, P_PRE, tide, YEAR_MONTHS);
            double flood = periodDiff(d.stcd, P_FLOOD, tide, YEAR_MONTHS);
            double post = periodDiff(d.stcd, P_POST, tide, YEAR_MONTHS);
            sb.append("，汛前").append(periodWord(pre)).append("、汛期").append(periodWord(flood))
                    .append("、汛后").append(periodWord(post));
            Integer cs = tide ? p.getWRZCS() : p.getWRZTS();
            if (cs != null && cs > 0) {
                sb.append("，全年超警").append(cs).append(tide ? "次" : "天");
            }
            sb.append("。");
        }
        return sb.toString();
    }

    private String periodWord(double diff) {
        if (Double.isNaN(diff)) {
            return "数据缺失";
        }
        if (Math.abs(diff) < 0.05) {
            return "与常年同期相当";
        }
        return "比常年同期" + (diff > 0 ? "偏高" : "偏低") + df2.format(Math.abs(diff)) + "m";
    }

    private String buildSwHpj0() {
        int overHist = 0;
        String overName = "";
        for (TideStationDef d : TS_HPJ) {
            TideTjPojo p = tideYearMap.get(d.stcd);
            if (p != null && p.getMAXZ() != null && p.getIVHZ() != null && p.getMAXZ() >= p.getIVHZ()) {
                overHist++;
                if (overName.isEmpty()) {
                    overName = d.name;
                }
            }
        }
        StringBuilder sb = new StringBuilder("黄浦江、苏州河年平均高潮位");
        List<Double> diffs = yearDiffs(TS_HPJ);
        sb.append(rangeDesc(diffs)).append("。");
        if (overHist > 0) {
            sb.append("其中").append(overName).append("等").append(overHist)
                    .append("个代表站年最高潮位超历史记录。");
        }
        return sb.toString();
    }

    private String buildSwHpj1() {
        StringBuilder sb = new StringBuilder();
        for (TideStationDef d : new TideStationDef[] { TS_HPJ.get(0), TS_HPJ.get(1), TS_HPJ.get(2) }) {
            TideTjPojo p = tideYearMap.get(d.stcd);
            if (p == null || p.getMAXZ() == null) {
                continue;
            }
            sb.append("黄浦江").append(d.name).append("站年最高潮位").append(f2(p.getMAXZ())).append("m（")
                    .append(formatMDash(p.getMAXZTM())).append("），年平均高潮位").append(f2(avgHigh(p)))
                    .append("m，").append(chaDesc(avgHigh(p), cnAvgHigh(d.stcd, YEAR_MONTHS))).append("。");
        }
        return sb.toString();
    }

    private String buildSwHpj2() {
        List<TideStationDef> up = new ArrayList<>();
        for (TideStationDef d : TS_HPJ) {
            if ("黄浦江上游".equals(d.area)) {
                up.add(d);
            }
        }
        List<Double> diffs = yearDiffs(up);
        StringBuilder sb = new StringBuilder("黄浦江上游边界及支流年平均高潮位");
        sb.append(rangeDesc(diffs)).append("，最高潮位均发生在台风或天文大潮影响期间。");
        // 汛前/汛期/汛后范围
        sb.append("汛前").append(periodRange(up, P_PRE)).append("，汛期").append(periodRange(up, P_FLOOD))
                .append("，汛后").append(periodRange(up, P_POST)).append("。");
        return sb.toString();
    }

    private String periodRange(List<TideStationDef> defs, String period) {
        List<Double> diffs = new ArrayList<>();
        for (TideStationDef d : defs) {
            double v = periodDiff(d.stcd, period, true, YEAR_MONTHS);
            if (!Double.isNaN(v)) {
                diffs.add(v);
            }
        }
        return rangeDesc(diffs);
    }

    private String buildSwSlp() {
        Map<String, List<Double>> byArea = new LinkedHashMap<>();
        for (TideStationDef d : TS_SLP) {
            TideTjPojo p = tideYearMap.get(d.stcd);
            Double cur = avgLevel(p);
            Double cn = cnAvgHigh(d.stcd, YEAR_MONTHS);
            if (cur == null || cn == null) {
                continue;
            }
            byArea.computeIfAbsent(d.area, k -> new ArrayList<>()).add(cur - cn);
        }
        StringBuilder sb = new StringBuilder("水利控制片年平均水位总体平稳，与多年均值");
        List<Double> all = new ArrayList<>();
        for (List<Double> v : byArea.values()) {
            all.addAll(v);
        }
        sb.append(rangeDesc(all)).append("。");
        List<String> high = new ArrayList<>();
        List<String> low = new ArrayList<>();
        for (Map.Entry<String, List<Double>> e : byArea.entrySet()) {
            double avg = average(e.getValue());
            if (avg > 0.05) {
                high.add(e.getKey());
            } else if (avg < -0.05) {
                low.add(e.getKey());
            }
        }
        if (!high.isEmpty()) {
            sb.append("其中").append(String.join("、", high)).append("年平均水位较多年均值偏高。");
        }
        if (!low.isEmpty()) {
            sb.append(String.join("、", low)).append("年平均水位较多年均值偏低。");
        }
        return sb.toString();
    }

    private List<Double> yearDiffs(List<TideStationDef> defs) {
        List<Double> diffs = new ArrayList<>();
        for (TideStationDef d : defs) {
            TideTjPojo p = tideYearMap.get(d.stcd);
            Double cur = avgHigh(p);
            Double cn = cnAvgHigh(d.stcd, YEAR_MONTHS);
            if (cur != null && cn != null) {
                diffs.add(cur - cn);
            }
        }
        return diffs;
    }

    private List<Double> yearLevelDiffs(List<TideStationDef> defs) {
        List<Double> diffs = new ArrayList<>();
        for (TideStationDef d : defs) {
            TideTjPojo p = tideYearMap.get(d.stcd);
            Double cur = avgLevel(p);
            Double cn = cnAvgHigh(d.stcd, YEAR_MONTHS);
            if (cur != null && cn != null) {
                diffs.add(cur - cn);
            }
        }
        return diffs;
    }

    /** 某时段「当前平均 - 常年平均」；数据缺失返回 NaN */
    private double periodDiff(String stcd, String period, boolean tide, int[] unused) {
        TideTjPojo p = tidePeriodMap.getOrDefault(period, Collections.emptyMap()).get(stcd);
        if (p == null) {
            return Double.NaN;
        }
        Double cur = tide ? avgHigh(p) : avgLevel(p);
        Double cn = cnAvgHigh(stcd, monthsOfPeriod(period));
        if (cur == null || cn == null) {
            return Double.NaN;
        }
        return cur - cn;
    }

    // ===================== 潮位过程图 =====================

    private String buildTideProcessChart(String[] stcds, String chartDir) {
        try {
            Map<String, Map<String, Double>> data = new LinkedHashMap<>();
            Map<String, Double> warns = new LinkedHashMap<>();
            for (String stcd : stcds) {
                List<ST_TIDE_RPojo> rows = tideRData.selectTideList(Collections.singletonList(stcd),
                        yearStime, yearEtime);
                if (rows == null || rows.isEmpty()) {
                    continue;
                }
                Map<String, Double> dayMax = new TreeMap<>();
                for (ST_TIDE_RPojo r : rows) {
                    if (r.getTM() == null || r.getTDZ() == null || r.getTM().length() < 10) {
                        continue;
                    }
                    String day = r.getTM().substring(0, 10);
                    dayMax.merge(day, r.getTDZ(), Math::max);
                }
                if (!dayMax.isEmpty()) {
                    String name = tideStationName(stcd);
                    data.put(name, dayMax);
                    TideTjPojo p = tideYearMap.get(stcd);
                    if (p != null && p.getWRZ() != null) {
                        warns.put(name, p.getWRZ());
                    }
                }
            }
            if (data.isEmpty()) {
                return null;
            }
            return SqkbChartUtils.generateAnnualTideProcessChart(data, warns, chartDir);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    // ===================== 三、流量 =====================

    private void buildFlowSection(ReportData data) {
        loadFlow();
        loadCnFlow();
        loadLastYearFlow(reportYear - 1);

        List<String> stcds = new ArrayList<>();
        for (TideStationDef d : FLOW_STATIONS) {
            stcds.add(d.stcd);
        }
        // 表3-1
        table31Rows = new ArrayList<>();
        for (TideStationDef d : FLOW_STATIONS) {
            table31Rows.add(new String[] {
                    d.name,
                    fq(flowOf(d.stcd, P_YEAR)),
                    fq(flowOf(d.stcd, P_PRE)),
                    fq(flowOf(d.stcd, P_FLOOD)),
                    fq(flowOf(d.stcd, P_POST))
            });
        }
        // 表3-2
        table32Rows = new ArrayList<>();
        for (String p : PERIODS) {
            Double qSong = flowOf("63401120", p);
            Double qXzx = flowOf("63402700", p);
            Double qSjd = flowOf("63402600", p);
            Double qJgd = flowOf("63402450", p);
            Double qMg = qJgd == null ? null : qJgd * 2;
            table32Rows.add(new String[] {
                    p,
                    fq(qSong),
                    fq(qXzx), flowPct(qXzx, qSong),
                    fq(qSjd), flowPct(qSjd, qSong),
                    fq(qMg), flowPct(qMg, qSong)
            });
        }

        // 文字
        data.addPlaceholder("XQKB_LL_ZONG", buildLlZong());
        data.addPlaceholder("XQKB_LL_UP", buildLlUp());
        data.addPlaceholder("XQKB_LL_ZHI", buildLlZhi());
        data.addPlaceholder("XQKB_LL_HD", buildLlHd());

        // 图
        String chartDir = templateFilePath + File.separator + getOutputDirName();
        Map<String, Map<String, Double>> periodChart = new LinkedHashMap<>();
        for (TideStationDef d : FLOW_STATIONS) {
            Map<String, Double> series = new LinkedHashMap<>();
            for (String p : PERIODS) {
                series.put(p, flowOf(d.stcd, p));
            }
            periodChart.put(d.name, series);
        }
        String c31 = SqkbChartUtils.generatePeriodFlowBarChart(periodChart,
                reportYear + "年平均流量对比图", chartDir);
        if (c31 != null) {
            data.addImage("XQKB_TU3_1", c31, "");
        }
        // 图3-2 松浦大桥：逐月流量柱 + 距平常年 / 距平上年 折线
        String c32 = SqkbChartUtils.generateMonthlyFlowComboChart(
                monthFlowWithYear("63401120"), cnMonthFlowWithYear("63401120"),
                lastYearMonthFlowWithYear("63401120"), String.valueOf(reportYear),
                String.valueOf(reportYear - 1), chartDir);
        if (c32 != null) {
            data.addImage("XQKB_TU3_2", c32, "");
        }
        // 图3-3 三支流堆叠柱 + 松浦大桥独立柱（堆叠顺序：泖港、三角渡、夏字圩）
        Map<String, Map<String, Double>> branch = new LinkedHashMap<>();
        branch.put("泖港（近似）", periodMapFor("63402450", 2.0));
        branch.put("夏字圩", periodMapFor("63402700", 1.0));
        branch.put("三角渡", periodMapFor("63402600", 1.0));
        String c33 = SqkbChartUtils.generateFlowStackedChart(branch,
                periodMapFor("63401120", 1.0),
                reportYear + "年黄浦江上游干支流流量对比图", chartDir);
        if (c33 != null) {
            data.addImage("XQKB_TU3_3", c33, "");
        }
        // 图3-4 黄渡：逐月流量柱 + 距平折线
        String c34 = SqkbChartUtils.generateMonthlyFlowComboChart(
                monthFlowWithYear("63405100"), cnMonthFlowWithYear("63405100"),
                lastYearMonthFlowWithYear("63405100"), String.valueOf(reportYear),
                String.valueOf(reportYear - 1), chartDir);
        if (c34 != null) {
            data.addImage("XQKB_TU3_4", c34, "");
        }
    }

    /** 逐月 + 全年 平均流量（当年） */
    private Map<String, Double> monthFlowWithYear(String stcd) {
        Map<String, Double> map = monthFlowOf(stcd);
        map.put("全年", flowOf(stcd, P_YEAR));
        return map;
    }

    /** 逐月 + 全年 常年平均流量 */
    private Map<String, Double> cnMonthFlowWithYear(String stcd) {
        Map<String, Double> map = new LinkedHashMap<>();
        Map<Integer, Double> m = cnFlowMap.get(stcd);
        for (int i = 1; i <= 12; i++) {
            map.put(i + "月", m == null ? null : m.get(i));
        }
        map.put("全年", cnFlowOf(stcd, P_YEAR));
        return map;
    }

    /** 逐月 + 全年 上年平均流量 */
    private Map<String, Double> lastYearMonthFlowWithYear(String stcd) {
        Map<String, Double> map = new LinkedHashMap<>();
        Map<Integer, Double> m = lastYearFlowMonthMap.get(stcd);
        List<Double> vals = new ArrayList<>();
        for (int i = 1; i <= 12; i++) {
            Double v = m == null ? null : m.get(i);
            map.put(i + "月", v);
            if (v != null) {
                vals.add(v);
            }
        }
        map.put("全年", vals.isEmpty() ? null : average(vals));
        return map;
    }

    /** 时段 → 流量（可乘系数，如泖港=蒋古渡×2） */
    private Map<String, Double> periodMapFor(String stcd, double multiplier) {
        Map<String, Double> map = new LinkedHashMap<>();
        for (String p : PERIODS) {
            Double v = flowOf(stcd, p);
            map.put(p, v == null ? null : v * multiplier);
        }
        return map;
    }

    /** 上年逐月平均流量 */
    private void loadLastYearFlow(int lastYear) {
        lastYearFlowMonthMap.clear();
        List<String> stcds = new ArrayList<>();
        for (TideStationDef d : FLOW_STATIONS) {
            stcds.add(d.stcd);
        }
        Map<String, List<ST_RVAV_RPojo>> byStcd = new HashMap<>();
        try {
            List<ST_RVAV_RPojo> list = rvavRData.selectCompareList(stcds, "1",
                    lastYear + "-01-01 00:00:00", lastYear + "-12-31 23:59:59");
            if (list != null) {
                for (ST_RVAV_RPojo p : list) {
                    if (p.getSTCD() != null && p.getIDTM() != null) {
                        byStcd.computeIfAbsent(p.getSTCD(), k -> new ArrayList<>()).add(p);
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        for (String stcd : stcds) {
            Map<Integer, Double> monthAvg = new LinkedHashMap<>();
            for (int m : YEAR_MONTHS) {
                monthAvg.put(m, mean(rvavDailyInMonth(byStcd.get(stcd), m)));
            }
            lastYearFlowMonthMap.put(stcd, monthAvg);
        }
    }

    private void loadFlow() {
        List<String> stcds = new ArrayList<>();
        for (TideStationDef d : FLOW_STATIONS) {
            stcds.add(d.stcd);
        }
        Map<String, List<ST_RVAV_RPojo>> rvavByStcd = new HashMap<>();
        try {
            List<ST_RVAV_RPojo> list = rvavRData.selectCompareList(stcds, "1", yearStime, yearEtime);
            if (list != null) {
                for (ST_RVAV_RPojo p : list) {
                    if (p.getSTCD() != null && p.getIDTM() != null) {
                        rvavByStcd.computeIfAbsent(p.getSTCD(), k -> new ArrayList<>()).add(p);
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        Map<String, List<ST_FLOW_RPojo>> flowByStcd = new HashMap<>();
        try {
            List<ST_FLOW_RPojo> list = flowRData.selectDayAvgSane(stcds, yearStime, yearEtime, MAX_SANE_Q);
            if (list != null) {
                for (ST_FLOW_RPojo p : list) {
                    if (p.getSTCD() != null && p.getTM() != null) {
                        flowByStcd.computeIfAbsent(p.getSTCD(), k -> new ArrayList<>()).add(p);
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        flowPeriodMap.clear();
        flowMonthMap.clear();
        for (TideStationDef d : FLOW_STATIONS) {
            Map<Integer, List<Double>> monthVals = new LinkedHashMap<>();
            for (int m : YEAR_MONTHS) {
                List<Double> vals = rvavDailyInMonth(rvavByStcd.get(d.stcd), m);
                if (vals.isEmpty()) {
                    vals = flowDailyInMonth(flowByStcd.get(d.stcd), m);
                }
                monthVals.put(m, vals);
            }
            Map<Integer, Double> monthAvg = new LinkedHashMap<>();
            for (int m : YEAR_MONTHS) {
                monthAvg.put(m, mean(monthVals.get(m)));
            }
            flowMonthMap.put(d.stcd, monthAvg);
            Map<String, Double> periodAvg = new LinkedHashMap<>();
            for (String p : new String[] { P_PRE, P_FLOOD, P_POST }) {
                List<Double> vals = new ArrayList<>();
                for (int m : monthsOfPeriod(p)) {
                    if (monthAvg.get(m) != null) {
                        vals.add(monthAvg.get(m));
                    }
                }
                periodAvg.put(p, mean(vals));
            }
            List<Double> yearVals = new ArrayList<>();
            for (int m : YEAR_MONTHS) {
                if (monthAvg.get(m) != null) {
                    yearVals.add(monthAvg.get(m));
                }
            }
            periodAvg.put(P_YEAR, mean(yearVals));
            flowPeriodMap.put(d.stcd, periodAvg);
        }
    }

    private void loadCnFlow() {
        cnFlowMap.clear();
        try {
            List<ST_MONTHAVG_RPojo> list = monthavgRData.selectList(null, TYPE_AVG_FLOW, null);
            if (list == null) {
                return;
            }
            for (ST_MONTHAVG_RPojo p : list) {
                if (p.getSTCD() == null || p.getMONTH() == null || p.getAVGZ() == null) {
                    continue;
                }
                cnFlowMap.computeIfAbsent(p.getSTCD(), k -> new HashMap<>()).put(p.getMONTH(), p.getAVGZ());
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private Double cnFlowOf(String stcd, String period) {
        Map<Integer, Double> m = cnFlowMap.get(stcd);
        if (m == null) {
            return null;
        }
        List<Double> vals = new ArrayList<>();
        for (int month : monthsOfPeriod(period)) {
            if (m.get(month) != null) {
                vals.add(m.get(month));
            }
        }
        return vals.isEmpty() ? null : average(vals);
    }

    private Double flowOf(String stcd, String period) {
        Map<String, Double> m = flowPeriodMap.get(stcd);
        return m == null ? null : m.get(period);
    }

    private Map<String, Double> monthFlowOf(String stcd) {
        Map<String, Double> map = new LinkedHashMap<>();
        Map<Integer, Double> m = flowMonthMap.get(stcd);
        for (int i = 1; i <= 12; i++) {
            map.put(i + "月", m == null ? null : m.get(i));
        }
        return map;
    }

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
            try {
                if (Integer.parseInt(p.getIDTM().substring(5, 7)) == month) {
                    vals.add(p.getAVQ());
                }
            } catch (Exception ignore) {
            }
        }
        return vals;
    }

    private List<Double> flowDailyInMonth(List<ST_FLOW_RPojo> rows, int month) {
        List<Double> vals = new ArrayList<>();
        if (rows == null) {
            return vals;
        }
        for (ST_FLOW_RPojo p : rows) {
            if (p.getTM() == null || p.getTM().length() < 7 || p.getQ() == null) {
                continue;
            }
            try {
                if (Integer.parseInt(p.getTM().substring(5, 7)) == month) {
                    vals.add(p.getQ());
                }
            } catch (Exception ignore) {
            }
        }
        return vals;
    }

    private String buildLlZong() {
        Double qSong = flowOf("63401120", P_YEAR);
        Double qHd = flowOf("63405100", P_YEAR);
        Double cnSong = cnFlowOf("63401120", P_YEAR);
        Double cnHd = cnFlowOf("63405100", P_YEAR);
        StringBuilder sb = new StringBuilder("黄浦江来水总体");
        sb.append(chengWord(qSong, cnSong)).append("，黄浦江干流松浦大桥站全年平均流量")
                .append(fq(qSong)).append("m3/s");
        if (cnSong != null) {
            sb.append("，比常年").append(pctWord(qSong, cnSong, true));
        }
        sb.append("。苏州河黄渡站全年平均流量").append(fq(qHd)).append("m3/s");
        Double water = flowWater(qHd, 365);
        if (water != null) {
            sb.append("，折合水量").append(df2.format(water)).append("亿m3");
        }
        if (cnHd != null) {
            sb.append("，比常年").append(pctWord(qHd, cnHd, false));
        }
        sb.append("。详见表3-1，图3-1。");
        return sb.toString();
    }

    private String buildLlUp() {
        Double q = flowOf("63401120", P_YEAR);
        Double cn = cnFlowOf("63401120", P_YEAR);
        StringBuilder sb = new StringBuilder("黄浦江上游来水总体");
        sb.append(chengWord(q, cn)).append("，黄浦江干流松浦大桥站全年平均流量为")
                .append(fq(q)).append("m3/s");
        Double water = flowWater(q, 365);
        if (water != null) {
            sb.append("，折合水量").append(df2.format(water)).append("亿m3");
        }
        if (cn != null) {
            sb.append("，比常年").append(pctWord(q, cn, false));
        }
        Double pre = flowOf("63401120", P_PRE);
        Double flood = flowOf("63401120", P_FLOOD);
        Double post = flowOf("63401120", P_POST);
        sb.append("，如图3-2。汛前、汛期、汛后平均流量分别为").append(fq(pre)).append("m3/s、")
                .append(fq(flood)).append("m3/s、").append(fq(post)).append("m3/s");
        List<String> devs = new ArrayList<>();
        Double cnPre = cnFlowOf("63401120", P_PRE);
        Double cnFlood = cnFlowOf("63401120", P_FLOOD);
        Double cnPost = cnFlowOf("63401120", P_POST);
        if (cnPre != null) {
            devs.add(pctWord(pre, cnPre, false));
        }
        if (cnFlood != null) {
            devs.add(pctWord(flood, cnFlood, false));
        }
        if (cnPost != null) {
            devs.add(pctWord(post, cnPost, false));
        }
        if (!devs.isEmpty()) {
            sb.append("，比常年").append(String.join("、", devs));
        }
        sb.append("。");
        return sb.toString();
    }

    private String buildLlZhi() {
        Double qSong = flowOf("63401120", P_YEAR);
        Double qXzx = flowOf("63402700", P_YEAR);
        Double qSjd = flowOf("63402600", P_YEAR);
        Double qJgd = flowOf("63402450", P_YEAR);
        Double qMg = qJgd == null ? null : qJgd * 2;
        Double sum = (qXzx == null || qSjd == null || qMg == null) ? null : qXzx + qSjd + qMg;
        StringBuilder sb = new StringBuilder("黄浦江上游三条支流平均流量分别为，夏字圩站（斜塘）")
                .append(fq(qXzx)).append("m3/s、三角渡站（园泄泾）").append(fq(qSjd))
                .append("m3/s、泖港站").append(fq(qMg))
                .append("m3/s（大泖港，其流量采用蒋古渡流量两倍为近似值），三支流量总和为")
                .append(fq(sum)).append("m3/s");
        if (sum != null && qSong != null && qSong > 0) {
            double pct = (qSong - sum) / qSong * 100;
            sb.append("，比干流松浦大桥平均流量").append(pct >= 0 ? "少" : "多")
                    .append(df0.format(Math.abs(pct))).append("%");
        }
        sb.append("。三支流量全年占比分别为");
        sb.append(flowPctNoSign(qXzx, qSong)).append(":").append(flowPctNoSign(qSjd, qSong)).append(":")
                .append(flowPctNoSign(qMg, qSong)).append("，详见表3-2、图3-3。");
        return sb.toString();
    }

    private String buildLlHd() {
        Double q = flowOf("63405100", P_YEAR);
        Double cn = cnFlowOf("63405100", P_YEAR);
        StringBuilder sb = new StringBuilder("苏州河上游黄渡站平均流量").append(fq(q)).append("m3/s");
        Double water = flowWater(q, 365);
        if (water != null) {
            sb.append("，折合水量").append(df2.format(water)).append("亿m3");
        }
        if (cn != null) {
            sb.append("，比常年").append(pctWord(q, cn, false));
        }
        sb.append("。如图3-4。汛前、汛期、汛后平均流量分别为")
                .append(fq(flowOf("63405100", P_PRE))).append("m3/s、")
                .append(fq(flowOf("63405100", P_FLOOD))).append("m3/s、")
                .append(fq(flowOf("63405100", P_POST))).append("m3/s");
        List<String> devs = new ArrayList<>();
        for (String p : new String[] { P_PRE, P_FLOOD, P_POST }) {
            Double c = cnFlowOf("63405100", p);
            if (c != null) {
                devs.add(pctWord(flowOf("63405100", p), c, false));
            }
        }
        if (!devs.isEmpty()) {
            sb.append("，比常年").append(String.join("、", devs));
        }
        sb.append("。");
        return sb.toString();
    }

    // ===================== 总体情况 =====================

    private void buildZongtiSection(ReportData data) {
        double cityAvg = avgOf(annualStationSum);
        StringBuilder sb = new StringBuilder();
        sb.append(reportYear).append("年，本市呈现出“降水").append(compareWord(cityAvg, cnAnnualRain))
                .append("、潮水位总体平稳、黄浦江来水")
                .append(chengWord(flowOf("63401120", P_YEAR), cnFlowOf("63401120", P_YEAR)))
                .append("”的特点。");
        // 一是降水
        sb.append("一是年降水量").append(compareWord(cityAvg, cnAnnualRain))
                .append("，全年降水量").append(df.format(cityAvg)).append("mm，比常年")
                .append(pctDesc(cityAvg, cnAnnualRain));
        int storm = countStormDays(null);
        int da = countDaysByLevel(100, 200, null);
        sb.append("。全年共发生暴雨及以上").append(storm).append("场");
        if (da > 0) {
            sb.append("，其中大暴雨").append(da).append("场");
        }
        sb.append("。");
        // 二是潮位
        sb.append("二是潮水位总体平稳");
        List<Double> tideDiffs = concat(yearDiffs(TS_GL), yearDiffs(TS_HPJ));
        sb.append("，沿江沿海及黄浦江代表站年平均高潮位").append(rangeDesc(tideDiffs));
        int overHist = 0;
        for (TideStationDef d : TS_HPJ) {
            TideTjPojo p = tideYearMap.get(d.stcd);
            if (p != null && p.getMAXZ() != null && p.getIVHZ() != null && p.getMAXZ() >= p.getIVHZ()) {
                overHist++;
            }
        }
        if (overHist > 0) {
            sb.append("，").append(overHist).append("个代表站年最高潮位超历史记录");
        }
        sb.append("。");
        // 三是来水
        sb.append("三是黄浦江来水").append(chengWord(flowOf("63401120", P_YEAR), cnFlowOf("63401120", P_YEAR)))
                .append("，苏州河来水").append(chengWord(flowOf("63405100", P_YEAR), cnFlowOf("63405100", P_YEAR)))
                .append("。黄浦江干流松浦大桥站平均流量").append(fq(flowOf("63401120", P_YEAR)))
                .append("m3/s。苏州河黄渡站平均流量").append(fq(flowOf("63405100", P_YEAR))).append("m3/s。");
        data.addPlaceholder("XQKB_ZONGTI", sb.toString());
    }

    // ===================== 五、预警 =====================

    private void buildYjqkSection(ReportData data) {
        try {
            int[] cur = countResponses(reportYear);
            int[] last = countResponses(reportYear - 1);
            int total = cur[0], totalLast = last[0];
            List<String> parts = new ArrayList<>();
            for (int i = 0; i < YJ_LEVELS.length; i++) {
                if (cur[i + 1] > 0) {
                    parts.add(YJ_LEVELS[i] + "级" + cur[i + 1] + "次");
                }
            }
            StringBuilder sb = new StringBuilder();
            sb.append(reportYear).append("年，市防汛指挥部");
            if (total == 0) {
                sb.append("未启动防汛防台应急响应。");
            } else {
                sb.append("共启动防汛防台应急响应行动").append(total).append("次");
                if (totalLast > 0) {
                    sb.append("（上年共响应").append(totalLast).append("次）");
                }
                if (!parts.isEmpty()) {
                    sb.append("，其中").append(String.join("、", parts));
                }
                sb.append("。");
            }
            data.addPlaceholder("XQKB_YJQK", sb.toString());
        } catch (Exception e) {
            e.printStackTrace();
            data.addPlaceholder("XQKB_YJQK", "");
        }
    }

    /** 返回 [总数, Ⅰ, Ⅱ, Ⅲ, Ⅳ] */
    private int[] countResponses(int year) {
        int[] r = new int[5];
        try {
            List<EmergencyResponseInfoPojo> list = emergencyResponseData.selectStageByTime(
                    year + "-01-01 00:00:00", year + "-12-31 23:59:59");
            if (list == null) {
                return r;
            }
            for (EmergencyResponseInfoPojo p : list) {
                if (!YJ_CITY_DEPT.equals(p.getDEPTWX()) || !YJ_STAGE_START.equals(p.getSIGNAL_STAGE())) {
                    continue;
                }
                String level = normalizeYjLevel(p.getSIGNAL_LEVEL());
                if (level != null) {
                    for (int i = 0; i < YJ_LEVELS.length; i++) {
                        if (YJ_LEVELS[i].equals(level)) {
                            r[i + 1]++;
                            r[0]++;
                            break;
                        }
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return r;
    }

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
                return s;
            }
        }
        return null;
    }

    // ===================== 填模板 =====================

    @Override
    protected void fillTemplate(XWPFDocument doc, ReportData data) throws Exception {
        DocxReplaceUtil.replaceText(doc, data.getPlaceholders());

        if (data.getImages() != null) {
            for (Map.Entry<String, ReportData.ImageInfo> e : data.getImages().entrySet()) {
                // 年报图统一按版心宽度插入（约 433pt = 5,500,000 EMU），比默认 360pt 更大更清楚
                DocxReplaceUtil.replaceImage(doc, e.getKey(), e.getValue().getPath(),
                        e.getValue().getCaption(), 5500000, 3600000);
            }
        }

        fillTable11(doc);
        fillTable21(doc);
        fillTable22(doc);
        fillTable23(doc);
        fillTable31(doc);
        fillTable32(doc);

        styleSubheading(doc, "（三）");
        styleSubheading(doc, "（四）");

        removeUnresolvedPlaceholders(doc);
        DocxReplaceUtil.disableAsianAutoSpace(doc);
        DocxReplaceUtil.forceHeaderFooterFont(doc, "宋体");
        DocxReplaceUtil.forceNumberFont(doc, "Times New Roman");
    }

    /** 表1-1：6 列，数据行从第 1 行开始；多出的模板行清空 */
    private void fillTable11(XWPFDocument doc) {
        fillRowsAll(doc, 0, 1, table11Rows);
        clearRowsFrom(doc, 0, 1 + table11Rows.size());
    }

    /** 表2-1：9 列，首列区域 vMerge，只有 restart 行写区域 */
    private void fillTable21(XWPFDocument doc) {
        fillRowsWithVMerge(doc, 1, 1, table21Rows);
    }

    /** 表2-2：9 列，无合并 */
    private void fillTable22(XWPFDocument doc) {
        fillRowsAll(doc, 2, 1, table22Rows);
    }

    /** 表2-3：9 列，首列水利片 vMerge */
    private void fillTable23(XWPFDocument doc) {
        fillRowsWithVMerge(doc, 3, 1, table23Rows);
    }

    /** 表3-1：5 列 */
    private void fillTable31(XWPFDocument doc) {
        fillRowsAll(doc, 4, 1, table31Rows);
    }

    /** 表3-2：8 列，数据从第 2 行开始 */
    private void fillTable32(XWPFDocument doc) {
        fillRowsAll(doc, 5, 2, table32Rows);
    }

    private void fillRowsAll(XWPFDocument doc, int tableIndex, int startRow, List<String[]> rows) {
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
            for (int j = 0; j < vals.length && j < cells.size(); j++) {
                setCellTextByCT(cells.get(j), nvl(vals[j]));
            }
        }
    }

    /** 首列 vMerge 的表：continue 单元格不清空，其余列照常覆盖 */
    private void fillRowsWithVMerge(XWPFDocument doc, int tableIndex, int startRow, List<String[]> rows) {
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
            boolean skipFirst = isMergeContinue(cells.get(0));
            for (int j = 0; j < vals.length && j < cells.size(); j++) {
                if (j == 0 && skipFirst) {
                    continue;
                }
                setCellTextByCT(cells.get(j), nvl(vals[j]));
            }
        }
    }

    private void clearRowsFrom(XWPFDocument doc, int tableIndex, int fromRow) {
        List<XWPFTable> tables = doc.getTables();
        if (tableIndex >= tables.size()) {
            return;
        }
        List<CTRow> trList = tables.get(tableIndex).getCTTbl().getTrList();
        for (int r = fromRow; r < trList.size(); r++) {
            for (CTTc tc : trList.get(r).getTcList()) {
                setCellTextByCT(tc, "");
            }
        }
    }

    /** （三）（四）小标题：加粗、楷体、小三（setFontSize(15) = 15pt = 小三） */
    private void styleSubheading(XWPFDocument doc, String prefix) {
        for (XWPFParagraph p : doc.getParagraphs()) {
            String text = p.getText();
            if (text == null || !text.trim().startsWith(prefix)) {
                continue;
            }
            for (XWPFRun r : p.getRuns()) {
                r.setBold(true);
                r.setFontSize(15);
                CTRPr rPr = r.getCTR().isSetRPr() ? r.getCTR().getRPr() : r.getCTR().addNewRPr();
                CTFonts fonts = rPr.isSetRFonts() ? rPr.getRFonts() : rPr.addNewRFonts();
                fonts.setAscii("楷体");
                fonts.setHAnsi("楷体");
                fonts.setEastAsia("楷体");
                fonts.setCs("楷体");
            }
        }
    }

    /** 删掉仍带 $XQKB_ 的段落（图片未生成等情况下避免占位符残留） */
    private void removeUnresolvedPlaceholders(XWPFDocument doc) {
        List<org.apache.poi.xwpf.usermodel.XWPFParagraph> paragraphs =
                new ArrayList<>(doc.getParagraphs());
        List<Integer> positions = new ArrayList<>();
        for (org.apache.poi.xwpf.usermodel.XWPFParagraph p : paragraphs) {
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

    private boolean isMergeContinue(CTTc tc) {
        CTTcPr pr = tc.getTcPr();
        if (pr == null) {
            return false;
        }
        CTVMerge vm = pr.getVMerge();
        if (vm == null) {
            return false;
        }
        // val 缺省或 "continue" 表示延续
        return vm.getVal() == null || "continue".equals(String.valueOf(vm.getVal()));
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

    // ===================== 工具方法 =====================

    private double avgOf(Map<String, Double> map) {
        if (map == null || map.isEmpty()) {
            return 0.0;
        }
        double sum = 0;
        int cnt = 0;
        for (Double v : map.values()) {
            if (v != null) {
                sum += v;
                cnt++;
            }
        }
        return cnt > 0 ? sum / cnt : 0.0;
    }

    private double average(List<Double> vals) {
        if (vals == null || vals.isEmpty()) {
            return Double.NaN;
        }
        double sum = 0;
        for (double v : vals) {
            sum += v;
        }
        return sum / vals.size();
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

    private Double cnAvgHigh(String stcd, int[] months) {
        String cnStcd = CN_STCD_ALIAS.getOrDefault(stcd, stcd);
        Map<Integer, Double> m = cnHighMap.get(cnStcd);
        if (m == null) {
            return null;
        }
        double sum = 0;
        int cnt = 0;
        for (int month : months) {
            if (m.get(month) != null) {
                sum += m.get(month);
                cnt++;
            }
        }
        return cnt > 0 ? sum / cnt : null;
    }

    private Double avgHigh(TideTjPojo p) {
        if (p == null) {
            return null;
        }
        return p.getAVGHZ() != null ? p.getAVGHZ() : p.getAVGZ();
    }

    private Double avgLevel(TideTjPojo p) {
        if (p == null) {
            return null;
        }
        return p.getAVGZ() != null ? p.getAVGZ() : p.getAVGHZ();
    }

    private String f2(Double v) {
        return v == null ? "/" : df2.format(v);
    }

    private String fq(Double v) {
        if (v == null) {
            return "/";
        }
        if (Math.abs(v) >= 100) {
            return df0.format(v);
        }
        return df.format(v);
    }

    private String flowPct(Double v, Double base) {
        if (v == null || base == null || base == 0) {
            return "/";
        }
        return df0.format(v / base * 100) + "%";
    }

    private String flowPctNoSign(Double v, Double sum) {
        if (v == null || sum == null || sum == 0) {
            return "0";
        }
        return df0.format(v / sum * 100);
    }

    private Double flowWater(Double q, int days) {
        if (q == null) {
            return null;
        }
        return q * days * 86400 / 1e8;
    }

    private String exceedDesc(TideTjPojo p) {
        if (p == null || p.getMAXZ() == null || p.getWRZ() == null) {
            return "/";
        }
        double fd = p.getMAXZ() - p.getWRZ();
        return fd > 0 ? df2.format(fd) : "/";
    }

    private String countDesc(Integer v) {
        return v == null ? "/" : String.valueOf(v);
    }

    private String fmtTideTime(String tm) {
        if (tm == null || tm.length() < 10) {
            return "/";
        }
        try {
            SimpleDateFormat in = new SimpleDateFormat(tm.length() >= 19 ? "yyyy-MM-dd HH:mm:ss" : "yyyy-MM-dd HH:mm");
            SimpleDateFormat out = new SimpleDateFormat("yyyy/M/d H:mm");
            return out.format(in.parse(tm.length() >= 19 ? tm : tm + ":00"));
        } catch (Exception e) {
            return tm;
        }
    }

    private String formatMDash(String tm) {
        if (tm == null || tm.length() < 10) {
            return "/";
        }
        try {
            int m = Integer.parseInt(tm.substring(5, 7));
            int d = Integer.parseInt(tm.substring(8, 10));
            return m + "月" + d + "日";
        } catch (Exception e) {
            return tm;
        }
    }

    private String formatMDay(String day) {
        if (day == null || day.length() < 10) {
            return day != null ? day : "";
        }
        try {
            int m = Integer.parseInt(day.substring(5, 7));
            int d = Integer.parseInt(day.substring(8, 10));
            return m + "月" + d + "日";
        } catch (Exception e) {
            return day;
        }
    }

    private String format60MinWindow(String startTime) {
        if (startTime == null || startTime.length() < 16) {
            return startTime != null ? startTime : "";
        }
        try {
            SimpleDateFormat in = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            Date tm = in.parse(startTime.length() >= 19 ? startTime : startTime + ":00");
            Date begin = new Date(tm.getTime() - 5 * 60 * 1000L);
            Date end = new Date(tm.getTime() + 55 * 60 * 1000L);
            SimpleDateFormat md = new SimpleDateFormat("M月d日");
            SimpleDateFormat hm = new SimpleDateFormat("HH:mm");
            return md.format(begin) + hm.format(begin) + "-" + hm.format(end);
        } catch (Exception e) {
            return startTime;
        }
    }

    private String stationName(String stcd) {
        ST_STBPRP_BPojo p = stationMap.get(stcd);
        return p != null && p.getSTNM() != null ? p.getSTNM() : "";
    }

    /** 潮位站名：优先报表口径的短站名（客户样例「高桥」，DB 里是「高桥（二）」） */
    private String tideStationName(String stcd) {
        for (List<TideStationDef> list : Arrays.asList(TS_GL, TS_HPJ, TS_SLP)) {
            for (TideStationDef d : list) {
                if (d.stcd.equals(stcd)) {
                    return d.name;
                }
            }
        }
        TideTjPojo p = tideYearMap.get(stcd);
        if (p != null && p.getSTNM() != null && !p.getSTNM().isEmpty()) {
            return p.getSTNM();
        }
        return stcd;
    }

    private String stationFullName(String stcd) {
        if (stcd == null) {
            return "";
        }
        ST_STBPRP_BPojo p = stationMap.get(stcd);
        if (p == null) {
            return "";
        }
        String addv = stcdToAddvnm.getOrDefault(stcd, "");
        String stnm = p.getSTNM() == null ? "" : p.getSTNM();
        if (stnm.endsWith("站")) {
            stnm = stnm.substring(0, stnm.length() - 1);
        }
        return addv + stnm;
    }

    private String extremeStation(boolean max) {
        String best = null;
        double bestVal = max ? -1 : Double.MAX_VALUE;
        for (Map.Entry<String, Double> e : annualStationSum.entrySet()) {
            if (best == null || (max ? e.getValue() > bestVal : e.getValue() < bestVal)) {
                best = e.getKey();
                bestVal = e.getValue();
            }
        }
        return best;
    }

    private String monthLabel(int m1, int m2) {
        return m1 + "-" + m2 + "月";
    }

    /** 「偏多/偏少」 */
    private String compareWord(double cur, Double cn) {
        if (cn == null || cn <= 0) {
            return "持平";
        }
        if (Math.abs(cur - cn) / cn < 0.05) {
            return "与常年相当";
        }
        return cur > cn ? "偏多" : "偏少";
    }

    /** 「偏多三成 / 偏少7%」 */
    private String pctDesc(double cur, Double cn) {
        if (cn == null || cn <= 0) {
            return "与常年相当";
        }
        double pct = (cur - cn) / cn * 100;
        if (Math.abs(pct) < 5) {
            return "与常年基本持平";
        }
        return (pct > 0 ? "偏多" : "偏少") + df0.format(Math.abs(pct)) + "%";
    }

    /** pctWord：asCheng=true 时写「多三成」 */
    private String pctWord(Double cur, Double cn, boolean asCheng) {
        if (cur == null || cn == null || cn <= 0) {
            return "";
        }
        double pct = (cur - cn) / cn * 100;
        if (Math.abs(pct) < 5) {
            return "基本持平";
        }
        if (asCheng) {
            int cheng = (int) Math.rint(Math.abs(pct) / 10);
            if (cheng >= 1) {
                return (pct > 0 ? "偏多" : "偏少") + numToChinese(cheng) + "成";
            }
        }
        return (pct > 0 ? "偏多" : "偏少") + df0.format(Math.abs(pct)) + "%";
    }

    /** 「多25% / 少25%」（与上年比时用，不带「偏」） */
    private String pctWordShort(Double cur, Double cn) {
        if (cur == null || cn == null || cn <= 0) {
            return "";
        }
        double pct = (cur - cn) / cn * 100;
        if (Math.abs(pct) < 5) {
            return "基本持平";
        }
        return (pct > 0 ? "多" : "少") + df0.format(Math.abs(pct)) + "%";
    }

    private String chengWord(Double cur, Double cn) {
        if (cur == null || cn == null || cn <= 0) {
            return "与常年相当";
        }
        double pct = (cur - cn) / cn * 100;
        if (Math.abs(pct) < 5) {
            return "与常年相当";
        }
        return pct > 0 ? "偏多" : "偏少";
    }

    private String chaDesc(Double cur, Double cn) {
        if (cur == null || cn == null) {
            return "";
        }
        double diff = cur - cn;
        if (Math.abs(diff) < 0.05) {
            return "与多年均值相当";
        }
        return "比多年均值" + (diff > 0 ? "高" : "低") + df2.format(Math.abs(diff)) + "m";
    }

    private String rangeDesc(List<Double> diffs) {
        if (diffs == null || diffs.isEmpty()) {
            return "数据缺失";
        }
        double min = Collections.min(diffs);
        double max = Collections.max(diffs);
        if (min >= -0.05 && max <= 0.05) {
            return "与多年均值相当";
        }
        if (min > 0.05) {
            return "比多年均值高" + rangeNum(min, max);
        }
        if (max < -0.05) {
            return "比多年均值低" + rangeNum(Math.abs(max), Math.abs(min));
        }
        return "与多年均值相当（" + df2.format(min) + "~" + df2.format(max) + "m）";
    }

    private String rangeNum(double lo, double hi) {
        if (Math.abs(hi - lo) < 0.001) {
            return df2.format(lo) + "m";
        }
        return df2.format(lo) + "~" + df2.format(hi) + "m";
    }

    private List<Double> concat(List<Double> a, List<Double> b) {
        List<Double> list = new ArrayList<>();
        if (a != null) {
            list.addAll(a);
        }
        if (b != null) {
            list.addAll(b);
        }
        return list;
    }

    private String numToChinese(int n) {
        n = Math.abs(n);
        if (n >= 100) {
            return String.valueOf(n);
        }
        String[] digits = { "零", "一", "二", "三", "四", "五", "六", "七", "八", "九" };
        if (n < 10) {
            return digits[n];
        }
        int tens = n / 10;
        int ones = n % 10;
        return (tens == 1 ? "" : digits[tens]) + "十" + (ones == 0 ? "" : digits[ones]);
    }

    private double toDouble(String s) {
        try {
            return s == null || s.isEmpty() ? 0.0 : Double.parseDouble(s);
        } catch (Exception e) {
            return 0.0;
        }
    }

    private String nvl(String s) {
        return s == null ? "" : s;
    }

    // ===================== 降水量分布图（等值面外服） =====================

    /**
     * 调用等值面服务生成全年降水量分布图（图1-1）。
     *
     * <p>接口与汛期报同一套：POST {dzxmTraeApi}/multi-regions/image，返回 PNG。
     * 年雨量量级更高，色阶改成 0.01/800/1000/1200/1400。
     *
     * @return 图片文件名（相对 saveDir）；失败返回 null
     */
    private String fetchRainfallDistributionImage(Map<String, Double> stationSumMap,
            Map<String, ST_STBPRP_BPojo> stationMap, String saveDir) {
        org.apache.http.impl.client.CloseableHttpClient httpClient = null;
        org.apache.http.client.methods.CloseableHttpResponse response = null;
        java.io.FileOutputStream fos = null;
        try {
            if (dzxmTraeApi == null || dzxmTraeApi.isEmpty()) {
                return null;
            }
            List<Map<String, Object>> stationList = new ArrayList<>();
            for (Map.Entry<String, Double> entry : stationSumMap.entrySet()) {
                ST_STBPRP_BPojo station = stationMap.get(entry.getKey());
                if (station == null || station.getLTTD() == null || station.getLGTD() == null
                        || entry.getValue() == null) {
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
            requestBody.put("levels", Arrays.asList(0.01, 800.0, 1000.0, 1200.0, 1400.0));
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
            if (response.getStatusLine() == null
                    || response.getStatusLine().getStatusCode() != 200) {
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
            String fileName = "annual_rain_distribution_" + System.currentTimeMillis() + ".png";
            String filePath = saveDir + File.separator + fileName;
            fos = new java.io.FileOutputStream(filePath);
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
            if (firstLen < 8 || (head[0] & 0xFF) != 0x89 || head[1] != 'P' || head[2] != 'N'
                    || head[3] != 'G') {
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
            } catch (Exception ignore) {
            }
        }
    }

    // ===================== 内部结构 =====================

    private static class DailyRainResult {
        Map<String, Double> dayMaxMap = new LinkedHashMap<>();
        Map<String, Double> dayAvgMap = new LinkedHashMap<>();
        Map<String, String> dayMaxStationMap = new LinkedHashMap<>();
        Map<String, Map<String, Double>> dayStationRainMap = new LinkedHashMap<>();
    }
}
