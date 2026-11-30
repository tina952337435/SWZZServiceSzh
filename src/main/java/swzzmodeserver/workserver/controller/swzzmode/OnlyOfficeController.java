package swzzmodeserver.workserver.controller.swzzmode;

import com.alibaba.fastjson.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import swzzmodeserver.tools.OnlyOfficeJwtUtil;
import swzzmodeserver.tools.ResultUtils;
import swzzmodeserver.workserver.data.swzzflood.XQKB_LISTData;
import swzzmodeserver.workserver.pojo.swzzflood.XQKB_LISTPojo;
import swzzmodeserver.workserver.report.ReportFileLocator;

import javax.servlet.http.HttpServletRequest;
import java.io.File;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * OnlyOffice 编辑器配置接口。
 *
 * <p>前端流程：<br>
 * 1. {@code GET /SWZZ_ONLYOFFICE/config/draft_{draftKey}}（或 {@code report_{xqkbId}}）拿到配置；<br>
 * 2. 用返回的 {@code apiJsUrl} 动态加载 DocumentServer 的 api.js；<br>
 * 3. {@code new DocsAPI.DocEditor("placeholder", data.config)}。
 *
 * <p>配套的保存回调在 {@link OnlyOfficeCallbackController}。
 *
 * <p><b>三个地址必须分清</b>（历史上这块没做完，配置里堆的是一串 localhost）：
 * <ul>
 *   <li>{@code onlyoffice.doc-server.url} —— <b>浏览器</b>要能访问，用来加载 api.js；</li>
 *   <li>{@code onlyoffice.self.url} —— <b>DocumentServer 容器</b>要能访问，用来拉文档（document.url）。
 *       容器里写 localhost 指的是它自己，必须写宿主机/内网地址；</li>
 *   <li>{@code onlyoffice.callback.url} —— 同样是容器访问后端，留空则用 self.url 拼。</li>
 * </ul>
 */
@RestController
@RequestMapping("/SWZZ_ONLYOFFICE")
public class OnlyOfficeController {

    @Autowired
    private XQKB_LISTData xqkbListData;

    @Value("${file.path.templatefilepath}")
    private String templateFilePath;

    /** DocumentServer 地址（浏览器可达），如 http://10.91.2.20:8088 */
    @Value("${onlyoffice.doc-server.url:}")
    private String docServerUrl;

    /** 后端自身地址（DocumentServer 容器可达） */
    @Value("${onlyoffice.self.url:}")
    private String selfUrl;

    /** 保存回调地址；留空 = self.url + /SWZZ_ONLYOFFICE_CALLBACK/save */
    @Value("${onlyoffice.callback.url:}")
    private String callbackUrl;

    /** 与 DocumentServer 的 JWT_SECRET 一致；留空表示没开 JWT */
    @Value("${onlyoffice.jwt.secret:}")
    private String jwtSecret;

