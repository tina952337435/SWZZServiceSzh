package swzzmodeserver.workserver.report;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 报表生成结果
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ReportResult {

    /** XQKB_LIST 记录ID（确认保存后才有值，草稿阶段为 null） */
    private String xqkbId;

    /** 草稿标识（generateDraft 返回，用于 confirmDraft 和文件访问） */
    private String draftKey;

    /** 生成的 DOCX 文件名 */
    private String fileName;

    /** DOCX 文件完整路径 */
    private String docxPath;

    /** PDF 文件完整路径（确认保存后才有值） */
    private String pdfPath;

    /** 草稿文件最后修改时间（毫秒），用于判断在线编辑的内容有没有回传到服务器 */
    private Long draftModified;

    /** 草稿在生成之后是否被改过（false = OnlyOffice 的改稿没落盘，编辑内容会丢） */
    private Boolean draftEdited;

    /** PDF 是否生成成功（草稿转正时回填；null 表示该接口不涉及 PDF） */
    private Boolean pdfOk;

    /** PDF 生成失败的原文原因（pdfOk=false 时有值，供前端提示/排查） */
    private String pdfError;

    /** 期号（确认保存后才有值） */
    private Integer qihao;

    /** 报表类型 */
    private String reportType;

    /** 提取到的报表数据（占位符+表格+图片等，供前端展示） */
    private Object content;
}
