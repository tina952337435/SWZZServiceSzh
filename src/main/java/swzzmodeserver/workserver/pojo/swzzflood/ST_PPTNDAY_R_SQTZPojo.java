package swzzmodeserver.workserver.pojo.swzzflood;

import lombok.Data;
import org.springframework.stereotype.Component;

@Component
@Data
public class ST_PPTNDAY_R_SQTZPojo {
    private String STCD;  // STCD
    private String TM;  // TM
    private Double DRP;  // DRP
    private Double INTV;  // INTV
    private Double PDR;  // PDR
    private Double DYP;  // DYP
    private String WTH;  // WTH
}
