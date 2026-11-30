package swzzmodeserver.workserver.report;

import java.io.File;

/**
 * 报表文件定位：XQKB_TYPE → 子目录、draftKey → 草稿文件。
 *
 * <p>原先 {@code ReportGeneratorController} 和 {@code OnlyOfficeCallbackController} 各抄了一份
 * 「子目录数组 + 类型到目录的映射」，OnlyOffice 配置接口又要用第三次，所以收到这里统一维护。
 * <b>新增报表类型记得只改这一处。</b>
 */
public final class ReportFileLocator {

    /** 报表输出子目录（相对于 file.path.templatefilepath），顺序即草稿查找顺序 */
    public static final String[] SUB_DIRS = {
            "storm_forecast", "monthly_water", "monthly_water_jb", "meiyu",
            "flood_season", "annual", "water_situation", "rolling_forecast",
            "szh_water", "sqkb", "reports"
    };

    /** XQKB_LIST.XQKB_TYPE → 子目录；认不出的一律落 reports */
    public static String subDirByType(String reportType) {
        if (reportType == null) {
            return "reports";
        }
        if ("风暴潮预报专报".equals(reportType) || "3天风暴潮预报专报".equals(reportType)
                || "1天风暴潮预报专报".equals(reportType)) {
            return "storm_forecast";
        }
        if ("水情月报".equals(reportType) || "水情月报非汛期".equals(reportType)) {
            // 「水情月报非汛期」只是内部标识，输出目录和入库类型都按「水情月报」共用（见 AbstractReportGenerator）
            return "monthly_water";
        }
        if ("月报简报".equals(reportType)) {
            return "monthly_water_jb";
        }
        if ("梅雨期报".equals(reportType)) {
            return "meiyu";
        }
        if ("汛期报".equals(reportType)) {
            return "flood_season";
        }
        if ("年报".equals(reportType)) {
            return "annual";
        }
        // 下面这几个以前都落到 "reports"（目录根本不存在），导致按记录查文件必然 404。
        // 必须和生成器的 getOutputDirName() 一致。
        if ("水情快报".equals(reportType)) {
            return "sqkb";
        }
        if ("分片水情预报专报".equals(reportType)) {
            return "water_situation";
        }
        if ("6h风暴潮滚动预报单".equals(reportType) || "3h风暴潮滚动预报单".equals(reportType)
                || "1h风暴潮滚动预报单".equals(reportType)) {
            return "rolling_forecast";
        }
        if ("苏州河水位预测".equals(reportType)) {
            return "szh_water";
        }
        return "reports";
    }

    /**
     * 在所有报表子目录里找 {@code draft_{draftKey}.docx}，找不到返回 null。
     *
     * @param baseDir ${file.path.templatefilepath}
     */
    public static File findDraft(String baseDir, String draftKey) {
        if (baseDir == null || draftKey == null || draftKey.isEmpty()) {
            return null;
        }
        String fileName = "draft_" + draftKey + ".docx";
        for (String dir : SUB_DIRS) {
            File f = new File(baseDir + File.separator + dir + File.separator + fileName);
            if (f.exists()) {
                return f;
            }
        }
        return null;
    }

    /** 报告正式文件的绝对路径（不判断是否存在） */
    public static File formalFile(String baseDir, String reportType, String fileName) {
        return new File(baseDir + File.separator + subDirByType(reportType) + File.separator + fileName);
    }
}
