package swzzmodeserver.tools;

import com.aspose.words.Document;
import com.aspose.words.FontSettings;
import com.aspose.words.License;
import com.aspose.words.SaveFormat;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

/**
 * Word 转 Pdf 帮助类
 *
 * 备注:需要引入 aspose-words-15.8.0-jdk16.jar
 */
public class PdfUtil {

    public static boolean getLicense() {
        boolean result = false;
        try {
            InputStream is = PdfUtil.class.getClassLoader().getResourceAsStream("license.xml");
            License aposeLic = new License();
            aposeLic.setLicense(is);
            result = true;
        } catch (Exception e) {
            e.printStackTrace();
        }
        return result;
    }
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(PdfUtil.class);

    /**
     * @param wordPath 需要被转换的word全路径带文件名
     * @param pdfPath  转换之后pdf的全路径带文件名
     * @return true 表示 PDF 确实生成成功
     */
    public static boolean doc2pdf(String wordPath, String pdfPath) {
        return doc2pdfWithError(wordPath, pdfPath) == null;
    }

    /**
     * Word 转 PDF，并把失败原因返回给调用方。
     *
     * <p>原来的 {@code doc2pdf} 是 void 且把异常全吃掉：转换失败时调用方（报表接口、OnlyOffice 回调）
     * 一律以为成功，前端拿到的是 0 字节或根本没生成的 PDF，只表现为「未能加载 PDF 文档」，
     * 查不出原因。这里改成返回错误信息，并且<b>先写临时文件、成功后才替换</b>——
     * 失败时上一版 PDF 原样保留，不会被截成 0 字节。
     *
     * @return null 表示成功；非 null 是失败原因
     */
    public static String doc2pdfWithError(String wordPath, String pdfPath) {
        // 验证License 若不验证则转化出的pdf文档会有水印产生
        if (!getLicense()) {
            String msg = "Aspose 许可证加载失败（classpath:license.xml）";
            log.error("Word 转 PDF 失败[{}]: {}", wordPath, msg);
            return msg;
        }
        File tmpFile = new File(pdfPath + ".tmp");
        FileOutputStream os = null;
        try {
            // 字体目录：classpath 自带的中文字体（给没装中文字体的 Linux 服务器兜底）+ 系统字体目录。
            // 原来直接用 fontsUrl.getPath()，URL 里的路径在 Windows 上带前导斜杠（/D:/...），
            // 有时被当成有效目录、有时无效，导致开发机和服务器上找到的字体不一样；
            // 这里统一用 File 解析，并且把系统字体目录也加进来，两边行为一致。
            List<File> fontDirs = new ArrayList<>();
            URL fontsUrl = PdfUtil.class.getClassLoader().getResource("fonts");
            if (fontsUrl != null) {
                try {
                    fontDirs.add(new File(fontsUrl.toURI()));
                } catch (Exception ignore) {
                    // jar 包里的资源不是真实目录，取不到就跳过（此时靠系统字体）
                }
            }
            String windir = System.getenv("WINDIR");
            if (windir != null) {
                fontDirs.add(new File(windir, "Fonts"));
            }
            fontDirs.add(new File("/usr/share/fonts"));
            fontDirs.add(new File("/usr/local/share/fonts"));
            List<String> existDirs = new ArrayList<>();
            for (File dir : fontDirs) {
                if (dir.isDirectory()) {
                    existDirs.add(dir.getAbsolutePath());
                }
            }
            if (!existDirs.isEmpty()) {
                FontSettings.setFontsFolders(existDirs.toArray(new String[0]), false);
            }

            // 模板里正文用的是「仿宋_GB2312」，这台机器/服务器上根本没有这个字体，
            // Aspose 会拿它自带的兜底字体凑一个子集，那个子集在 WPS 里数字渲染不出来
            // （PDF 打开看是空白，选中复制却有内容）。显式指定替换成自带的中文字体，
            // 让数字和汉字用同一套字体数据。列多个候选：第一个找不到就用下一个。
            //
            // 顺序很重要：classpath:fonts 里带了 simfang.ttf（仿宋），所以优先用它，
            // PDF 正文才和模板的仿宋一致。原来第一顺位是宋体，PDF 出来是宋体、
            // 跟在线编辑器里看到的仿宋对不上（客户 2026-11-19 指出）。
            // 仿宋找不到时仍会依次退到 FangSong / 宋体 / SimSun，不会没有兜底。
            FontSettings.addFontSubstitutes("仿宋_GB2312", "仿宋", "FangSong", "宋体", "SimSun");

            // 兜底：找不到的字体（Linux 服务器上不会有 Calibri 等 Windows 字体）一律用宋体渲染，
            // 避免 Aspose 拿缺字形的空壳字体凑数，PDF 里出现方形框或问号
            FontSettings.setDefaultFontName("宋体");

            long old = System.currentTimeMillis();
            // 先写临时文件：转换中途失败时不会把上一版 PDF 截成 0 字节
            os = new FileOutputStream(tmpFile);
            //Address是将要被转化的word文档
            Document doc = new Document(wordPath);
            doc.save(os, SaveFormat.PDF);
            os.close();
            os = null;
            long now = System.currentTimeMillis();

            // 转换成功才替换正式文件
            java.nio.file.Files.move(tmpFile.toPath(), new File(pdfPath).toPath(),
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            //转化用时
            log.info("Word 转 PDF 成功[{}] 共耗时：{}秒", pdfPath, ((now - old) / 1000.0));
            return null;
        } catch (Throwable e) {
            // Aspose 在缺字体/文档结构异常时会抛各种 RuntimeException，统一抓 Throwable
            String msg = e.getClass().getSimpleName() + ": " + e.getMessage();
            log.error("Word 转 PDF 失败: {} -> {}", wordPath, pdfPath, e);
            return msg;
        } finally {
            if (os != null) {
                try {
                    os.close();
                } catch (Exception ignore) {
                }
            }
            if (tmpFile.exists()) {
                tmpFile.delete();
            }
        }
    }

}
