package swzzmodeserver.workserver.pojo.swzzflood;

import lombok.Data;
import org.springframework.stereotype.Component;

@Component
@Data
public class ST_RAINFALLPATTERN_BPojo {
    private String TYPE;  // 模式编号
    private String TYPENAME;  // 模式名称
    private Integer VALUEONE;  // 值1
    private Integer VALUETWO;  // VALUETWO
    private Integer VALUETHREE;  // VALUETHREE
    private Integer VALUEFOUR;  // VALUEFOUR
    private Integer VALUEFIVE;  // VALUEFIVE
    private Integer VALUESIX;  // VALUESIX
    private Integer TOTALVALUE;  // TOTALVALUE
}
