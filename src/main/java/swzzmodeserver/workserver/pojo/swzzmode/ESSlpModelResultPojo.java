package swzzmodeserver.workserver.pojo.swzzmode;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;
import org.springframework.stereotype.Component;

/**
 * 水利片模型结果快照（ES_SLP_MODEL_RESULT）
 */
@Component
@Data
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public class ESSlpModelResultPojo {
    private String ID;              // 主键
    private String BATCH_ID;        // 批次号
    private String SLP_NAME;        // 水利片名
    private String TYPHOON_CODE;    // 台风编号
    private String TYPE;            // 排涝能力类型(24h等)
    private Double SW;              // 当前水位
    private String SW_TM;           // 当前水位时间
    private Double SW_YEST;         // 开始时间水位
    private String SW_YEST_TM;      // 开始时间
    private Double XSL;             // 当前蓄量
    private Double XSL_YEST;        // 开始时间蓄量
    private Double JXSL;            // 距警戒剩余库容
    private Double BXSL;            // 距保证剩余库容
    private Double XJJ_NYL;         // 警戒纳雨量
    private Double NYL;             // 保证纳雨量
    private Double PLNL;            // 排涝能力
    private String CREATE_TIME;     // 入库时间
}
