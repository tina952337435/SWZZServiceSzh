package swzzmodeserver.workserver.controller.swzzrtsq;

import org.apache.commons.lang3.time.StopWatch;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import swzzmodeserver.tools.ColumnName;
import swzzmodeserver.tools.ResultUtils;
import swzzmodeserver.workserver.pojo.swzzrtsq.SqkbReportPojo;
import swzzmodeserver.workserver.server.swzzrtsq.SqkbServer;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.util.Map;

@RestController
@RequestMapping("/SWZZ_RTSQ_sqkb")
public class SqkbController {

    @Autowired
    private SqkbServer sqkbServer;

    /**
     * 获取水情快报数据（供前端微调）
     * @param param 包含 stime, etime 等参数
     * @return 前端编辑所需的数据
     */
    @RequestMapping("/getReportData")
    public ResultUtils<SqkbReportPojo> getReportData(@RequestBody ColumnName param) {
        StopWatch watch = new StopWatch();
        watch.start();

        String stime = param.getStime();
        String etime = param.getEtime();
        String excludeStcds = param.getExcludeStcds();

        if (stime == null || etime == null) {
            return new ResultUtils<>(null, "时间参数必传", false, 0, 0);
        }

        ResultUtils<SqkbReportPojo> result = sqkbServer.getReportData(stime, etime, excludeStcds);
        watch.stop();
        result.setElapseTime(watch.getTime());
        return result;
    }

    /**
     * 根据前端编辑的数据生成Word文档并下载
     * @param reportData 前端编辑后的数据
     */
    @RequestMapping("/generateWord")
    public void generateWord(@RequestBody SqkbReportPojo reportData, HttpServletResponse response) {
        sqkbServer.generateWordDownload(reportData, response);
    }

    /**
     * 根据前端编辑的数据生成Word文档，返回文件路径
     * @param reportData 前端编辑后的数据
     * @return 文件路径
     */
    @RequestMapping("/generateWordPath")
    public ResultUtils<Map<String, String>> generateWordPath(@RequestBody SqkbReportPojo reportData) {
        StopWatch watch = new StopWatch();
        watch.start();

        ResultUtils<Map<String, String>> result = sqkbServer.generateWordFromData(reportData);

        watch.stop();
        result.setElapseTime(watch.getTime());
        return result;
    }

    /**
     * 根据前端编辑的数据生成Word文档并预览（在线查看）
     * @param reportData 前端编辑后的数据
     * @param response HttpServletResponse
     */
    @RequestMapping("/previewWord")
    public void previewWord(@RequestBody SqkbReportPojo reportData, HttpServletResponse response) {
        sqkbServer.generateWordInline(reportData, response);
    }

    /**
     * 保存水情快报到服务器
     * @param reportData 前端编辑后的数据
     * @return 文件路径
     */
    @RequestMapping("/saveReport")
    public ResultUtils<Map<String, String>> saveReport(@RequestBody SqkbReportPojo reportData, HttpServletRequest request) {
        StopWatch watch = new StopWatch();
        watch.start();

        ResultUtils<Map<String, String>> result = sqkbServer.saveReportData(reportData, request);

        watch.stop();
        result.setElapseTime(watch.getTime());
        return result;
    }

    /**
     * 校核流程：更新已有Word和PDF文件中的校核人及校核状态
     * @param param 包含 xqkbId（报告ID）、reviewer（新校核人姓名）、checkStatus（校核状态）
     */
    @RequestMapping("/updateReviewer")
    public ResultUtils<Map<String, String>> updateReviewer(@RequestBody Map<String, String> param) {
        StopWatch watch = new StopWatch();
        watch.start();

        String xqkbId = param.get("xqkbId");
        String reviewer = param.get("reviewer");
        String checkStatus = param.get("checkStatus");

        if (xqkbId == null || xqkbId.isEmpty() || reviewer == null || reviewer.isEmpty()) {
            return new ResultUtils<>(null, "参数必传: xqkbId, reviewer", false, 0, 0);
        }

        ResultUtils<Map<String, String>> result = sqkbServer.updateReviewer(xqkbId, reviewer, checkStatus);

        watch.stop();
        result.setElapseTime(watch.getTime());
        return result;
    }

    /**
     * 归档流程：已校核的报告置为「已归档」并锁定（只标记状态，文件不动）。
     * @param param 包含 xqkbId（报告ID）、archiver（归档人，当前登录人）
     */
    @RequestMapping("/archive")
    public ResultUtils<Map<String, String>> archive(@RequestBody Map<String, String> param) {
        StopWatch watch = new StopWatch();
        watch.start();

        String xqkbId = param.get("xqkbId");
        String archiver = param.get("archiver");

        if (xqkbId == null || xqkbId.isEmpty()) {
            return new ResultUtils<>(null, "参数必传: xqkbId", false, 0, 0);
        }

        ResultUtils<Map<String, String>> result = sqkbServer.archiveRecord(xqkbId, archiver);

        watch.stop();
        result.setElapseTime(watch.getTime());
        return result;
    }

    /**
     * 上传审核人线下改好的 docx（multipart/form-data：file + xqkbId）。
     * 覆盖现有 Word 并重新生成 PDF。
     */
    @RequestMapping("/uploadReviewFile")
    public ResultUtils<Map<String, String>> uploadReviewFile(@RequestParam("xqkbId") String xqkbId,
            @RequestParam("file") MultipartFile file) {
        StopWatch watch = new StopWatch();
        watch.start();

        ResultUtils<Map<String, String>> result = sqkbServer.uploadReviewFile(xqkbId, file);

        watch.stop();
        result.setElapseTime(watch.getTime());
        return result;
    }
}
