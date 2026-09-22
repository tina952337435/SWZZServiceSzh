package swzzmodeserver.workserver.pojo.swzzflood;

import lombok.Data;
import org.springframework.stereotype.Component;

@Component
@Data
public class ST_RAINYDAY_RPojo {
    private String STCD;  // 站码
    private String TM;  // 时间
    private Integer DAYS;  // 雨日数量
    private Double DRP;  // 月累计雨量
    private Integer YEAR;  // 年份
    private Integer MONTH;  // 月份
}
