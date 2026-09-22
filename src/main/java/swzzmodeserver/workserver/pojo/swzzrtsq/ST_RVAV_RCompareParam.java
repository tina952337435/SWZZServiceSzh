package swzzmodeserver.workserver.pojo.swzzrtsq;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.List;

/**
 * 单站多年流量对比 请求参数
 */
@Data
public class ST_RVAV_RCompareParam {

    /**
     * 站码，多个用英文逗号分隔，如 "63405100,63405200"
     */
    @JsonProperty("stcd")
    private String stcd;

    /**
     * 时段类型：day=日（对应 ST_RVAV_R.STTDRCD=1），目前仅支持 day
     */
    @JsonProperty("dateKind")
    private String dateKind;

    /**
     * 开始月日，格式 MM-DD，如 "06-07"
     */
    @JsonProperty("bgTm")
    private String bgTm;

    /**
     * 结束月日，格式 MM-DD，如 "06-29"
     */
    @JsonProperty("endTm")
    private String endTm;

    /**
     * 年份列表，如 [2025, 2026]
     */
    @JsonProperty("years")
    private List<Integer> years;
}
