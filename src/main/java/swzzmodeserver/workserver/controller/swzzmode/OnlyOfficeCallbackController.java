package swzzmodeserver.workserver.controller.swzzmode;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import swzzmodeserver.tools.OnlyOfficeJwtUtil;
import swzzmodeserver.tools.PdfUtil;
import swzzmodeserver.workserver.data.swzzflood.XQKB_LISTData;
import swzzmodeserver.workserver.pojo.swzzflood.XQKB_LISTPojo;
import swzzmodeserver.workserver.report.ReportFileLocator;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.HashMap;
import java.util.Map;

/**
 * OnlyOffice 在线编辑回调接口。
 *
 * <p>DocumentServer 在状态变化时 POST 到这里，body 形如
 * {@code {"key":"draft_xxx","status":2,"url":"http://<ds>/cache/files/xxx/output.docx", ...}}，
 * 其中 {@code url} 是改完的文件，有效期约 10 分钟，必须立刻下载。
 *
 * <p>status：0 无变化 / 1 正在编辑 / 2 可以保存（用户关闭）/ 3 保存出错 /
 * 4 无改动关闭 / 6 强制保存（forcesave，对应客户点「保存」）/ 7 强制保存出错。
 * <b>只有 2 和 6 需要落盘。</b>
 *
 * <p>key 格式（见 {@link OnlyOfficeController}）：
 * {@code draft_{draftKey}} → 覆盖草稿，不生成 PDF；
 * {@code report_{xqkbId}_v{时间戳}} → 覆盖正式文件并重新生成 PDF。
 *
 * <p>只要还希望 DocumentServer 重试就返回 {@code error != 0}；正常一律返回 {@code {"error":0}}。
 */
@RestController
@RequestMapping("/SWZZ_ONLYOFFICE_CALLBACK")
public class OnlyOfficeCallbackController {

    @Autowired
    private XQKB_LISTData xqkbListData;

    @Value("${file.path.templatefilepath}")
    private String templateFilePath;

    /** 与 DocumentServer 的 JWT_SECRET 一致；留空表示没开 JWT，不校验 */
    @Value("${onlyoffice.jwt.secret:}")
    private String jwtSecret;

    /**
     * 下载改稿用的 DocumentServer 内网地址，例如 {@code http://172.16.196.17:8090}。
     *
     * <p>留空则直接用回调里的 url。配了之后，只保留回调 url 的路径和查询串，主机端口换成这个地址。
     *
     * <p>为什么需要：DocumentServer 挂在反向代理的子路径下时，它拼出来的下载地址是按自己的
     * 根路径算的（还会丢端口），后端直接拿去下载会连不上，编辑器就报「保存文件时出错」。
     * 直接从内网连 DS 既能绕开代理的坑，也少走一跳。
     */
    @Value("${onlyoffice.download.base-url:}")
    private String downloadBaseUrl;

    /** 后端自身地址（DS 容器可达），Aspose 转换失败时把正式文件的 url 拼成这个让 DS 去转 */
    @Value("${onlyoffice.self.url:}")
    private String selfUrl;

    private static final org.slf4j.Logger log =
            org.slf4j.LoggerFactory.getLogger(OnlyOfficeCallbackController.class);

    private static final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * xqkbId → 最近一次「正式报告保存」的结果，供前端保存后轮询判断到底走到哪一步了。
     *
     * <p>为什么要有它：正式报告的保存是 DocumentServer 异步回调后端完成的，浏览器发完
     * forcesave 就只能猜。光看文件时间只能知道「Word 写回来了」，不知道 PDF 转成功没有
     * （Aspose 15.8 读不了 DS 存过的 docx，失败是常态）。这里把 PDF 结果直接记下来，
     * {@code OnlyOfficeController.recordInfo} 带出去，前端就不用傻等一分钟。
     *
     * <p>保存位置：at=完成时间戳（毫秒）、pdfOk、pdfError。
     */
    private static final java.util.concurrent.ConcurrentMap<String, Map<String, Object>> LAST_SAVE =
            new java.util.concurrent.ConcurrentHashMap<>();

    /** 供 {@link OnlyOfficeController#recordInfo} 读取，没有记录时返回 null */
    static Map<String, Object> lastSaveResult(String xqkbId) {
        return LAST_SAVE.get(xqkbId);
    }

    private static void rememberSaveResult(String xqkbId, String pdfError) {
        Map<String, Object> state = new HashMap<>();
        state.put("at", System.currentTimeMillis());
        state.put("pdfOk", pdfError == null);
        state.put("pdfError", pdfError);
        LAST_SAVE.put(xqkbId, state);
    }

