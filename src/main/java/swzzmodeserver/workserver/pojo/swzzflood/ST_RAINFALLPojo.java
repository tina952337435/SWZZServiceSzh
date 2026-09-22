package swzzmodeserver.workserver.pojo.swzzflood;

import lombok.Data;
import org.springframework.stereotype.Component;

@Component
@Data
public class ST_RAINFALLPojo {
    private String ID;  // ID
    private Double HOUR;  // HOUR
    private String TYPE;  // TYPE
    private Double DRP;  // DRP
    private String TM;  // TM
    private String ZHANID;  // ZHANID
}
