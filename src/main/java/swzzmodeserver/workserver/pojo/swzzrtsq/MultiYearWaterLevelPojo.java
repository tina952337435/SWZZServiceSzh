package swzzmodeserver.workserver.pojo.swzzrtsq;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

import java.util.List;

/**
 * 单站多年水位对比 请求参数
 */
@Data
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public class MultiYearWaterLevelPojo {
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
    /**
     * 时间类型：day=每日8时，minute=5分钟过程数据
     */
    private String pathname;
}
