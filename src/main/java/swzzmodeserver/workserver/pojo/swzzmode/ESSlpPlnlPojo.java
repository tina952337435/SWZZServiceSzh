package swzzmodeserver.workserver.pojo.swzzmode;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;
import org.springframework.stereotype.Component;

/**
 * 水利片排涝能力明细（按台风维度）
 */
@Component
@Data
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public class ESSlpPlnlPojo {
    private String ID;              // 主键
    private String SLP_ID;          // 片区名称
    private String TYPHOON_CODE;    // 台风编号
    private String TYPHOON_NAME;    // 台风名称
    private String TYPE;            // 类型
    private Double PLNL;            // 排涝能力
    private String MODITIME;        // 修改时间
}
