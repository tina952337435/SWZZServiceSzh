package swzzmodeserver.workserver.pojo.swzzrtsq;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

import java.util.List;

/**
 * 单站多年降雨分析 请求参数
 */
@Data
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public class MultiYearRainAnalysisPojo {
    /**
     * 站码
     */
    private String stcd;
    /**
     * 年份列表
     */
    private List<Integer> years;
    /**
     * 开始日期（MM-dd）
     */
    private String bgTime;
    /**
     * 结束日期（MM-dd）
     */
    private String endTime;
}