    /**
     * OnlyOffice 保存回调
     */
    @PostMapping("/save")
    public Map<String, Object> onSave(@RequestBody String callbackJson,
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        Map<String, Object> response = new HashMap<>();
        response.put("error", 0);

        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> callbackData = objectMapper.readValue(callbackJson, Map.class);

            // JWT 校验：优先取请求头，个别版本把 token 放在 body 里
            if (jwtSecret != null && !jwtSecret.trim().isEmpty()) {
                String token = authorization;
                if (token == null || token.trim().isEmpty()) {
                    Object bodyToken = callbackData.get("token");
                    token = bodyToken != null ? bodyToken.toString() : null;
                }
                if (!OnlyOfficeJwtUtil.verify(token, jwtSecret.trim())) {
                    log.info("OnlyOffice 回调 JWT 校验失败，拒绝保存");
                    response.put("error", 1);
                    response.put("message", "JWT 校验失败");
                    return response;
                }
            }

            Object statusObj = callbackData.get("status");
            Integer status = statusObj instanceof Number ? ((Number) statusObj).intValue() : null;
            String key = (String) callbackData.get("key");

            if (status == null || key == null) {
                return response;
            }

            switch (status) {
                case 2:
                case 6: // 2=用户关闭编辑器，6=forcesave（客户点「保存」）
                    String downloadUrl = (String) callbackData.get("url");
                    if (downloadUrl != null && !downloadUrl.isEmpty()) {
                        // 下载/落盘失败要返回 error!=0 让 DocumentServer 重试，
                        // 否则它认为保存成功会丢掉缓存里的改稿，客户这次编辑就白做了
                        if (!saveFile(OnlyOfficeController.stripVersion(key), downloadUrl)) {
                            response.put("error", 1);
                            response.put("message", "保存文件失败");
                        }
                    } else {
                        log.info("OnlyOffice 回调 status=" + status + " 但没有 url，跳过: " + key);
                    }
                    break;
                case 3:
                    log.info("OnlyOffice 保存出错(status=3): " + callbackData.get("error"));
                    break;
                case 7:
                    log.info("OnlyOffice 强制保存出错(status=7): " + callbackData.get("error"));
                    break;
                case 1:
                    log.info("OnlyOffice 文档正在编辑(status=1): " + key);
                    break;
                case 4:
                    log.info("OnlyOffice 无改动关闭(status=4): " + key);
                    break;
                default:
                    log.info("OnlyOffice 未处理的状态: status=" + status + ", key=" + key);
                    break;
            }
        } catch (Exception e) {
            e.printStackTrace();
            response.put("error", 1);
            response.put("message", e.getMessage());
        }