    /**
     * 取编辑器配置。
     *
     * @param key      {@code draft_{draftKey}} 或 {@code report_{xqkbId}}
     * @param title    可选，编辑器里显示的文档名（草稿没有正式文件名，建议前端把 generateDraft 返回的 fileName 传进来）
     * @param userName 可选，协同编辑显示的用户名
     * @param userId   可选，协同编辑用户标识
     * @param mode     edit / view，默认 edit
     */
    @GetMapping("/config/{key}")
    public ResultUtils<Map<String, Object>> config(@PathVariable String key,
            @RequestParam(required = false) String title,
            @RequestParam(required = false) String titleB64,
            @RequestParam(required = false) String userName,
            @RequestParam(required = false) String userId,
            @RequestParam(required = false, defaultValue = "edit") String mode,
            HttpServletRequest request) {
        try {
            String baseKey = stripVersion(key);
            boolean edit = !"view".equalsIgnoreCase(mode);

            String documentUrl;
            // 标题里有中文（报表文件名），不能只靠 title 查询参数：
            // TongWeb 解查询串时按平台默认编码（GBK），UTF-8 的百分号编码解出来是
            // 「2026警存按嗷师…」这种乱码。前端同时传 UTF-8 的 Base64，这里优先用它。
            String docTitle = decodeTitle(titleB64, title);
            // OnlyOffice 按 document.key 做缓存，同一个 key 再打开会直接返回上次缓存的版本。
            // 正式报告文件名固定、内容会被覆盖，所以 key 后面要挂文件修改时间；草稿每次生成都是新 UUID，不用挂。
            String documentKey = baseKey;

            if (baseKey.startsWith("draft_")) {
                String draftKey = baseKey.substring("draft_".length());
                File draft = ReportFileLocator.findDraft(templateFilePath, draftKey);
                if (draft == null) {
                    return new ResultUtils<>(null, "草稿文件不存在: " + draftKey, false);
                }
                documentUrl = resolveSelfUrl(request) + "/SWZZ_REPORT_GENERATOR/fileByDraft/" + draftKey;
                if (docTitle == null || docTitle.trim().isEmpty()) {
                    docTitle = "报表草稿.docx";
                }
            } else if (baseKey.startsWith("report_")) {
                String xqkbId = baseKey.substring("report_".length());
                XQKB_LISTPojo record = xqkbListData.selectOne(xqkbId);
                if (record == null || record.getXQKB_FILE() == null) {
                    return new ResultUtils<>(null, "报告记录不存在: " + xqkbId, false);
                }
                File formal = ReportFileLocator.formalFile(templateFilePath, record.getXQKB_TYPE(),
                        record.getXQKB_FILE());
                if (!formal.exists()) {
                    return new ResultUtils<>(null, "报告文件不存在: " + formal.getAbsolutePath(), false);
                }
                documentUrl = resolveSelfUrl(request) + "/SWZZ_REPORT_GENERATOR/file/" + xqkbId;
                documentKey = versionedKey(baseKey, formal.lastModified());
                if (docTitle == null || docTitle.trim().isEmpty()) {
                    docTitle = record.getXQKB_FILE();
                }
            } else {
                return new ResultUtils<>(null, "key 必须以 draft_ 或 report_ 开头: " + key, false);
            }

            JSONObject config = buildConfig(documentKey, documentUrl, docTitle, edit,
                    resolveCallbackUrl(request), userName, userId);
            // 签名要签「不含 token 的 config 原串」——DocumentServer 收到后按同样的串验签
            String token = OnlyOfficeJwtUtil.sign(config.toJSONString(), jwtSecret);
            if (token != null) {
                config.put("token", token);
            }

            String dsUrl = trimTrailingSlash(docServerUrl);
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("documentServerUrl", dsUrl);
            data.put("apiJsUrl", dsUrl + "/web-apps/apps/api/documents/api.js");
            data.put("key", documentKey);
            data.put("jwtEnabled", token != null);
            data.put("config", config);
            return new ResultUtils<>(data, "操作成功", true);
        } catch (Exception e) {
            e.printStackTrace();
            return new ResultUtils<>(null, "获取编辑器配置失败: " + e.getMessage(), false);
        }
    }

    /**
     * 草稿文件状态 —— 前端用来判断「在线编辑的改动有没有回传到服务器」。
     *
     * <p>OnlyOffice 的改稿是通过它的保存回调异步写回 {@code draft_{draftKey}.docx} 的，
     * 浏览器这边无从知道回调什么时候完成。前端在生成时记下 {@code lastModified}，
     * 关掉编辑器后轮询这个接口，直到时间变了（说明改稿落盘）再去做草稿转正。
     */
    @GetMapping("/draftState/{draftKey}")
    public ResultUtils<Map<String, Object>> draftState(@PathVariable String draftKey) {
        try {
            File draft = ReportFileLocator.findDraft(templateFilePath, draftKey);
            Map<String, Object> data = new LinkedHashMap<>();
            if (draft == null || !draft.exists()) {
                data.put("exists", false);
                return new ResultUtils<>(data, "草稿文件不存在", false);
            }
            data.put("exists", true);
            data.put("size", draft.length());
            data.put("lastModified", draft.lastModified());
            return new ResultUtils<>(data, "操作成功", true);
        } catch (Exception e) {
            e.printStackTrace();
            return new ResultUtils<>(null, "获取草稿状态失败: " + e.getMessage(), false);
        }
    }

    /**
     * 正式报告记录的文件信息 + 最近一次保存回调的结果。
     *
     * <p>管理页点「在线编辑」时用：拿到文件名/相对路径去开编辑器、填工具栏；
     * 保存后轮询它，靠 {@code docxModified} 判断改稿有没有写回、靠 {@code lastSave.pdfOk}
     * 判断 PDF 到底转成功没有（回调是异步的，这两件事浏览器自己不看得见）。
     */
    @GetMapping("/recordInfo/{xqkbId}")
    public ResultUtils<Map<String, Object>> recordInfo(@PathVariable String xqkbId) {
        try {
            XQKB_LISTPojo record = xqkbListData.selectOne(xqkbId);
            if (record == null || record.getXQKB_FILE() == null) {
                return new ResultUtils<>(null, "报告记录不存在: " + xqkbId, false);
            }
            File docx = ReportFileLocator.formalFile(templateFilePath, record.getXQKB_TYPE(),
                    record.getXQKB_FILE());
            if (!docx.exists()) {
                return new ResultUtils<>(null, "报告文件不存在: " + docx.getAbsolutePath(), false);
            }
            File pdf = new File(docx.getAbsolutePath().replace(".docx", ".pdf"));
            // 与 generateDraft 返回的路径口径一致：{子目录}/{文件名}，前端直接拼 HttpUrl 就能下载
            String relative = docx.getParentFile().getName() + "/" + docx.getName();

            Map<String, Object> data = new LinkedHashMap<>();
            data.put("xqkbId", xqkbId);
            data.put("title", record.getXQKB_TITLE());
            data.put("reportType", record.getXQKB_TYPE());
            data.put("fileName", docx.getName());
            data.put("docxPath", relative);
            data.put("pdfPath", relative.replace(".docx", ".pdf"));
            data.put("docxModified", docx.lastModified());
            data.put("pdfModified", pdf.exists() ? pdf.lastModified() : 0L);
            data.put("lastSave", OnlyOfficeCallbackController.lastSaveResult(xqkbId));
            return new ResultUtils<>(data, "操作成功", true);
        } catch (Exception e) {
            e.printStackTrace();
            return new ResultUtils<>(null, "获取报告信息失败: " + e.getMessage(), false);
        }
    }

