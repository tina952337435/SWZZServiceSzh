package swzzmodeserver.tools;

import org.apache.poi.xwpf.usermodel.*;
import org.apache.xmlbeans.XmlCursor;
import org.apache.xmlbeans.XmlObject;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTFonts;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTHdrFtr;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTOnOff;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTPPr;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTR;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTRPr;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.STOnOff;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * DOCX 占位符替换工具类
 * 支持文本占位符替换、图片占位符替换、表格数据填充
 *
 * 占位符格式: $key$
 */
public class DocxReplaceUtil {

    /** 占位符正则：匹配 $xxx$ 格式 */
    private static final Pattern PLACEHOLDER_PATTERN = Pattern.compile("\\$([^$]+)\\$");

    /** wordprocessingml 主命名空间 */
    private static final String W_NS = "http://schemas.openxmlformats.org/wordprocessingml/2006/main";

    /**
     * 替换文档中的所有文本占位符
     * 自动处理段落和表格中的占位符
     *
     * @param doc          XWPFDocument 文档对象
     * @param placeholders 占位符映射 (key → value)，key 不带 $ 符号
     */
    public static void replaceText(XWPFDocument doc, Map<String, String> placeholders) {
        if (placeholders == null || placeholders.isEmpty()) {
            return;
        }

        // 1. 替换普通段落中的占位符
        for (XWPFParagraph paragraph : doc.getParagraphs()) {
            replaceInParagraph(paragraph, placeholders);
        }

        // 2. 替换表格中的占位符
        for (XWPFTable table : doc.getTables()) {
            for (XWPFTableRow row : table.getRows()) {
                for (XWPFTableCell cell : row.getTableCells()) {
                    for (XWPFParagraph paragraph : cell.getParagraphs()) {
                        replaceInParagraph(paragraph, placeholders);
                    }
                }
            }
        }
    }