        return response;
    }

    /**
     * 根据 key 类型保存文件
     * "draft_{draftKey}" → 草稿文件
     * "report_{xqkbId}" → 正式报告文件
     */
    private boolean saveFile(String key, String downloadUrl) {
        try {
            if (key.startsWith("draft_")) {
                // 草稿文件：找到并覆盖（不生成 PDF，客户还能继续改）
                String draftKey = key.substring("draft_".length());
                File draft = ReportFileLocator.findDraft(templateFilePath, draftKey);
                if (draft == null) {
                    log.info("OnlyOffice 草稿文件不存在，无法保存: " + draftKey);
                    return false;
                }
                downloadToFile(downloadUrl, draft.getAbsolutePath());
                log.info("OnlyOffice 草稿保存成功: {} ({} 字节)", draft.getAbsolutePath(), draft.length());
                return true;
            }
            if (key.startsWith("report_")) {
                // 正式报告：查 XQKB_LIST → 覆盖 → 重新生成 PDF
                return saveFormalFile(key.substring("report_".length()), downloadUrl);
            }
            // 兼容老格式：key 直接就是 xqkbId
            return saveFormalFile(key, downloadUrl);
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    private boolean saveFormalFile(String xqkbId, String downloadUrl) throws IOException {
        XQKB_LISTPojo record = xqkbListData.selectOne(xqkbId);
        if (record == null || record.getXQKB_FILE() == null) {
            log.info("OnlyOffice 正式报告记录不存在，无法保存: " + xqkbId);
            return false;
        }
        File file = ReportFileLocator.formalFile(templateFilePath, record.getXQKB_TYPE(), record.getXQKB_FILE());
        downloadToFile(downloadUrl, file.getAbsolutePath());

        // 与 promoteDraft 同一套逻辑：Aspose 读不了 OnlyOffice 存过的 docx，失败就回落到 DS 自带的转换
        String pdfPath = file.getAbsolutePath().replace(".docx", ".pdf");
        String pdfError = PdfUtil.doc2pdfWithError(file.getAbsolutePath(), pdfPath);
        if (pdfError != null) {
            log.warn("正式报告 Aspose 转换失败，改用 DocumentServer 转换: {}", pdfError);
            String base = selfUrl == null ? "" : selfUrl.trim();
            while (base.endsWith("/")) {
                base = base.substring(0, base.length() - 1);
            }
            String dsError = swzzmodeserver.tools.DsPdfConverter.convert(
                    downloadBaseUrl, base + "/SWZZ_REPORT_GENERATOR/file/" + xqkbId,
                    pdfPath, jwtSecret, "rep_" + xqkbId);
            if (dsError != null) {
                pdfError = pdfError + "；DocumentServer 转换也失败：" + dsError;
                log.error("正式报告 PDF 生成失败（Aspose 和 DocumentServer 都失败）：{}", pdfError);
            } else {
                pdfError = null;
            }
        }
        rememberSaveResult(xqkbId, pdfError);
        log.info("OnlyOffice 正式报告保存成功: {}", file.getAbsolutePath());
        return true;
    }

    /**
     * 把回调里的下载地址换成内网可达的地址。
     *
     * <p>只替换协议+主机+端口，路径和查询串（含 token、expires、md5）原样保留——
     * 这些参数是 DocumentServer 校验用的，不能动。
     */
    private String resolveDownloadUrl(String downloadUrl) {
        String base = downloadBaseUrl == null ? "" : downloadBaseUrl.trim();
        if (base.isEmpty()) {
            return downloadUrl;
        }
        try {
            URL url = new URL(downloadUrl);
            String prefix = base.replaceAll("/+$", "");
            String query = url.getQuery();
            return prefix + url.getPath() + (query == null || query.isEmpty() ? "" : "?" + query);
        } catch (Exception e) {
            log.info("OnlyOffice 下载地址解析失败，按原地址下载: " + downloadUrl);
            return downloadUrl;
        }
    }

    /**
     * 下载 URL 内容并覆盖本地文件。
     *
     * <p>先落到 .tmp 并校验是 docx（zip 以 "PK" 开头）再替换：DocumentServer 地址配错时
     * 常返回 200 + 一段 HTML 错误页，直接覆盖会把草稿写成垃圾文件，后面转 PDF 才炸，
     * 且原始内容已经丢了。
     */
    private void downloadToFile(String downloadUrl, String filePath) throws IOException {
        String realUrl = resolveDownloadUrl(downloadUrl);
        log.info("OnlyOffice 下载改稿: " + realUrl);
        URL url = new URL(realUrl);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("GET");
        conn.setConnectTimeout(30000);
        conn.setReadTimeout(60000);

        File localFile = new File(filePath);
        File parentDir = localFile.getParentFile();
        if (parentDir != null && !parentDir.exists()) {
            parentDir.mkdirs();
        }

        File tmpFile = new File(filePath + ".tmp");
        try {
            int code = conn.getResponseCode();
            if (code != 200) {
                throw new IOException("下载改稿失败，HTTP " + code + "：" + realUrl);
            }
            try (InputStream is = conn.getInputStream();
                    FileOutputStream fos = new FileOutputStream(tmpFile)) {
                byte[] buffer = new byte[8192];
                int bytesRead;
                while ((bytesRead = is.read(buffer)) != -1) {
                    fos.write(buffer, 0, bytesRead);
                }
                fos.flush();
            }
            long len = tmpFile.length();
            if (len < 4 || !looksLikeDocx(tmpFile)) {
                throw new IOException("下载到的内容不是 docx（" + len + " 字节）：" + realUrl);
            }
            java.nio.file.Files.move(tmpFile.toPath(), localFile.toPath(),
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        } finally {
            if (tmpFile.exists()) {
                tmpFile.delete();
            }
            conn.disconnect();
        }
    }

    /** docx/xlsx 等 OOXML 都是 zip，头两字节固定是 "PK" */
    private boolean looksLikeDocx(File file) {
        try (java.io.FileInputStream in = new java.io.FileInputStream(file)) {
            byte[] head = new byte[2];
            return in.read(head) == 2 && head[0] == 'P' && head[1] == 'K';
        } catch (Exception e) {
            return false;
        }
    }
}