    // ===================== 包内可见的静态工具（回调侧共用） =====================

    static JSONObject buildConfig(String documentKey, String documentUrl, String title, boolean edit,
            String callbackUrl, String userName, String userId) {
        JSONObject document = new JSONObject(true); // 保持插入顺序，方便排查日志
        document.put("fileType", "docx");
        document.put("key", documentKey);
        document.put("title", title);
        document.put("url", documentUrl);

        JSONObject permissions = new JSONObject(true);
        permissions.put("edit", edit);
        permissions.put("download", true);
        permissions.put("print", true);
        document.put("permissions", permissions);

        JSONObject user = new JSONObject(true);
        user.put("id", userId != null && !userId.isEmpty() ? userId : "swzz");
        user.put("name", userName != null && !userName.isEmpty() ? userName : "上海市水文总站");

        JSONObject customization = new JSONObject(true);
        customization.put("autosave", false);   // 关掉自动保存，否则每次改动都回调覆盖文件
        customization.put("forcesave", true);   // 让「保存」按钮走 status=6 强制保存
        customization.put("chat", false);
        customization.put("comments", true);
        customization.put("compactHeader", true);
        customization.put("hideRightMenu", true);
        customization.put("uiTheme", "theme-classic-light");

        JSONObject editorConfig = new JSONObject(true);
        editorConfig.put("mode", edit ? "edit" : "view");
        editorConfig.put("lang", "zh-CN");
        editorConfig.put("callbackUrl", callbackUrl);
        editorConfig.put("user", user);
        editorConfig.put("customization", customization);

        JSONObject config = new JSONObject(true);
        config.put("type", "desktop");
        config.put("documentType", "word");
        config.put("document", document);
        config.put("editorConfig", editorConfig);
        return config;
    }

    /**
     * 取文档标题：优先用前端传的 Base64（UTF-8），解不出来再退回普通参数。
     *
     * <p>为什么不直接用 title：容器解码查询串的编码不一定是 UTF-8（TongWeb 上实测是 GBK），
     * 中文文件名会整串变乱码，而且乱码会被原样写进编辑器配置和 JWT，查起来很费劲。
     */
    private static String decodeTitle(String titleB64, String title) {
        if (titleB64 != null && !titleB64.trim().isEmpty()) {
            try {
                String decoded = new String(java.util.Base64.getDecoder().decode(titleB64.trim()), "UTF-8");
                if (!decoded.isEmpty()) {
                    return decoded;
                }
            } catch (Exception e) {
                // 解不开就当没传，走下面的兜底
            }
        }
        return title;
    }

    /** 正式报告的缓存 key 带版本号，这里去掉 {@code _v<时间戳>} 还原成 {@code report_{id}} */
    static String stripVersion(String key) {
        if (key == null) {
            return null;
        }
        int i = key.lastIndexOf("_v");
        if (i > key.indexOf('_') && key.substring(i + 2).matches("\\d+")) {
            return key.substring(0, i);
        }
        return key;
    }

    static String versionedKey(String baseKey, long lastModifiedMillis) {
        return baseKey + "_v" + lastModifiedMillis;
    }

    private String resolveSelfUrl(HttpServletRequest request) {
        if (selfUrl != null && !selfUrl.trim().isEmpty()) {
            return trimTrailingSlash(selfUrl.trim());
        }
        // 没配就按请求推断（前后端同域部署时是对的；内外网域名不同的话必须显式配 self.url）
        boolean defaultPort = ("http".equals(request.getScheme()) && request.getServerPort() == 80)
                || ("https".equals(request.getScheme()) && request.getServerPort() == 443);
        return request.getScheme() + "://" + request.getServerName()
                + (defaultPort ? "" : ":" + request.getServerPort());
    }

    private String resolveCallbackUrl(HttpServletRequest request) {
        if (callbackUrl != null && !callbackUrl.trim().isEmpty()) {
            return callbackUrl.trim();
        }
        return resolveSelfUrl(request) + "/SWZZ_ONLYOFFICE_CALLBACK/save";
    }

    private static String trimTrailingSlash(String url) {
        if (url == null) {
            return "";
        }
        String s = url.trim();
        while (s.endsWith("/")) {
            s = s.substring(0, s.length() - 1);
        }
        return s;
    }
}
