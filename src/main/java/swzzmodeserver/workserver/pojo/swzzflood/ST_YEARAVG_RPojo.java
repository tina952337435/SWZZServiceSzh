package swzzmodeserver.workserver.pojo.swzzflood;

import lombok.Data;
import org.springframework.stereotype.Component;

@Component
@Data
public class ST_YEARAVG_RPojo {
    private String STCD;      // 站码
    private Integer YEAR;     // 年份
    private Double AVG;       // 平均值
    private String TYPE;      // 类型：年平均流量
}
