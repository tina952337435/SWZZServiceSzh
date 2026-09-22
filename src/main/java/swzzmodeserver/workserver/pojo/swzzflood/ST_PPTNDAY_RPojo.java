package swzzmodeserver.workserver.pojo.swzzflood;

import lombok.Data;
import org.springframework.stereotype.Component;

@Component
@Data
public class ST_PPTNDAY_RPojo {
    private String STCD;  // STCD
    private String TM;  // TM
    private Double DRP;  // 水文日降雨量   8时到8时
    private String DTYPE;  // 日降雨量极值类型:1每年，2汛前，3汛期，4汛后
}
