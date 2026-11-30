package swzzmodeserver.workserver.controller.swzzmode;

import org.apache.commons.lang3.time.StopWatch;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import swzzmodeserver.tools.PdfUtil;
import swzzmodeserver.tools.ResultUtils;
import swzzmodeserver.workserver.data.swzzflood.XQKB_LISTData;
import swzzmodeserver.workserver.pojo.swzzflood.XQKB_LISTPojo;
import swzzmodeserver.workserver.report.AbstractReportGenerator;
import swzzmodeserver.workserver.report.ReportFileLocator;
import swzzmodeserver.workserver.report.ReportRequest;
import swzzmodeserver.workserver.report.ReportResult;
import swzzmodeserver.workserver.report.generator.MonthlyWaterReportFXQGenerator;

import javax.servlet.http.HttpServletResponse;
import java.io.*;
import java.net.URLEncoder;
import java.util.List;

@RestController
@RequestMapping("/SWZZ_REPORT_GENERATOR")
public class ReportGeneratorController {

    @Autowired
    private XQKB_LISTData xqkbListData;

    @Autowired
    private List<AbstractReportGenerator> generators;

    /**
     * 按请求参数找生成器。
     *
     * <p>月度水情通报<b>只有一个类型</b>「水情月报」：非汛期（1-5 月、10-12 月）自动换用简化模板，
     * 客户在前端选月份即可，不需要再区分「水情月报非汛期」。
     * 前端若仍显式传「水情月报非汛期」，会走到下面按类型的完全匹配（可强制覆盖月份判断）。
     */
    private AbstractReportGenerator resolveGenerator(ReportRequest params) {
        String reportType = params != null ? params.getReportType() : null;
        String stime = params != null ? params.getStime() : null;
        if ("水情月报".equals(reportType) && MonthlyWaterReportFXQGenerator.isNonFloodSeason(stime)) {
            for (AbstractReportGenerator g : generators) {
                if ("水情月报非汛期".equals(g.getReportType())) {
                    return g;
                }
            }
        }
        return getGenerator(reportType);
    }

    /**
     * 按 reportType 找生成器。
     *
     * <p>先找完全一致的，再退回「包含」匹配并取<b>最长的那个</b>——否则像「水情月报非汛期」会被
     * 「水情月报」抢先匹配到，非汛期报表就会用汛期模板生成（结果取决于 Spring 注入 List 的顺序，不可靠）。
     */
    private AbstractReportGenerator getGenerator(String reportType) {
        if (reportType == null) {
            return generators.get(0);
        }
        AbstractReportGenerator best = null;
        for (AbstractReportGenerator g : generators) {
            String type = g.getReportType();
            if (type == null) {
                continue;
            }
            if (reportType.equals(type)) {
                return g;
            }
            if (reportType.contains(type)
                    && (best == null || type.length() > best.getReportType().length())) {
                best = g;
            }
        }
        return best != null ? best : generators.get(0);
    }

    @Value("${file.path.templatefilepath}")
    private String templateFilePath;

    private static final org.slf4j.Logger log =
            org.slf4j.LoggerFactory.getLogger(ReportGeneratorController.class);

    /** DocumentServer 内网直连地址（Aspose 转换失败时回落到它的 /converter 用） */
    @Value("${onlyoffice.download.base-url:}")
    private String onlyOfficeBaseUrl;

    /** 后端自身地址（DocumentServer 容器可达），回落转换时把草稿文件的 url 拼成这个 */
    @Value("${onlyoffice.self.url:}")
    private String onlyOfficeSelfUrl;

    @Value("${onlyoffice.jwt.secret:}")
    private String onlyOfficeJwtSecret;

    /**
     * 生成初稿 — 后端提取数据生成 DOCX，不存库
     */
    @Autowired
    private swzzmodeserver.workserver.report.data.NmcTyphoonService nmcTyphoonService;

