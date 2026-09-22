package swzzmodeserver.workserver.pojo.swzzflood;

import lombok.Data;
import org.springframework.stereotype.Component;

@Component
@Data
public class ST_RAINFREQUENCY_RPojo {
    private String STCD;  // 站码
    private String STNM;  // 站名
    private String TYPE;  // 类型，时段 
    private Double EX;  // 均值
    private Double CV;  // 雨量均值
    private Double CVCS;  // Cs/Cv 比值
}