    /**
     * 替换段落中的占位符
     * 处理 Word 自动拆分 run 的情况：先合并相邻 run 中包含 $ 的文本，再替换
     */
    private static void replaceInParagraph(XWPFParagraph paragraph, Map<String, String> placeholders) {
        List<XWPFRun> runs = paragraph.getRuns();
        if (runs == null || runs.isEmpty()) {
            return;
        }

        // 将 runs 按 $ 符号分组，合并属于同一个占位符的相邻 runs
        // 策略：遍历所有 runs，收集文本，识别 $...$ 模式，替换后回写
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            String placeholder = "$" + entry.getKey() + "$";
            String replacement = entry.getValue() != null ? entry.getValue() : "";

            // 先尝试在单个 run 中替换（大多数情况）
            boolean found = false;
            for (XWPFRun run : runs) {
                String text = run.getText(0);
                if (text != null && text.contains(placeholder)) {
                    run.setText(text.replace(placeholder, replacement), 0);
                    found = true;
                }
            }

            // 如果单个 run 中没找到完整占位符，尝试跨 run 合并替换
            if (!found) {
                replaceCrossRun(paragraph, runs, placeholder, replacement);
            }
        }
    }

    /**
     * 处理占位符被 Word 拆分到多个 run 中的情况
     * 例如: run1="$typhoon" run2="Title$" → 合并后替换
     */
    private static void replaceCrossRun(XWPFParagraph paragraph, List<XWPFRun> runs,
            String placeholder, String replacement) {
        // 收集所有 run 的文本
        StringBuilder fullText = new StringBuilder();
        for (XWPFRun run : runs) {
            String text = run.getText(0);
            fullText.append(text != null ? text : "");
        }

        String combined = fullText.toString();
        if (!combined.contains(placeholder)) {
            return; // 该占位符不在这个段落中
        }

        // 找到了跨 run 的占位符，进行替换
        String replaced = combined.replace(placeholder, replacement);

        // 清空所有 run，将替换后的文本写入第一个 run
        for (int i = 0; i < runs.size(); i++) {
            if (i == 0) {
                runs.get(i).setText(replaced, 0);
            } else {
                runs.get(i).setText("", 0);
            }
        }
    }

    /**
     * 替换图片占位符
     * 找到包含指定占位符的段落，清除原内容，插入图片和题注
     *
     * @param doc         XWPFDocument 文档对象
     * @param placeholder 占位符 key（不带 $ 符号），如 "typhoonImage"
     * @param imagePath   图片文件完整路径
     * @param caption     图片题注，如 "图1 台风路径预报图"
     */
    public static void replaceImage(XWPFDocument doc, String placeholder, String imagePath, String caption) {
        // 默认限宽 480px × 330px（约 360pt × 247pt）
        replaceImage(doc, placeholder, imagePath, caption, 480 * 9525, 330 * 9525);
    }

    /**
     * 带尺寸上限的图片替换。
     *
     * @param maxWidthEMU  最大宽度（EMU）；1pt = 12700 EMU，1px(96dpi) = 9525 EMU
     * @param maxHeightEMU 最大高度（EMU）
     */
    public static void replaceImage(XWPFDocument doc, String placeholder, String imagePath, String caption,
            int maxWidthEMU, int maxHeightEMU) {
        if (imagePath == null || imagePath.isEmpty()) {
            return;
        }
        File imageFile = new File(imagePath);
        if (!imageFile.exists()) {
            return;
        }

        String fullPlaceholder = "$" + placeholder + "$";

        // 先在普通段落中查找
        for (XWPFParagraph paragraph : doc.getParagraphs()) {
            if (replaceImageInParagraph(paragraph, fullPlaceholder, imagePath, caption,
                    maxWidthEMU, maxHeightEMU)) {
                return; // 替换成功后退出
            }
        }

        // 再在表格中查找
        for (XWPFTable table : doc.getTables()) {
            for (XWPFTableRow row : table.getRows()) {
                for (XWPFTableCell cell : row.getTableCells()) {
                    for (XWPFParagraph paragraph : cell.getParagraphs()) {
                        if (replaceImageInParagraph(paragraph, fullPlaceholder, imagePath, caption,
                                maxWidthEMU, maxHeightEMU)) {
                            return;
                        }
                    }
                }
            }
        }
    }

    /**
     * 在段落中替换图片占位符
     */
    private static boolean replaceImageInParagraph(XWPFParagraph paragraph, String placeholder,
            String imagePath, String caption, int maxWidthEMU, int maxHeightEMU) {
        // 检查段落是否包含该占位符
        StringBuilder sb = new StringBuilder();
        for (XWPFRun run : paragraph.getRuns()) {
            String text = run.getText(0);
            if (text != null) {
                sb.append(text);
            }
        }
        if (!sb.toString().contains(placeholder)) {
            return false;
        }

        try {
            // 清除段落原有内容
            for (int i = paragraph.getRuns().size() - 1; i >= 0; i--) {
                paragraph.removeRun(i);
            }

            // 设置段落居中对齐
            paragraph.setAlignment(ParagraphAlignment.CENTER);
            // 图片段落若带「固定行高 / 首行缩进」，会把图片裁掉或挤偏（模板里图3-3/3-4 就是这种），清掉
            paragraph.setSpacingBetween(1.0);
            paragraph.setIndentationFirstLine(0);

            // 读取图片尺寸
            int imgWidth = 400;
            int imgHeight = 250;
            try (ImageInputStream iis = ImageIO.createImageInputStream(new File(imagePath))) {
                Iterator<ImageReader> readers = ImageIO.getImageReaders(iis);
                if (readers.hasNext()) {
                    ImageReader reader = readers.next();
                    reader.setInput(iis);
                    imgWidth = reader.getWidth(0);
                    imgHeight = reader.getHeight(0);
                    reader.dispose();
                }
            } catch (Exception e) {
                // 降级使用默认尺寸
            }

            // 按最大展示宽度等比缩放
            int heightEMU = (int) ((double) imgHeight / imgWidth * maxWidthEMU);
            if (heightEMU > maxHeightEMU) {
                heightEMU = maxHeightEMU;
                maxWidthEMU = (int) ((double) imgWidth / imgHeight * maxHeightEMU);
            }

            // 插入图片
            XWPFRun picRun = paragraph.createRun();
            FileInputStream fis = new FileInputStream(imagePath);
            byte[] imageBytes = new byte[(int) new File(imagePath).length()];
            fis.read(imageBytes);
            fis.close();
            picRun.addPicture(new java.io.ByteArrayInputStream(imageBytes),
                    getPictureType(imagePath), imagePath, maxWidthEMU, heightEMU);

            // 添加换行和图片题注（caption 为空时不加，避免图片后出现空白行）
            if (caption != null && !caption.isEmpty()) {
                XWPFRun breakRun = paragraph.createRun();
                breakRun.addBreak();

                XWPFRun captionRun = paragraph.createRun();
                captionRun.setText(caption);
                captionRun.setFontSize(12);
                captionRun.setFontFamily("仿宋_GB2312");
            }

            return true;
        } catch (Exception e) {
            e.printStackTrace();
            // 失败时插入占位文本
            XWPFRun errorRun = paragraph.createRun();
            errorRun.setText("[" + caption + "]");
            errorRun.setFontSize(12);
            return true;
        }
    }

    /**
     * 根据文件扩展名获取 POI 图片类型
     */
    private static int getPictureType(String imagePath) {
        String lower = imagePath.toLowerCase();
        if (lower.endsWith(".png")) return XWPFDocument.PICTURE_TYPE_PNG;
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) return XWPFDocument.PICTURE_TYPE_JPEG;
        if (lower.endsWith(".gif")) return XWPFDocument.PICTURE_TYPE_GIF;
        if (lower.endsWith(".bmp")) return XWPFDocument.PICTURE_TYPE_BMP;
        return XWPFDocument.PICTURE_TYPE_PNG; // 默认
    }

    /**
     * 填充表格数据
     * 从指定行开始，用 data 中的行数据填充表格
     *
     * @param doc        XWPFDocument 文档对象
     * @param tableIndex 表格索引（0-based，第几个表格）
     * @param data       表格数据，每个 String[] 是一行
     * @param startRow   从表格的第几行开始填充（0-based，默认表头占第0行，数据从第1行开始）
     */
    public static void fillTable(XWPFDocument doc, int tableIndex, List<String[]> data, int startRow) {
        if (data == null || data.isEmpty()) {
            return;
        }

        List<XWPFTable> tables = doc.getTables();
        if (tables == null || tableIndex >= tables.size()) {
            return;
        }

        XWPFTable table = tables.get(tableIndex);
        List<XWPFTableRow> rows = table.getRows();

        for (int i = 0; i < data.size(); i++) {
            int rowIdx = startRow + i;
            if (rowIdx >= rows.size()) {
                // 行不够，创建新行
                XWPFTableRow newRow = table.createRow();
                fillRow(newRow, data.get(i));
            } else {
                fillRow(rows.get(rowIdx), data.get(i));
            }
        }
    }

    /**
     * 填充表格中的一行数据
     */
    private static void fillRow(XWPFTableRow row, String[] rowData) {
        List<XWPFTableCell> cells = row.getTableCells();
        for (int j = 0; j < rowData.length && j < cells.size(); j++) {
            XWPFTableCell cell = cells.get(j);
            // 清除单元格原有文本
            List<XWPFParagraph> paragraphs = cell.getParagraphs();
            if (!paragraphs.isEmpty()) {
                XWPFParagraph p = paragraphs.get(0);
                List<XWPFRun> runs = p.getRuns();
                if (!runs.isEmpty()) {
                    runs.get(0).setText(rowData[j] != null ? rowData[j] : "", 0);
                    // 清除多余的 runs
                    for (int k = 1; k < runs.size(); k++) {
                        runs.get(k).setText("", 0);
                    }
                } else {
                    XWPFRun run = p.createRun();
                    run.setText(rowData[j] != null ? rowData[j] : "");
                }
            }
        }
    }

    /**
     * 关闭 Word「自动调整中文与西文/数字之间的间距」（段落属性 autoSpaceDE / autoSpaceDN）。
     *
     * <p>Word 里这个间距很窄，看着正常；但 Aspose.Words（{@code PdfUtil.doc2pdf}）转 PDF 时按该项
     * 插入的间距明显更宽，于是 PDF 里每个数字/英文前后都多出一个空格（如「降水量 61.3mm」）。
     * 生成的 docx 本身是连续的（「降水量61.3mm」），所以只在 PDF 里看得出来。
     * 这里给每个段落显式写 autoSpaceDE/DN=0，Word 与 PDF 就一致了。
     */
    public static void disableAsianAutoSpace(XWPFDocument doc) {
        for (XWPFParagraph p : doc.getParagraphs()) {
            disableAsianAutoSpace(p);
        }
        for (XWPFTable table : doc.getTables()) {
            for (XWPFTableRow row : table.getRows()) {
                for (XWPFTableCell cell : row.getTableCells()) {
                    for (XWPFParagraph p : cell.getParagraphs()) {
                        disableAsianAutoSpace(p);
                    }
                }
            }
        }
        for (XWPFHeader header : doc.getHeaderList()) {
            for (XWPFParagraph p : header.getParagraphs()) {
                disableAsianAutoSpace(p);
            }
        }
        for (XWPFFooter footer : doc.getFooterList()) {
            for (XWPFParagraph p : footer.getParagraphs()) {
                disableAsianAutoSpace(p);
            }
        }
    }

    /**
     * 给页眉/页脚里的所有文字显式指定字体。
     *
     * <p>页脚的页码段落来自模板的 footer 样式，该样式用的是「主题字体」（asciiTheme=minorHAnsi，
     * 主题里是 Calibri），run 上没有写死字体名。Aspose 转 PDF 时按主题字体去取 Calibri，生成的
     * 嵌入子集里只有字形 'A'、没有 '1'，页码字符被映射到 .notdef，WPS / 浏览器里就显示成一个
     * 方框或问号（内容能选中复制，看着却是乱码）。正文数字没这问题，因为正文 run 写死了中文字体。
     * 这里把页眉页脚的字体也写死成中文字体，页码就和正文一起用同一套字体数据。
     */
    public static void forceHeaderFooterFont(XWPFDocument doc, String family) {
        for (XWPFHeader header : doc.getHeaderList()) {
            forceRunFont(header._getHdrFtr(), family);
        }
        for (XWPFFooter footer : doc.getFooterList()) {
            forceRunFont(footer._getHdrFtr(), family);
        }
    }

    /**
     * 页码段落包在 w:sdt（内容控件）里，POI 的 getParagraphs() 取不到 sdt 内部的段落，
     * 所以这里直接在 XML 层用 XPath 找所有 w:r 逐个写 rFonts。
     */
    private static void forceRunFont(CTHdrFtr hdr, String family) {
        XmlCursor cursor = hdr.newCursor();
        try {
            cursor.selectPath("declare namespace w='" + W_NS + "' .//w:r");
            while (cursor.toNextSelection()) {
                XmlObject obj = cursor.getObject();
                if (!(obj instanceof CTR)) {
                    continue;
                }
                CTR ctr = (CTR) obj;
                CTRPr rPr = ctr.isSetRPr() ? ctr.getRPr() : ctr.addNewRPr();
                CTFonts fonts = rPr.isSetRFonts() ? rPr.getRFonts() : rPr.addNewRFonts();
                fonts.setAscii(family);
                fonts.setHAnsi(family);
                fonts.setEastAsia(family);
                fonts.setCs(family);
            }
        } finally {
            cursor.dispose();
        }
    }

    /**
     * 把正文/表格/页眉页脚里所有 run 的西文字体（ascii/hAnsi/cs）统一改成指定字体，
     * 中文字体（eastAsia）保持不动——这样数字、英文字母用新罗马（Times New Roman），
     * 中文继续用模板里的宋体/仿宋。客户要求报表里的数字都要用 Times New Roman。
     *
     * <p>只改 ascii/hAnsi/cs、不碰 eastAsia 是关键：数字走西文字体槽，中文走 eastAsia 槽，
     * 各归各的字体，互不影响。
     */
    public static void forceNumberFont(XWPFDocument doc, String asciiFont) {
        for (XWPFParagraph p : doc.getParagraphs()) {
            setRunAsciiFont(p, asciiFont);
        }
        for (XWPFTable table : doc.getTables()) {
            for (XWPFTableRow row : table.getRows()) {
                for (XWPFTableCell cell : row.getTableCells()) {
                    for (XWPFParagraph p : cell.getParagraphs()) {
                        setRunAsciiFont(p, asciiFont);
                    }
                }
            }
        }
        // 页眉页脚的 run 可能包在 w:sdt 里，POI getParagraphs 取不到，走 XML 层（同 forceHeaderFooterFont）
        for (XWPFHeader header : doc.getHeaderList()) {
            setHdrFtrAsciiFont(header._getHdrFtr(), asciiFont);
        }
        for (XWPFFooter footer : doc.getFooterList()) {
            setHdrFtrAsciiFont(footer._getHdrFtr(), asciiFont);
        }
    }

    private static void setRunAsciiFont(XWPFParagraph p, String asciiFont) {
        for (XWPFRun run : p.getRuns()) {
            CTRPr rPr = run.getCTR().isSetRPr() ? run.getCTR().getRPr() : run.getCTR().addNewRPr();
            CTFonts fonts = rPr.isSetRFonts() ? rPr.getRFonts() : rPr.addNewRFonts();
            fonts.setAscii(asciiFont);
            fonts.setHAnsi(asciiFont);
            fonts.setCs(asciiFont);
        }
    }

    /** 页眉页脚里只改西文字体（eastAsia 不动，页码数字走 ascii 槽变成新罗马） */
    private static void setHdrFtrAsciiFont(CTHdrFtr hdr, String asciiFont) {
        XmlCursor cursor = hdr.newCursor();
        try {
            cursor.selectPath("declare namespace w='" + W_NS + "' .//w:r");
            while (cursor.toNextSelection()) {
                XmlObject obj = cursor.getObject();
                if (!(obj instanceof CTR)) {
                    continue;
                }
                CTR ctr = (CTR) obj;
                CTRPr rPr = ctr.isSetRPr() ? ctr.getRPr() : ctr.addNewRPr();
                CTFonts fonts = rPr.isSetRFonts() ? rPr.getRFonts() : rPr.addNewRFonts();
                fonts.setAscii(asciiFont);
                fonts.setHAnsi(asciiFont);
                fonts.setCs(asciiFont);
            }
        } finally {
            cursor.dispose();
        }
    }

    private static void disableAsianAutoSpace(XWPFParagraph p) {
        CTPPr pPr = p.getCTP().getPPr();
        if (pPr == null) {
            pPr = p.getCTP().addNewPPr();
        }
        CTOnOff de = pPr.isSetAutoSpaceDE() ? pPr.getAutoSpaceDE() : pPr.addNewAutoSpaceDE();
        de.setVal(STOnOff.X_0);
        CTOnOff dn = pPr.isSetAutoSpaceDN() ? pPr.getAutoSpaceDN() : pPr.addNewAutoSpaceDN();
        dn.setVal(STOnOff.X_0);
    }

    /** 修订整段丢弃：w:ins（校对批语）/ w:del / w:moveFrom / w:moveTo */
    private static final Pattern P_REVISION_BLOCK = Pattern.compile(
            "<w:(?:ins|del|moveFrom|moveTo)\\b[^>]*>.*?</w:(?:ins|del|moveFrom|moveTo)>",
            Pattern.DOTALL);

    /** 格式修订记录（成对写法）：<w:rPrChange ...>...</w:rPrChange> 等 */
    private static final Pattern P_CHANGE_BLOCK = Pattern.compile(
            "<w:(rPrChange|pPrChange|sectPrChange|tblPrChange|tblPrExChange|tblGridChange"
                    + "|tcPrChange|trPrChange|numberingChange)\\b[^>]*>.*?</w:\\1>",
            Pattern.DOTALL);

    /** 格式修订记录（自闭合写法）与批注锚点 */
    private static final Pattern P_CHANGE_SELF_CLOSING = Pattern.compile(
            "<w:(?:rPrChange|pPrChange|sectPrChange|tblPrChange|tblPrExChange|tblGridChange"
                    + "|tcPrChange|trPrChange|numberingChange|commentRangeStart|commentRangeEnd"
                    + "|commentReference)\\b[^>]*/>");

    /**
     * 去掉模板里的修订痕迹与批注锚点，返回一个干净模板文件。
     *
     * <p>客户给的原稿常带修订（模板 settings.xml 里 {@code w:trackRevisions=1} 时，谁打开改一笔都
     * 会记成修订）。这些 {@code w:ins}/{@code w:del} 会把一段文字拆成多个 run，占位符匹配不上，
     * 出报还会带着修订标记。这里统一丢弃：{@code w:ins} 连同内容一起删（模板里的插入通常是校对
     * 人写的批语），{@code w:del} 同样删（等于接受删除），其余 {@code *Change} 只删记录、保留当前值。
     *
     * <p>不直接改已加载的 {@link XWPFDocument}：在 DOM 层删节点会让 POI 缓存的 run 变成孤儿，后面
     * {@code getText()} 抛 {@code XmlValueDisconnectedException}。所以这里在 zip/XML 文本层处理，
     * 在 {@code new XWPFDocument(...)} 之前调用。
     *
     * @param template 模板文件
     * @return 原文件（无修订时）或清理后的临时文件（{@code deleteOnExit}）
     */
    public static File stripTrackedChanges(File template) throws IOException {
        if (template == null || !template.isFile()) {
            return template;
        }
        Map<String, byte[]> cleanedParts = new LinkedHashMap<>();
        try (ZipFile zip = new ZipFile(template)) {
            Enumeration<? extends ZipEntry> entries = zip.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                if (!isXmlPart(entry.getName())) {
                    continue;
                }
                String xml = new String(readAll(zip.getInputStream(entry)), StandardCharsets.UTF_8);
                String cleaned = stripRevisions(xml);
                if (!cleaned.equals(xml)) {
                    cleanedParts.put(entry.getName(), cleaned.getBytes(StandardCharsets.UTF_8));
                }
            }
        }
        if (cleanedParts.isEmpty()) {
            return template;
        }

        File cleanedFile = File.createTempFile("tpl-clean-", ".docx");
        cleanedFile.deleteOnExit();
        try (ZipFile zip = new ZipFile(template);
             ZipOutputStream out = new ZipOutputStream(new FileOutputStream(cleanedFile))) {
            Enumeration<? extends ZipEntry> entries = zip.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                byte[] data = cleanedParts.containsKey(entry.getName())
                        ? cleanedParts.get(entry.getName())
                        : readAll(zip.getInputStream(entry));
                ZipEntry target = new ZipEntry(entry.getName());
                target.setTime(entry.getTime());
                out.putNextEntry(target);
                out.write(data);
                out.closeEntry();
            }
        }
        return cleanedFile;
    }

    /** 对一段 OOXML 文本做修订清理 */
    private static String stripRevisions(String xml) {
        String out = P_REVISION_BLOCK.matcher(xml).replaceAll("");
        out = P_CHANGE_BLOCK.matcher(out).replaceAll("");
        out = P_CHANGE_SELF_CLOSING.matcher(out).replaceAll("");
        return out;
    }

    /** 只处理 word/ 下的 xml 正文（document.xml / header*.xml / footer*.xml 等） */
    private static boolean isXmlPart(String name) {
        return name.startsWith("word/") && name.endsWith(".xml");
    }

    private static byte[] readAll(java.io.InputStream in) throws IOException {
        java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) {
            bos.write(buf, 0, n);
        }
        in.close();
        return bos.toByteArray();
    }

    /**
     * 按正则把 docx 正文/表格/页眉页脚里的文字换掉（直接改文件）。
     *
     * <p><b>为什么不用 Aspose</b>：校核环节原来是 Aspose 打开 docx 用 {@code getRange().replace}
     * 改「校核：XXX」，但 Aspose 是 15.8（2015 年），读不了 OnlyOffice 8.2 存过的 docx
     * （抛 {@code FileCorruptedException}，见 {@link DsPdfConverter}）。改成在线编辑后，
     * 待校核的文件一定被 DocumentServer 重写过，Aspose 这条路必然走不通，得用 POI。
     *
     * <p>OnlyOffice 常把一段文字拆成多个 run（{@code w:r}），占位符/正则会跨 run 断开，
     * 所以先按段落把所有 run 的文字拼起来匹配，命中后再回写到各自的 run：
     * 匹配区间内的文字整体换成 {@code replacement}，段落里其余文字和它们的格式原样保留。
     * 从后往前替换，前面的下标不受影响。
     *
     * @param docxFile    要改的 docx
     * @param pattern     要匹配的文字
     * @param replacement 替换成的文字
     * @return 替换掉的处数（0 表示文件里没有这段文字）
     */
    public static int replaceRegex(File docxFile, Pattern pattern, String replacement) throws IOException {
        XWPFDocument doc;
        try (FileInputStream in = new FileInputStream(docxFile)) {
            doc = new XWPFDocument(in);
        }
        int count = 0;
        try {
            for (XWPFParagraph p : doc.getParagraphs()) {
                count += replaceInParagraphByPattern(p, pattern, replacement);
            }
            for (XWPFTable table : doc.getTables()) {
                for (XWPFTableRow row : table.getRows()) {
                    for (XWPFTableCell cell : row.getTableCells()) {
                        for (XWPFParagraph p : cell.getParagraphs()) {
                            count += replaceInParagraphByPattern(p, pattern, replacement);
                        }
                    }
                }
            }
            for (XWPFHeader header : doc.getHeaderList()) {
                for (XWPFParagraph p : header.getParagraphs()) {
                    count += replaceInParagraphByPattern(p, pattern, replacement);
                }
            }
            for (XWPFFooter footer : doc.getFooterList()) {
                for (XWPFParagraph p : footer.getParagraphs()) {
                    count += replaceInParagraphByPattern(p, pattern, replacement);
                }
            }
            if (count > 0) {
                // 先写临时文件再替换：写一半失败不会把原稿弄坏
                File tmp = new File(docxFile.getAbsolutePath() + ".tmp");
                try (FileOutputStream out = new FileOutputStream(tmp)) {
                    doc.write(out);
                }
                java.nio.file.Files.move(tmp.toPath(), docxFile.toPath(),
                        java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            try {
                doc.close();
            } catch (Exception ignore) {
            }
        }
        return count;
    }

    /** 段落级的正则替换，返回替换处数；跨 run 的匹配也能命中（见 {@link #replaceRegex}） */
    private static int replaceInParagraphByPattern(XWPFParagraph paragraph, Pattern pattern, String replacement) {
        List<XWPFRun> runs = paragraph.getRuns();
        if (runs == null || runs.isEmpty()) {
            return 0;
        }
        List<String> texts = new ArrayList<>();
        StringBuilder sb = new StringBuilder();
        for (XWPFRun run : runs) {
            String t = run.getText(0);
            t = t == null ? "" : t;
            texts.add(t);
            sb.append(t);
        }

        List<int[]> hits = new ArrayList<>();
        Matcher m = pattern.matcher(sb);
        while (m.find()) {
            hits.add(new int[] { m.start(), m.end() });
        }
        if (hits.isEmpty()) {
            return 0;
        }

        for (int k = hits.size() - 1; k >= 0; k--) {
            int start = hits.get(k)[0];
            int end = hits.get(k)[1];
            boolean inserted = false;
            int pos = 0;
            for (int i = 0; i < runs.size(); i++) {
                String t = texts.get(i);
                int rs = pos;
                int re = pos + t.length();
                pos = re;
                int from = Math.min(Math.max(start, rs), re) - rs;
                int to = Math.min(Math.max(end, rs), re) - rs;
                if (from >= to) {
                    continue;   // 这一段（run）没被匹配区间覆盖
                }
                String nt = t.substring(0, from) + (inserted ? "" : replacement) + t.substring(to);
                inserted = true;
                runs.get(i).setText(nt, 0);
                texts.set(i, nt);
            }
        }
        return hits.size();
    }

    /**
     * 获取文档中所有段落文本（调试用）
     */
    public static String getAllText(XWPFDocument doc) {
        StringBuilder sb = new StringBuilder();
        for (XWPFParagraph p : doc.getParagraphs()) {
            sb.append(p.getText()).append("\n");
        }
        return sb.toString();
    }
}