    /**
     * 获取当前活跃台风列表（供前端选择）
     */
    @GetMapping("/typhoonList")
    public ResultUtils<java.util.List<java.util.Map<String, String>>> typhoonList() {
        StopWatch watch = new StopWatch();
        watch.start();
        try {
            java.util.List<java.util.Map<String, String>> list = new java.util.ArrayList<>();
            int year = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR);
            for (swzzmodeserver.workserver.report.data.NmcTyphoonService.TyphoonSummary ts :
                    nmcTyphoonService.getTyphoonList(year)) {
                if ("start".equals(ts.getStatus()) && !"nameless".equals(ts.getCnName())) {
                    java.util.Map<String, String> m = new java.util.HashMap<>();
                    m.put("code", ts.getCode1());
                    m.put("name", ts.getCnName());
                    m.put("id", String.valueOf(ts.getId()));
                    list.add(m);
                }
            }
            watch.stop();
            return new ResultUtils<>(list, "操作成功", true, list.size(), watch.getTime());
        } catch (Exception e) {
            e.printStackTrace();
            watch.stop();
            return new ResultUtils<>(null, e.getMessage(), false);
        }
    }

    @PostMapping("/generateDraft")
    public ResultUtils<ReportResult> generateDraft(@RequestBody ReportRequest params) {
        StopWatch watch = new StopWatch();
        watch.start();
        try {
            ReportResult result = resolveGenerator(params).generateDraft(params);
            watch.stop();
            return new ResultUtils<>(result, "初稿生成成功", true, 1, watch.getTime());
        } catch (Exception e) {
            e.printStackTrace();
            watch.stop();
            return new ResultUtils<>(null, "生成失败: " + e.getMessage(), false);
        }
    }

    /**
     * 确认保存 — 草稿转正，写 XQKB_LIST + 生成 PDF
     */
    @PostMapping("/confirmDraft")
    public ResultUtils<ReportResult> confirmDraft(@RequestBody ReportRequest params) {
        StopWatch watch = new StopWatch();
        watch.start();
        try {
            if (params.getDraftKey() == null || params.getDraftKey().isEmpty()) {
                return new ResultUtils<>(null, "draftKey 不能为空", false);
            }
            ReportResult result = resolveGenerator(params).confirmDraft(params.getDraftKey(), params);
            watch.stop();
            return new ResultUtils<>(result, "保存成功", true, 1, watch.getTime());
        } catch (Exception e) {
            e.printStackTrace();
            watch.stop();
            return new ResultUtils<>(null, "保存失败: " + e.getMessage(), false);
        }
    }

    /**
     * 草稿转正 — 把 OnlyOffice 编辑后的草稿覆盖到正式文件并重出 PDF（不写库）。
     *
     * <p>前端「生成 → 在线编辑 → 保存」的中间一步：编辑只覆盖 {@code draft_{draftKey}.docx}，
     * 正式文件 {@code fileName} 还是生成时的旧内容，所以保存前先调这里把草稿盖过去、重出 PDF，
     * 再走 {@link #saveRecord} 入库，编辑内容才不会丢。
     */
    @PostMapping("/promoteDraft")
    public ResultUtils<ReportResult> promoteDraft(@RequestBody ReportRequest params) {
        StopWatch watch = new StopWatch();
        watch.start();
        try {
            String draftKey = params.getDraftKey();
            String fileName = params.getFileName();
            if (draftKey == null || draftKey.isEmpty()) {
                return new ResultUtils<>(null, "draftKey 不能为空", false);
            }
            if (fileName == null || fileName.isEmpty()) {
                return new ResultUtils<>(null, "fileName 不能为空", false);
            }
            File draft = ReportFileLocator.findDraft(templateFilePath, draftKey);
            if (draft == null || !draft.exists()) {
                return new ResultUtils<>(null, "草稿文件不存在: " + draftKey, false);
            }
            // 只取文件名，防止传入路径（前端应原样回传 generateDraft 的 fileName）
            String safeName = new File(fileName).getName();
            File target = new File(draft.getParentFile(), safeName);

            // 草稿和正式文件是 generateDraft 同时写出来的，两个时间戳基本相等。
            // 草稿比正式文件明显更新 → OnlyOffice 的保存回调确实把改稿写回来了；
            // 没更新 → 客户在编辑器里的改动根本没落盘，这次转正只会得到编辑前的内容。
            long draftModified = draft.lastModified();
            boolean draftEdited = !target.exists() || draftModified > target.lastModified() + 1000;

            java.nio.file.Files.copy(draft.toPath(), target.toPath(),
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING);

            // PDF 失败不再静默：原因回给前端，同时上一版 PDF 会原样保留（见 PdfUtil.doc2pdfWithError）
            String pdfPath = target.getAbsolutePath().replace(".docx", ".pdf");
            String pdfError = PdfUtil.doc2pdfWithError(target.getAbsolutePath(), pdfPath);
            if (pdfError != null) {
                // Aspose 对 OnlyOffice 改过的 docx 转换失败，回落到 DocumentServer 自带的转换服务：
                // 同一个渲染引擎，转出来跟客户在编辑器里看到的完全一致
                log.warn("Aspose 转换失败，改用 DocumentServer 转换: {}", pdfError);
                String dsError = swzzmodeserver.tools.DsPdfConverter.convert(
                        onlyOfficeBaseUrl,
                        trimUrl(onlyOfficeSelfUrl) + "/SWZZ_REPORT_GENERATOR/fileByDraft/" + draftKey,
                        pdfPath, onlyOfficeJwtSecret, draftKey);
                if (dsError == null) {
                    log.warn("DocumentServer 转换成功: {}", pdfPath);
                    pdfError = null;
                } else {
                    log.error("DocumentServer 转换也失败了: {}", dsError);
                    pdfError = pdfError + "；DocumentServer 转换也失败：" + dsError;
                }
            }

            // 路径统一成 generateDraft 那种相对形式（{子目录}/{文件名}），前端切换预览时直接拼 HttpUrl
            String relativeDocx = draft.getParentFile().getName() + "/" + safeName;
            ReportResult result = new ReportResult();
            result.setDraftKey(draftKey);
            result.setFileName(safeName);
            result.setDocxPath(relativeDocx);
            result.setPdfPath(relativeDocx.replace(".docx", ".pdf"));
            result.setDraftModified(draftModified);
            result.setDraftEdited(draftEdited);
            result.setPdfOk(pdfError == null);
            result.setPdfError(pdfError);
            watch.stop();

            String msg;
            if (!draftEdited) {
                msg = "草稿自生成后没有变化，在线编辑的内容没有回传到服务器（保存的是编辑前的版本）";
            } else if (pdfError != null) {
                msg = "草稿转正成功，但 PDF 生成失败：" + pdfError;
            } else {
                msg = "草稿转正成功";
            }
            return new ResultUtils<>(result, msg, true, 1, watch.getTime());
        } catch (Exception e) {
            e.printStackTrace();
            watch.stop();
            return new ResultUtils<>(null, "草稿转正失败: " + e.getMessage(), false);
        }
    }

    /**
     * 单独存记录 — 前端直接传 XQKB_LISTPojo 入库
     */
    @PostMapping("/saveRecord")
    public ResultUtils<String> saveRecord(@RequestBody swzzmodeserver.workserver.pojo.swzzflood.XQKB_LISTPojo pojo) {
        StopWatch watch = new StopWatch();
        watch.start();
        try {
            // 带 XQKB_ID 的是「保存过之后再改再存」，更新原记录；不带就新增。
            // 否则同一个文件会被登记成多条记录（前端保存成功后会把返回的 ID 记下来，下次带上）
            boolean update = pojo.getXQKB_ID() != null && !pojo.getXQKB_ID().isEmpty();
            if (!update) {
                pojo.setXQKB_ID(java.util.UUID.randomUUID().toString());
            }
            if (pojo.getXQKB_TM() == null || pojo.getXQKB_TM().isEmpty()) {
                pojo.setXQKB_TM(new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date()));
            }
            Integer result = update ? xqkbListData.upDateOne(pojo) : xqkbListData.insertOne(pojo);
            watch.stop();
            if (update && (result == null || result == 0)) {
                return new ResultUtils<>(null, "记录不存在，更新失败: " + pojo.getXQKB_ID(), false);
            }
            // 返回记录 ID，前端保存后接着改再保存时原样带回来
            return new ResultUtils<>(pojo.getXQKB_ID(), update ? "更新成功" : "保存成功", true, result, watch.getTime());
        } catch (Exception e) {
            e.printStackTrace();
            watch.stop();
            return new ResultUtils<>(null, "保存失败: " + e.getMessage(), false);
        }
    }

    /** 获取草稿文件，供 OnlyOffice 加载 */
    @GetMapping("/fileByDraft/{draftKey}")
    public void getFileByDraft(@PathVariable String draftKey, HttpServletResponse response) {
        String filePath = findDraftFile(draftKey);
        if (filePath == null) {
            response.setStatus(404);
            return;
        }
        streamFile(new File(filePath), response, false);
    }

    /** 获取正式文件 */
    @GetMapping("/file/{xqkbId}")
    public void getFile(@PathVariable String xqkbId, HttpServletResponse response) {
        XQKB_LISTPojo record = xqkbListData.selectOne(xqkbId);
        if (record == null || record.getXQKB_FILE() == null) {
            response.setStatus(404);
            return;
        }
        File file = new File(buildFilePath(record));
        if (!file.exists()) {
            response.setStatus(404);
            return;
        }
        streamFile(file, response, false);
    }

    /** 下载 DOCX */
    @GetMapping("/download/{xqkbId}")
    public void download(@PathVariable String xqkbId, HttpServletResponse response) {
        XQKB_LISTPojo record = xqkbListData.selectOne(xqkbId);
        if (record == null || record.getXQKB_FILE() == null) {
            response.setStatus(404);
            return;
        }
        File file = new File(buildFilePath(record));
        if (!file.exists()) {
            response.setStatus(404);
            return;
        }
        streamFile(file, response, true);
    }

    /** 下载 PDF */
    @GetMapping("/downloadPdf/{xqkbId}")
    public void downloadPdf(@PathVariable String xqkbId, HttpServletResponse response) {
        XQKB_LISTPojo record = xqkbListData.selectOne(xqkbId);
        if (record == null || record.getXQKB_FILE() == null) {
            response.setStatus(404);
            return;
        }
        File file = new File(buildFilePath(record).replace(".docx", ".pdf"));
        if (!file.exists()) {
            response.setStatus(404);
            return;
        }
        streamFile(file, response, true);
    }

    // ===================== 私有方法 =====================

    private String trimUrl(String url) {
        String s = url == null ? "" : url.trim();
        while (s.endsWith("/")) {
            s = s.substring(0, s.length() - 1);
        }
        return s;
    }

    private String findDraftFile(String draftKey) {
        File draft = ReportFileLocator.findDraft(templateFilePath, draftKey);
        return draft != null ? draft.getAbsolutePath() : null;
    }

    private String buildFilePath(XQKB_LISTPojo record) {
        return ReportFileLocator.formalFile(templateFilePath, record.getXQKB_TYPE(), record.getXQKB_FILE())
                .getAbsolutePath();
    }

    private void streamFile(File file, HttpServletResponse response, boolean attachment) {
        try {
            response.setCharacterEncoding("UTF-8");
            response.setHeader("Content-Disposition",
                    (attachment ? "attachment" : "inline") + ";filename=" + URLEncoder.encode(file.getName(), "UTF-8"));
            response.setContentType(attachment
                    ? "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                    : "application/vnd.openxmlformats-officedocument.wordprocessingml.document");
            try (FileInputStream fis = new FileInputStream(file);
                    OutputStream os = response.getOutputStream()) {
                byte[] buf = new byte[8192];
                int n;
                while ((n = fis.read(buf)) != -1)
                    os.write(buf, 0, n);
                os.flush();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
