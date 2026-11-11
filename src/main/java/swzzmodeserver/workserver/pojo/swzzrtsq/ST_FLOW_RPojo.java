package swzzmodeserver.workserver.pojo.swzzrtsq;

import lombok.Data;
import org.springframework.stereotype.Component;

@Component
@Data
public class ST_FLOW_RPojo {
    private String STCD;
    private String TM;
    private Double Z;
    private Double Q;
    private String MSQMT;
    private String STNM;
    private Double V;
    /** 参与日均计算的样本数（仅 selectDayAvgSane 返回，用于剔除采样过稀的日） */
    private Integer CNT;
}
