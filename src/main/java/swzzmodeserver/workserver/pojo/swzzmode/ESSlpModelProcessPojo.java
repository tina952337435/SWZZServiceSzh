package swzzmodeserver.workserver.pojo.swzzmode;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;
import org.springframework.stereotype.Component;

/**
 * 水利片模型过程曲线快照（ES_SLP_MODEL_PROCESS）
 */
@Component
@Data
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public class ESSlpModelProcessPojo {
    private String ID;              // 主键
    private String BATCH_ID;        // 批次号
    private String SLP_NAME;        // 水利片名
    private String TYPHOON_CODE;    // 台风编号
    private String TYPE;            // 排涝能力类型(24h等)
    private String TM;              // 时间(yyyy-MM-dd HH:mm:ss)
    private Double SW;              // 水位
    private Double XSL;             // 蓄量
}
