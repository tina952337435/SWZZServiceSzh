package swzzmodeserver.workserver.report.generator;

import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.apache.poi.xwpf.usermodel.XWPFTableCell;
import org.apache.poi.xwpf.usermodel.XWPFTableRow;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTDecimalNumber;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTRow;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTTc;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTTcPr;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTTblWidth;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.STTblWidth;
import org.springframework.stereotype.Component;
import swzzmodeserver.tools.DocxReplaceUtil;
import swzzmodeserver.workserver.pojo.swzzflood.ST_MONTHAVG_RPojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_RIVER_RPojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_STBPRP_BPojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.TideTjPojo;
import swzzmodeserver.workserver.report.ReportRequest;

import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 水情月报（非汛期 / 枯季）生成器 —— 对齐 C# {@code XQYBFloodReportTextMONTHWordFXQ}。
 *
 * <p>非汛期月报是汛期月报的<b>简化版</b>：只保留封面 + 四节文字 + 太湖 + 一张水位代表站附表，
 * 没有图、没有逐场暴雨、没有表1/表2/表4/表5/长江中下游。模板 {@code FloodReportMonthFXQ.docx} 的
 * 15 个占位符：
 *
 * <pre>
 *   LOGOPIC / ZDGCPIC / XQKB_YEAR / XQKB_QIHAO / XQKB_TM / XQKB_TITLE   ← 封面
 *   XQYB_ZONGTI                                                        ← 一、总体情况
 *   XQKB_JSQK                                                          ← 二、降水情况
 *   XQKB_SWQKGL / XQKB_SWQKZLSZ / XQKB_SWQSLP / XQKB_SWQKTITLE         ← 三、潮（水）位情况
 *   XQKB_LL                                                            ← 四、流量
 *   XQKB_THJS                                                          ← 【太湖流域水雨情】
 *   XQKB_SWTJTILE + 附表                                               ← 附表
 * </pre>
 *
 * <p>客户样例（2026 年 1 月）没有「预警情况」章节，模板里对应段落已删除，所以非汛期不输出预警——
 * 汛期月报的预警章节仍然是走 {@link MonthlyWaterReportGenerator#buildYjqkText}。
 *
 * <p>复用关系（汛期月报已实现，非汛期直接沿用，保证同一月份的两种报表口径一致）：
 * <ul>
 *   <li>潮（水）位三段详述 → {@link MonthlyWaterReportGenerator#buildSwqkText}</li>
 *   <li>四、流量 → {@link MonthlyWaterReportGenerator#buildLlText}</li>
 *   <li>雨量站 / 站点信息 / 日降水 / 多年平均 → 父类的查询方法</li>
 *   <li>附表数据 → {@link MonthlyWaterReportGenerator#buildTideTable}（9 列），
 *       再转成客户样例的 10 列布局（多一列「片名」），由本类的
 *       {@link #buildTideTableFxq} / {@link #fillTable3Fxq} 负责</li>
 * </ul>
 *
 * <p>新写的只有：总体情况、降水情况、太湖（面雨量留空 + 水位填实）三处文案，口径按 C#
 * {@code getXQYB_ZONGTIFXQ} / {@code getXQYB_JSQKNew} 与客户 2026 年 1 月样例。
 *
 * <p>对外只有一种报表类型「水情月报」：前端传「水情月报」+ stime，控制器按月份
 * （1-5 月、10-12 月为非汛期）自动用本模板生成，入库类型和期号也与汛期共用一套。
 */
@Component
public class MonthlyWaterReportFXQGenerator extends MonthlyWaterReportGenerator {

    /** 流量代表站：松浦大桥 / 黄渡（与 {@code buildLlText} 一致） */
    private static final String STCD_SONGPubMedGQIAO = "63401120";
    private static final String STCD_HUANGDU = "63405100";

    /**
     * 非汛期提示占位符：C# 版会把 LOGOPIC（左上角logo）和 ZDGCPIC（签发的盖章）换成图片，
     * 当前系统没有这两张图，这里替换成空串，避免模板里的 $LOGOPIC$ / $ZDGCPIC$ 字面量留在正式稿上，
     * 客户在 OnlyOffice 里补图即可。
     */
    private static final String LOGOPIC_PLACEHOLDER = "";

    /**
     * 附表 10 列列宽（客户样例 tblGrid 1199,1012,868,868,867,802,1224,875,734,868，sum 9317，
     * 等比缩到本项目版心 {@code TABLE_TOTAL_W}=8306）。
     * 列序：区域 / 片名 / 站点 / 河流 / 区 / 月最高 / 月最高日期 / 月平均 / 警戒 / 超警数。
     */
    private static final int[] W_TABLE3_FXQ = { 1069, 902, 774, 774, 773, 715, 1091, 780, 654, 774 };

    /** 水利片那一段的「区域」列取这个值（样例里分组行写「水利片」，片名另占一列） */
    private static final String SLP_GROUP_NAME = "水利片";

    /** 分组列（区域 / 片名）的列下标 */
    private static final int COL_REGION = 0;
    private static final int COL_PIAN = 1;

    /**
     * 生成器内部用的类型名，只用于在 Spring 注入的生成器列表里定位本类。
     *
     * <p>对外<b>不暴露</b>这个类型：前端统一按「水情月报」请求，控制器用 {@link #isNonFloodSeason}
     * 按月自动切到本生成器；入库 / 期号也统一记成「水情月报」（见 {@link #resolveRecordType}）。
     */
    @Override
    public String getReportType() {
        return "水情月报非汛期";
    }

    /**
     * 上海汛期是 6-9 月，1-5 月和 10-12 月为非汛期。
     *
     * <p>前端选「水情月报」时，控制器靠这个判断自动切到非汛期模板，不用再单独传一个报表类型
     * （见 {@code ReportGeneratorController#resolveGenerator}）。stime 缺失或格式不对时按汛期处理，
     * 也就是退回完整的汛期月报，不会静默生成一份简化稿。
     *
     * @param stime "yyyy-MM-dd..." 或 "yyyy-MM"
     */
    public static boolean isNonFloodSeason(String stime) {
        if (stime == null || stime.length() < 7) {
            return false;
        }
        try {
            int m = Integer.parseInt(stime.substring(5, 7));
            return m <= 5 || m >= 10;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    @Override
    protected String getTemplateName() {
        return "FloodReportMonthFXQ.docx";
    }

    /**
     * 与汛期月报同一个输出目录：入库类型都是「水情月报」，按 XQKB_TYPE 反查文件时也只能落到这一个目录
     * （见 {@code ReportGeneratorController#buildFilePath}）。
     */
    @Override
    protected String getOutputDirName() {
        return "monthly_water";
    }

    /**
     * 入库类型固定「水情月报」——前端只传「水情月报」，控制器按 stime 月份切到本生成器
     * （见 {@link #isNonFloodSeason}）。两种模板共用一套期号、同一个 XQKB_TYPE，期号连续排。
     */
    @Override
    protected String resolveRecordType(ReportRequest params) {
        return "水情月报";
    }

    // ===================== 数据提取 =====================

    @Override
    protected ReportData extractData(ReportRequest params) throws Exception {
        String stime = params.getStime();
        String nowYear = new SimpleDateFormat("yyyy").format(new Date());
        String year = (stime != null && stime.length() >= 7) ? stime.substring(0, 4) : nowYear;
        String month = (stime != null && stime.length() >= 7) ? stime.substring(5, 7).replaceFirst("^0+", "") : "1";
        int m = Integer.parseInt(month);

        ReportData data = new ReportData();
        int qihao = calculateNextQihao(params);

        // ---- 封面（标题用「水雨情概况」，与 C# FXQ 一致：年份后有一个空格）----
        String title = year + "年 " + month + "月上海地区水雨情概况";
        data.setTitle(title);
        data.addPlaceholder("LOGOPIC", LOGOPIC_PLACEHOLDER);
        data.addPlaceholder("ZDGCPIC", LOGOPIC_PLACEHOLDER);
        data.addPlaceholder("XQKB_YEAR", year);
        data.addPlaceholder("XQKB_QIHAO", String.valueOf(qihao));
        data.addPlaceholder("XQKB_TM", new SimpleDateFormat("yyyy年M月d日").format(new Date()));
        data.addPlaceholder("XQKB_TITLE", title);

        // ---- 雨量站 + 站点信息 + 雨量统计 ----
        List<String> stcdList = getRainStcdList();
        Map<String, ST_STBPRP_BPojo> stationMap = new HashMap<>();
        Map<String, String> stcdToAddvnm = buildStationMaps(stcdList, stationMap);

        Map<String, Double> stationSumMap = queryMonthRain(stcdList, year, month);   // 站码 → 月雨量
        Map<String, Double> manyYearAreaMap = queryManyYearAreaRain(month);          // 分区/全市常年同期
        DailyRainResult dailyRain = queryDailyRain(stcdList, year, month);

        double cityAvgDrp = 0;
        int cnt = 0;
        for (double v : stationSumMap.values()) {
            cityAvgDrp += v;
            cnt++;
        }
        if (cnt > 0) {
            cityAvgDrp /= cnt;
        }
        Double cityManyYearAvg = manyYearAreaMap.get("全市");

        // ---- 一、总体情况 ----
        data.addPlaceholder("XQYB_ZONGTI",
                buildZongtiText(year, m, cityAvgDrp, cityManyYearAvg));

        // ---- 二、降水情况 ----
        data.addPlaceholder("XQKB_JSQK",
                buildJsqkText(year, m, cityAvgDrp, cityManyYearAvg, stationSumMap, manyYearAreaMap,
                        stationMap, stcdToAddvnm, dailyRain));

        // ---- 三、潮（水）位情况：复用汛期三段（第 0 段是汛期专用的区域汇总，非汛期不用）----
        String[] swqk = buildSwqkText(year, month);
        data.addPlaceholder("XQKB_SWQKGL", swqk[1]);
        data.addPlaceholder("XQKB_SWQKZLSZ", swqk[2]);
        data.addPlaceholder("XQKB_SWQSLP", swqk[3]);
        data.addPlaceholder("XQKB_SWQKTITLE", month + "月，上海地区水位代表站潮（水）位统计详见附表。");

        // ---- 四、流量（松浦大桥 + 黄渡）----
        data.addPlaceholder("XQKB_LL", buildLlText(year, month));

        // ---- 【太湖流域水雨情】----
        data.addPlaceholder("XQKB_THJS", buildThjsText(year, m));

        // ---- 附表：上海地区水位代表站统计表（汛期表3 的同一份数据，转成客户样例的 10 列）----
        data.addPlaceholder("XQKB_SWTJTILE", month + "月上海地区水位代表站统计表");
        data.setTable3Data(buildTideTableFxq(year, month));

        return data;
    }

    @Override
    protected void fillTemplate(XWPFDocument doc, ReportData data) throws Exception {
        DocxReplaceUtil.replaceText(doc, data.getPlaceholders());

        // 附表（模板里唯一的表格，表头 9 格已跨好列，数据行由 fillTable3Fxq 逐行新增 + 区域/片名列竖向合并）
        if (data.getTable3Data() != null && !data.getTable3Data().isEmpty()) {
            fillTable3Fxq(doc, 0, data.getTable3Data());
            centerTable(doc, 0);
            setTableFontAndBold(doc.getTables().get(0));
            // 先按 10 个 grid 列设 fixed 布局，再按每格实际跨的列数重算 tcW
            // （分组行的「站点」跨 2 列，不能直接按下标取列宽）
            setTableFixedWidth(doc.getTables().get(0), W_TABLE3_FXQ);
            fixFxqCellWidths(doc.getTables().get(0));
        }

        // 与汛期月报同样的两处收尾：关自动间距、页脚页码字体写死，否则转 PDF 后数字间距偏大/页码变方框
        DocxReplaceUtil.disableAsianAutoSpace(doc);
        DocxReplaceUtil.forceHeaderFooterFont(doc, "宋体");
        // 数字/西文统一用新罗马（Times New Roman），中文保持宋体/仿宋（客户要求）
        DocxReplaceUtil.forceNumberFont(doc, "Times New Roman");
    }

    /**
     * 文件名对齐 C#：{报告年}年水情通报（{月} 月上海地区水情概况）_时间戳.docx
     * 注意年份取<b>报告所属年份</b>（stime 的年），不是当前年份——补生成往年月报时文件名才是对的。
     */
    @Override
    public String buildFileName(ReportRequest params, int qihao, ReportData data) {
        String stime = params.getStime();
        String year = (stime != null && stime.length() >= 4) ? stime.substring(0, 4)
                : new SimpleDateFormat("yyyy").format(new Date());
        String month = (stime != null && stime.length() >= 7) ? stime.substring(5, 7).replaceFirst("^0+", "") : "1";
        String timestamp = new SimpleDateFormat("yyyyMMddHHmmss").format(new Date());
        return year + "年水情通报（" + month + " 月上海地区水情概况）_" + timestamp + ".docx";
    }

    // ===================== 附表（10 列，客户样例布局） =====================

    /**
     * 附表数据：把父类 9 列的 {@link MonthlyWaterReportGenerator#buildTideTable} 转成客户样例的 10 列。
     *
     * <pre>
     *   分组行（沿江沿海…/黄浦江上游…）9 格：区域 / 站点(跨 2 列) / 河流 / 区 / 月最高 / 日期 / 月平均 / 警戒 / 超警数
     *   水利片行                      10 格：水利片 / 片名 / 站点 / 河流 / 区 / 月最高 / 日期 / 月平均 / 警戒 / 超警数
     * </pre>
     *
     * <p>父类里水利片行的第 0 列放的就是片名，这里把「区域」补成「水利片」、片名右移一列；
     * 分组行没有片名，保持 9 格（「站点」把片名那一列跨掉）。
     */
    private List<String[]> buildTideTableFxq(String year, String month) {
        List<String[]> base = buildTideTable(year, month);
        List<String[]> out = new ArrayList<>();
        for (String[] r : base) {
            boolean slp = !GROUP1_NAME.equals(r[0]) && !GROUP2_NAME.equals(r[0]);
            if (slp) {
                out.add(new String[] { SLP_GROUP_NAME, r[0], r[1], r[2], r[3], r[4], r[5], r[6], r[7], r[8] });
            } else {
                out.add(r);
            }
        }
        return out;
    }

    /**
     * 填附表：逐行新增单元格；分组值（区域、片名）相邻相同则竖向合并。
     *
     * <p>行内格数不齐：分组行 9 格（「站点」gridSpan=2），水利片行 10 格。
     * {@code createRow()} 建出来的格数取决于模板 tblGrid（10 列），所以缺的补、多的删。
     */
    private void fillTable3Fxq(XWPFDocument doc, int tableIndex, List<String[]> data) {
        List<XWPFTable> tables = doc.getTables();
        if (tableIndex >= tables.size()) {
            return;
        }
        XWPFTable table = tables.get(tableIndex);

        // 模板只有 1 行表头，数据行从第 1 行起新增
        for (String[] rowData : data) {
            boolean hasPian = rowData.length >= 10;
            int want = hasPian ? 10 : 9;

            XWPFTableRow row = table.createRow();
            while (row.getTableCells().size() < want) {
                row.addNewTableCell();
            }
            while (row.getTableCells().size() > want) {
                row.removeCell(row.getTableCells().size() - 1);
            }
            for (int j = 0; j < want; j++) {
                setCellText(row.getCell(j), rowData[j] != null ? rowData[j] : "");
            }
            if (!hasPian) {
                // 「站点」跨掉片名那一列，与表头一致
                setGridSpan(row.getCell(1), 2);
            }
        }

        // 区域列所有行都有；片名列只有水利片行有
        mergeColumn(table, data, COL_REGION, 9);
        mergeColumn(table, data, COL_PIAN, 10);
    }

    /**
     * 竖向合并某一列：相邻行的值相同就让后一行 continue 并清空文本，否则重启合并。
     *
     * @param minRowLen 该行至少有这么多格才包含这一列（分组行 9 格没有片名列，传 10 跳过）
     */
    private void mergeColumn(XWPFTable table, List<String[]> data, int col, int minRowLen) {
        List<XWPFTableRow> rows = table.getRows();
        String prev = null;
        for (int i = 0; i < data.size(); i++) {
            String[] d = data.get(i);
            if (d.length < minRowLen || rows.size() <= i + 1 || rows.get(i + 1).getTableCells().size() <= col) {
                prev = null;
                continue;
            }
            XWPFTableCell cell = rows.get(i + 1).getCell(col);
            String val = d[col] != null ? d[col] : "";
            boolean same = prev != null && prev.equals(val);
            setVMerge(cell, !same);
            if (same) {
                setCellText(cell, "");
            }
            prev = val;
        }
    }

    /** 设置单元格横向合并列数（CT 里 gridSpan 必须排在 tcW 之后） */
    private void setGridSpan(XWPFTableCell cell, int span) {
        CTTc ctTc = cell.getCTTc();
        CTTcPr tcPr = ctTc.isSetTcPr() ? ctTc.getTcPr() : ctTc.addNewTcPr();
        if (!tcPr.isSetTcW()) {
            // 占位，保证 tcW 排在最前面；真正的列宽由 fixFxqCellWidths 覆盖
            tcPr.addNewTcW().setW(java.math.BigInteger.valueOf(0));
        }
        CTDecimalNumber gs = tcPr.isSetGridSpan() ? tcPr.getGridSpan() : tcPr.addNewGridSpan();
        gs.setVal(java.math.BigInteger.valueOf(span));
    }

    /**
     * 按每格实际跨的列数重算 tcW。
     *
     * <p>{@code setTableFixedWidth} 是按下标取列宽的，遇到「站点」跨 2 列就整体错位一列，
     * 所以设完 grid/tblW 之后再用这个方法按 gridSpan 累加把 tcW 摆正。
     */
    private void fixFxqCellWidths(XWPFTable table) {
        for (CTRow ctRow : table.getCTTbl().getTrList()) {
            int col = 0;
            for (CTTc tc : ctRow.getTcList()) {
                CTTcPr tcPr = tc.isSetTcPr() ? tc.getTcPr() : tc.addNewTcPr();
                int span = (tcPr.isSetGridSpan() && tcPr.getGridSpan().getVal() != null)
                        ? tcPr.getGridSpan().getVal().intValue() : 1;
                int w = 0;
                for (int k = 0; k < span; k++) {
                    w += W_TABLE3_FXQ[Math.min(col + k, W_TABLE3_FXQ.length - 1)];
                }
                CTTblWidth tcW = tcPr.getTcW();
                if (tcW != null) {
                    tcW.setW(java.math.BigInteger.valueOf(w));
                    tcW.setType(STTblWidth.DXA);
                }
                col += span;
            }
        }
    }

    // ===================== 一、总体情况 =====================

    /**
     * 总体情况，对齐 C# {@code getXQYB_ZONGTIFXQ} 和客户样例：
     *
     * <pre>
     * {月}月，全市月平均降水量29.4mm，比常年同期少六成；全市潮水位总体平稳，与常年相当；
     * 黄浦江干流平均流量比常年同期多一成，苏州河平均流量比常年同期少三成。
     * </pre>
     *
     * <p>C# 原版还有一句气温（"上海气温…全市月平均气温…℃"），气温不在本系统数据范围内，
     * 客户样例也已经删掉，这里同样不输出。
     */
    private String buildZongtiText(String year, int month, double cityAvgDrp, Double cityManyYearAvg) {
        StringBuilder sb = new StringBuilder();
        sb.append(month).append("月，全市月平均降水量").append(df.format(cityAvgDrp)).append("mm，比常年同期");
        sb.append(cityManyYearAvg != null ? compareToManyYear(cityAvgDrp, cityManyYearAvg) : "基本持平");
        sb.append("；");
        sb.append("全市潮水位").append(tideOverallDesc(year, month)).append("；");
        sb.append("黄浦江干流平均流量比常年同期").append(flowChengDesc(year, month, STCD_SONGPubMedGQIAO));
        sb.append("，苏州河平均流量比常年同期").append(flowChengDesc(year, month, STCD_HUANGDU)).append("。");
        return sb.toString();
    }

    /**
     * 全市潮（水）位总体情况：用潮位详述里的 11 个潮位代表站，看「月平均高潮位 vs 多年月平均高潮位」。
     *
     * <p>判法：各站差值的平均数在 ±0.05m 以内 → 「总体平稳，与常年相当」，否则按正负说「总体偏高 / 总体偏低」。
     * 用平均数而不是逐站判断，是因为单站 0.1m 上下的正常波动（如芦潮港 +0.09、北新泾 -0.12）不应该
     * 让整句变成「偏高」——客户样例 2026 年 1 月就是这样，逐站有正有负，结论仍是「平稳」。
     */
    private String tideOverallDesc(String year, int month) {
        String steady = "总体平稳，与常年相当";
        try {
            LocalDate startDate = LocalDate.of(Integer.parseInt(year), month, 1);
            LocalDate endDate = startDate.plusMonths(1).minusDays(1);

            Set<String> stcds = new LinkedHashSet<>();
            for (String[][] arr : new String[][][] { SWQK_GL_STATIONS, SWQK_ZLSZ_STATIONS }) {
                for (String[] s : arr) {
                    stcds.add(s[1]);
                }
            }
            List<TideTjPojo> tideList = tideTjServer.selectTideTjByStcds(new ArrayList<>(stcds),
                    startDate + " 00:00:00", endDate + " 23:59:59");
            if (tideList == null || tideList.isEmpty()) {
                return steady;
            }

            Map<String, Double> highAvg = new HashMap<>(); // 站码 → 多年月平均高潮位
            List<ST_MONTHAVG_RPojo> mavgList = monthavgRData.selectList(null, null, null);
            if (mavgList != null) {
                for (ST_MONTHAVG_RPojo p : mavgList) {
                    if (p.getMONTH() != null && p.getMONTH() == month && p.getAVGZ() != null
                            && p.getSTCD() != null && "多年月平均高潮位".equals(p.getTYPE())) {
                        highAvg.put(p.getSTCD(), p.getAVGZ());
                    }
                }
            }

            List<Double> chas = highCha(tideList, highAvg);
            if (chas.isEmpty()) {
                return steady;
            }
            double sum = 0;
            for (double v : chas) {
                sum += v;
            }
            double avg = sum / chas.size();
            if (Math.abs(avg) <= 0.05) {
                return steady;
            }
            return avg > 0 ? "总体偏高" : "总体偏低";
        } catch (Exception e) {
            e.printStackTrace();
            return steady;
        }
    }

    /**
     * 单站平均流量与常年同期比较的「成数」描述（多一成 / 少三成 / 基本持平），
     * 口径与 {@link MonthlyWaterReportGenerator#buildLlText} 完全一致：
     * 当月 ST_RVAV_R 日均 AVQ 的平均 vs ST_MONTHAVG_R「多年平均月均值流量」。
     */
    private String flowChengDesc(String year, int month, String stcd) {
        try {
            LocalDate startDate = LocalDate.of(Integer.parseInt(year), month, 1);
            LocalDate endDate = startDate.plusMonths(1).minusDays(1);

            List<String> stcds = Arrays.asList(stcd);
            Double cur = avgAvq(stcds, startDate, endDate).get(stcd);
            if (cur == null) {
                return "基本持平";
            }
            Double chang = null;
            List<ST_MONTHAVG_RPojo> mavgList = monthavgRData.selectList(null, null, null);
            if (mavgList != null) {
                for (ST_MONTHAVG_RPojo p : mavgList) {
                    if (p.getMONTH() != null && p.getMONTH() == month && p.getAVGZ() != null
                            && stcd.equals(p.getSTCD()) && "多年平均月均值流量".equals(p.getTYPE())) {
                        chang = p.getAVGZ();
                        break;
                    }
                }
            }
            return chang != null ? compareToManyYear(cur, chang) : "基本持平";
        } catch (Exception e) {
            e.printStackTrace();
            return "基本持平";
        }
    }

    // ===================== 二、降水情况 =====================

    /**
     * 降水情况，逐句对齐 C# {@code getXQYB_JSQKNew}：
     *
     * <pre>
     * 1月，全市月平均降水量29.4mm，比常年同期68.8mm少六成；
     * 各区平均降水量最大为松江区33.6mm，最小为崇明区25.6mm。
     * 单站月降水量最大为松江区松浦大桥站38.0mm，最小为崇明区新村沙站18.0mm，代表站徐家汇站月降水量24.0mm。
     * 雨量站月降水量达25.0～50.0mm共316个，约占89.3%；小于25.0mm共38个。
     * 全市雨日共10天，全月中雨3天，小雨7天，单站日降水量最大为松江区新浜工业区站24.0mm（30日）。
     * </pre>
     */
    private String buildJsqkText(String year, int month, double cityAvgDrp, Double cityManyYearAvg,
            Map<String, Double> stationSumMap, Map<String, Double> manyYearAreaMap,
            Map<String, ST_STBPRP_BPojo> stationMap, Map<String, String> stcdToAddvnm,
            DailyRainResult dailyRain) {
        StringBuilder sb = new StringBuilder();

        // 1. 全市月平均降水量 + 常年同期值 + 多/少几成
        sb.append(month).append("月，全市月平均降水量").append(df.format(cityAvgDrp)).append("mm，比常年同期");
        if (cityManyYearAvg != null) {
            sb.append(df.format(cityManyYearAvg)).append("mm").append(compareToManyYear(cityAvgDrp, cityManyYearAvg));
        } else {
            sb.append("基本持平");
        }
        sb.append("；");

        // 2. 各区平均降水量最大 / 最小（buildAreaRainTable 已经按面雨量降序排好，第 0 行是「全市」）
        List<String[]> areaRows = new ArrayList<>();
        List<String[]> areaTable = buildAreaRainTable(stationSumMap, manyYearAreaMap, stationMap, stcdToAddvnm);
        for (String[] row : areaTable) {
            if (row != null && row.length >= 7 && !"全市".equals(row[0])) {
                areaRows.add(row);
            }
        }
        if (!areaRows.isEmpty()) {
            String[] maxRow = areaRows.get(0);
            String[] minRow = areaRows.get(areaRows.size() - 1);
            sb.append("各区平均降水量最大为").append(maxRow[0]).append(maxRow[1]).append("mm，")
                    .append("最小为").append(minRow[0]).append(minRow[1]).append("mm。");
        }

        // 3. 单站月降水量最大 / 最小（全市所有雨量站比，不是各区最大再比）
        String maxStcd = null, minStcd = null;
        double maxDrp = -Double.MAX_VALUE, minDrp = Double.MAX_VALUE;
        for (Map.Entry<String, Double> e : stationSumMap.entrySet()) {
            if (e.getValue() == null) {
                continue;
            }
            if (e.getValue() > maxDrp) {
                maxDrp = e.getValue();
                maxStcd = e.getKey();
            }
            if (e.getValue() < minDrp) {
                minDrp = e.getValue();
                minStcd = e.getKey();
            }
        }
        if (maxStcd != null) {
            sb.append("单站月降水量最大为").append(areaPrefix(maxStcd, stcdToAddvnm))
                    .append(getStationName(maxStcd, stationMap)).append("站").append(df.format(maxDrp)).append("mm，");
        }
        if (minStcd != null) {
            sb.append("最小为").append(areaPrefix(minStcd, stcdToAddvnm))
                    .append(getStationName(minStcd, stationMap)).append("站").append(df.format(minDrp)).append("mm，");
        }

        // 4. 代表站徐家汇（按站名找，C# 里写死的 2011684 是遥测库的 ZSTCD，与本地 STCD 不是一套编码）
        String xjhStcd = findStcdByName(stationMap, "徐家汇");
        Double xjhDrp = xjhStcd != null ? stationSumMap.get(xjhStcd) : null;
        sb.append("代表站徐家汇站月降水量").append(df.format(xjhDrp != null ? xjhDrp : 0.0)).append("mm。");

        // 5. 雨量站月降水量分级（25.0~50.0 和 <25.0 两档无论是否为 0 都写，对齐 C#）
        sb.append("雨量站月降水量达");
        int total = stationSumMap.size();
        sb.append(countDesc(stationSumMap, total, 200.0, Double.MAX_VALUE, "大于200.0mm"));
        sb.append(countDesc(stationSumMap, total, 100.0, 200.0, "100.0～200.0mm"));
        sb.append(countDesc(stationSumMap, total, 50.0, 100.0, "50.0～100.0mm"));
        sb.append(countDesc(stationSumMap, total, 25.0, 50.0, "25.0～50.0mm"));
        if (total > 0) {
            sb.append("小于25.0mm共").append(countBelow(stationSumMap, 25.0)).append("个。");
        }

        // 6. 雨日 + 按「当日最大站雨量」分级 + 单站日降水量最大（含出现日期）
        int rainyDays = 0;
        for (double v : dailyRain.dayAvgMap.values()) {
            if (v >= 0.1) {
                rainyDays++;
            }
        }
        sb.append("全市雨日共").append(rainyDays).append("天，全月");
        appendRainGrade(sb, dailyRain, 200.0, Double.MAX_VALUE, "特大暴雨");
        appendRainGrade(sb, dailyRain, 100.0, 200.0, "大暴雨");
        appendRainGrade(sb, dailyRain, 50.0, 100.0, "暴雨");
        appendRainGrade(sb, dailyRain, 25.0, 50.0, "大雨");
        appendRainGrade(sb, dailyRain, 10.0, 25.0, "中雨");
        appendRainGrade(sb, dailyRain, 0.0, 10.0, "小雨");

        String maxDay = null;
        double maxDayDrp = -Double.MAX_VALUE;
        for (Map.Entry<String, Double> e : dailyRain.dayMaxMap.entrySet()) {
            if (e.getValue() != null && e.getValue() > maxDayDrp) {
                maxDayDrp = e.getValue();
                maxDay = e.getKey();
            }
        }
        if (maxDay != null && maxDayDrp > 0) {
            String stcd = dailyRain.dayMaxStationMap.get(maxDay);
            sb.append("单站日降水量最大为").append(areaPrefix(stcd, stcdToAddvnm))
                    .append(getStationName(stcd, stationMap)).append("站").append(df.format(maxDayDrp)).append("mm");
            sb.append("（").append(Integer.parseInt(maxDay.substring(8, 10))).append("日）。");
        }

        return sb.toString();
    }

    /** 区名前缀：站点所属区（"松江区"），取不到就返回空串（C# 是 HNNM，取不到也会拼上去，这里留空更干净） */
    private String areaPrefix(String stcd, Map<String, String> stcdToAddvnm) {
        if (stcd == null || stcdToAddvnm == null) {
            return "";
        }
        String area = stcdToAddvnm.get(stcd);
        return area != null ? area : "";
    }

    /** 按站名（包含匹配）在雨量站里找站码，找不到返回 null */
    private String findStcdByName(Map<String, ST_STBPRP_BPojo> stationMap, String keyword) {
        for (Map.Entry<String, ST_STBPRP_BPojo> e : stationMap.entrySet()) {
            String nm = e.getValue() != null ? e.getValue().getSTNM() : null;
            if (nm != null && nm.contains(keyword)) {
                return e.getKey();
            }
        }
        return null;
    }

    /** 月雨量落在 [low, high) 的站数描述（0 个不写），如「25.0～50.0mm共316个，约占89.3%；」 */
    private String countDesc(Map<String, Double> stationSumMap, int total, double low, double high, String label) {
        if (total <= 0) {
            return "";
        }
        int n = 0;
        for (double v : stationSumMap.values()) {
            if (v >= low && v < high) {
                n++;
            }
        }
        if (n <= 0) {
            return "";
        }
        return label + "共" + n + "个，约占" + df.format(n * 100.0 / total) + "%；";
    }

    /** 月雨量小于阈值的站数 */
    private int countBelow(Map<String, Double> stationSumMap, double threshold) {
        int n = 0;
        for (double v : stationSumMap.values()) {
            if (v < threshold) {
                n++;
            }
        }
        return n;
    }

    /**
     * 按「当日最大站雨量」统计某等级天数，只统计面雨量 ≥0.1mm 的雨日（对齐 C#：u.DRP 分级 + u.AVGDRP ≥ 0.1）。
     * 0 天不写。
     */
    private void appendRainGrade(StringBuilder sb, DailyRainResult dailyRain, double low, double high, String label) {
        int n = 0;
        for (Map.Entry<String, Double> e : dailyRain.dayMaxMap.entrySet()) {
            Double avg = dailyRain.dayAvgMap.get(e.getKey());
            if (avg == null || avg < 0.1 || e.getValue() == null) {
                continue;
            }
            double v = e.getValue();
            if (v >= low && v < high) {
                n++;
            }
        }
        if (n > 0) {
            sb.append(label).append(n).append("天，");
        }
    }

    // ===================== 【太湖流域水雨情】 =====================

    /**
     * 太湖流域水雨情（XQKB_THJS）。
     *
     * <p>面平均降水量<b>留空</b>（按 C# 格式输出下划线空格，留给客户手填）——太湖流域面雨量
     * 本系统暂无数据源；太湖水位部分有用 ST_RIVER_R 的实测值，照 C# 句式填实。
     *
     * <p>C# 原文：
     * <pre>
     * {月}月，太湖流域面平均降水量     mm，较常年同期（     mm）少     %；较上年同期（     mm）少     %。
     * {月}月，太湖水位总体呈     趋势。月初水位（8时）     m，月末水位（8时）     m，
     *   月最高水位     m（     ），月最低水位     m（     ）。
     * </pre>
     */
    private String buildThjsText(String year, int month) {
        StringBuilder sb = new StringBuilder();
        sb.append(month).append("月，太湖流域面平均降水量      mm，较常年同期（      mm）少     %；")
                .append("较上年同期（      mm）少     %。");

        String waterLevel = buildThWaterLevelText(year, month);
        sb.append(waterLevel);
        return sb.toString();
    }

    /** 太湖水位一句（月初/月末 8 时、月最高/最低 + 日期），无数据返回空串 */
    private String buildThWaterLevelText(String year, int month) {
        try {
            LocalDate first = LocalDate.of(Integer.parseInt(year), month, 1);
            LocalDate nextFirst = first.plusMonths(1);
            List<ST_RIVER_RPojo> list = stRiverRData.selectListByTime(Arrays.asList(TH_AVG_STCD),
                    first + " 08:00:00", nextFirst + " 08:00:00");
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

            String trend = "";
            if (chu != null && mo != null) {
                trend = mo > chu ? "上升" : (mo < chu ? "下降" : "平稳");
            }

            StringBuilder sb = new StringBuilder();
            sb.append(month).append("月，太湖水位总体呈").append(trend).append("趋势。")
                    .append("月初水位（8时）").append(fmt2(chu)).append("m，")
                    .append("月末水位（8时）").append(fmt2(mo)).append("m，")
                    .append("月最高水位").append(df2.format(maxZ)).append("m（").append(fmtMonthDay(maxTm)).append("），")
                    .append("月最低水位").append(df2.format(minZ)).append("m（").append(fmtMonthDay(minTm)).append("）。");
            return sb.toString();
        } catch (Exception e) {
            e.printStackTrace();
            return "";
        }
    }
}
