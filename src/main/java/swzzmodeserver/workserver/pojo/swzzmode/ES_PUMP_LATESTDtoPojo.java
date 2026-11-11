package swzzmodeserver.workserver.pojo.swzzmode;

import lombok.Data;
import org.springframework.stereotype.Component;

/**
 * ES_PUMP_R 最新起报预报时序 DTO（含实测对比）
 */
@Component
@Data
public class ES_PUMP_LATESTDtoPojo {

    /**
     * 预报时间
     */
    private String TM;

    /**
     * 预报流量
     */
    private Double PMPQ;

    /**
     * 开机台数
     */
    private Integer OMCN;

    /**
     * 模型预报时间（起报时间）
     */
    private String RLSTM;

    /**
     * 实测流量（来自 ST_GATE_R）
     */
    private Double GTQ;

    /**
     * 实测流量对应的时间（实际匹配到的实测数据时间）
     */
    private String GTQTM;

    /**
     * 站名
     */
    private String STNM;
}
