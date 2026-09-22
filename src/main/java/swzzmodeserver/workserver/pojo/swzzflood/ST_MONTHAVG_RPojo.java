package swzzmodeserver.workserver.pojo.swzzflood;

import lombok.Data;
import org.springframework.stereotype.Component;

@Component
@Data
public class ST_MONTHAVG_RPojo {
    private String STCD;      // 站码
    private Integer MONTH;    // 月份
    private Double AVGZ;      // 平均潮位
    private String TYPE;      // 类型：多年月平均高潮位，多年平均月最高潮位
}
