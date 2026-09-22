package swzzmodeserver.workserver.pojo.swzzflood;

import lombok.Data;
import org.springframework.stereotype.Component;

@Component
@Data
public class DataRainPatternParam {
    private String YEARS;   // 年份，逗号分隔
    private String STCD;    // 站码
    private Integer SMONTH; // 开始月份
    private Integer EMONTH; // 结束月份
    private String GRADE;   // 暴雨级别，逗号分隔（暴雨/大暴雨/特大暴雨）
}
