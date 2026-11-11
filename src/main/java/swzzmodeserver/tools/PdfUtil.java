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
    /**
     * @param wordPath 需要被转换的word全路径带文件名
     * @param pdfPath  转换之后pdf的全路径带文件名
     */
    public static void doc2pdf(String wordPath, String pdfPath) {
        // 验证License 若不验证则转化出的pdf文档会有水印产生
        if (!getLicense()) {
            return;
        }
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
            FontSettings.addFontSubstitutes("仿宋_GB2312", "宋体", "SimSun", "仿宋", "FangSong");

            // 兜底：找不到的字体（Linux 服务器上不会有 Calibri 等 Windows 字体）一律用宋体渲染，
            // 避免 Aspose 拿缺字形的空壳字体凑数，PDF 里出现方形框或问号
            FontSettings.setDefaultFontName("宋体");

            long old = System.currentTimeMillis();
            //新建一个pdf文档
            File file = new File(pdfPath);
            FileOutputStream os = new FileOutputStream(file);
            //Address是将要被转化的word文档
            Document doc = new Document(wordPath);
            doc.save(os, SaveFormat.PDF);
            long now = System.currentTimeMillis();
            os.close();
            //转化用时
            System.out.println("共耗时：" + ((now - old) / 1000.0) + "秒");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

}
