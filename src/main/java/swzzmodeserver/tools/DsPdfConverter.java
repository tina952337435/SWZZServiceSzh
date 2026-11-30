package swzzmodeserver.tools;

import com.alibaba.fastjson.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * 用 DocumentServer 自带的转换服务把 docx 转成 PDF。
 *
 * <p><b>为什么需要它</b>：项目里的 Aspose.Words 是 15.8（2015 年），读 OnlyOffice 8.2 保存过的 docx
 * 会抛 {@code FileCorruptedException: The document appears to be corrupted and cannot be loaded}
 * （同一个文件 Word/WPS 打开完全正常，纯属老版本解析不了，DS 会把模板里的 VML 线条改写成
 * DrawingML + {@code mc:AlternateContent}）。POI 生成的原始稿件 Aspose 一直能转，只有被 DS
 * 存过的会炸。DocumentServer 本来就能渲染这份文档（客户就是在它里面编辑的），让它顺手转一份 PDF，
 * 同一个渲染引擎，排版和编辑器里看到的一致。
 *
 * <p>流程：DS 自己按 {@code url} 去拉源文件 → 同步转换 → 返回 {@code fileUrl} → 下载回来。
 * 源文件地址必须是 <b>DS 容器能访问到的</b> 地址（用 onlyoffice.self.url 拼出来）。
 */
public final class DsPdfConverter {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(DsPdfConverter.class);

    private DsPdfConverter() {
    }

    /**
     * @param dsBaseUrl DocumentServer 内网直连地址，如 {@code http://172.16.196.17:8090}
     * @param sourceUrl DS 能访问到的源 docx 地址
     * @param pdfPath   转换结果保存的全路径（先写 .tmp，校验是 PDF 才替换）
     * @param jwtSecret 与 DS 的 JWT_SECRET 一致；留空表示 DS 没开 JWT
     * @param taskKey   转换任务 key（DS 要求唯一化），传草稿 key 或记录 ID
     * @return null 表示成功；否则是失败原因
     */
    public static String convert(String dsBaseUrl, String sourceUrl, String pdfPath,
            String jwtSecret, String taskKey) {
        String base = trimUrl(dsBaseUrl);
        if (base.isEmpty()) {
            return "未配置 DocumentServer 地址（onlyoffice.download.base-url）";
        }
        if (sourceUrl == null || sourceUrl.isEmpty()) {
            return "源文件地址为空";
        }

        JSONObject req = new JSONObject(true); // 保持顺序，签名/日志好对
        req.put("async", false);
        req.put("filetype", "docx");
        req.put("outputtype", "pdf");
        req.put("url", sourceUrl);
        req.put("key", "conv_" + taskKey);
        // 和 config 一样：签名必须算在加 token 之前
        String token = OnlyOfficeJwtUtil.sign(req.toJSONString(), jwtSecret);
        if (token != null) {
            req.put("token", token);
        }

        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(base + "/converter").openConnection();
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(120000);   // 转换是同步的，大文档要等
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            try (java.io.OutputStream os = conn.getOutputStream()) {
                os.write(req.toJSONString().getBytes("UTF-8"));
            }
            int code = conn.getResponseCode();
            String body = readAll(code == 200 ? conn.getInputStream() : conn.getErrorStream());
            if (code != 200) {
                log.warn("DocumentServer /converter HTTP {}：{}", code, body);
                return "DocumentServer /converter HTTP " + code + "：" + body;
            }
            JSONObject resp = JSONObject.parseObject(body);
            Integer err = resp == null ? null : resp.getInteger("error");
            if (err != null && err != 0) {
                log.warn("DocumentServer 转换失败 error={}：{}", err, body);
                return "DocumentServer 转换失败，error=" + err + "：" + body;
            }
            String fileUrl = resp == null ? null : resp.getString("fileUrl");
            if (fileUrl == null || fileUrl.isEmpty()) {
                log.warn("DocumentServer 没返回 fileUrl：{}", body);
                return "DocumentServer 没返回 fileUrl：" + body;
            }
            downloadPdf(fileUrl, pdfPath);
            return null;
        } catch (Exception e) {
            log.warn("DocumentServer 转换异常", e);
            return e.getClass().getSimpleName() + ": " + e.getMessage();
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    /** 下载转换好的 PDF，校验完再替换目标文件（失败不会破坏上一版 PDF） */
    private static void downloadPdf(String url, String targetPath) throws IOException {
        File tmp = new File(targetPath + ".tmp");
        HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
        conn.setConnectTimeout(10000);
        conn.setReadTimeout(60000);
        try {
            try (InputStream is = conn.getInputStream(); FileOutputStream fos = new FileOutputStream(tmp)) {
                byte[] buf = new byte[8192];
                int n;
                while ((n = is.read(buf)) != -1) {
                    fos.write(buf, 0, n);
                }
            }
            if (tmp.length() < 5 || !startsWithPdf(tmp)) {
                throw new IOException("下载到的内容不是 PDF（" + tmp.length() + " 字节）：" + url);
            }
            java.nio.file.Files.move(tmp.toPath(), new File(targetPath).toPath(),
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            log.info("DocumentServer 转换完成: {} ({} 字节)", targetPath, new File(targetPath).length());
        } finally {
            conn.disconnect();
            if (tmp.exists()) {
                tmp.delete();
            }
        }
    }

    private static boolean startsWithPdf(File file) {
        try (FileInputStream in = new FileInputStream(file)) {
            byte[] head = new byte[4];
            return in.read(head) == 4 && head[0] == '%' && head[1] == 'P' && head[2] == 'D' && head[3] == 'F';
        } catch (Exception e) {
            return false;
        }
    }

    private static String readAll(InputStream is) throws IOException {
        if (is == null) {
            return "";
        }
        try (InputStream in = is; ByteArrayOutputStream bos = new ByteArrayOutputStream()) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) != -1) {
                bos.write(buf, 0, n);
            }
            return new String(bos.toByteArray(), "UTF-8");
        }
    }

    private static String trimUrl(String url) {
        String s = url == null ? "" : url.trim();
        while (s.endsWith("/")) {
            s = s.substring(0, s.length() - 1);
        }
        return s;
    }
}
