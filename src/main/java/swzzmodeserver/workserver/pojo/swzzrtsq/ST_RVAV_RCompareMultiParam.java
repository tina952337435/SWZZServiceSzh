package swzzmodeserver.workserver.pojo.swzzrtsq;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.List;

/**
 * 多站同期流量对比 请求参数
 */
@Data
public class ST_RVAV_RCompareMultiParam {

    /** 站码数组，如 ["63405100","63405320"] */
    @JsonProperty("stcds")
    private List<String> stcds;

    /** 开始日期，yyyy-MM-dd */
    @JsonProperty("bgTime")
    private String bgTime;

    /** 结束日期，yyyy-MM-dd */
    @JsonProperty("endTime")
    private String endTime;
}
