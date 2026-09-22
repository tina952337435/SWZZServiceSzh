package swzzmodeserver.workserver.pojo.swzzflood;

import lombok.Data;
import org.springframework.stereotype.Component;

@Component
@Data
public class ST_RAINTOP100_RPojo {
    private String STCD;  // 站码
    private Integer ORDERNO;  // 排名，排位，排序号
    private Double DRP;  // 雨量
    private String TM;  // 时间
    private String TYPE;  // 类型:1小时雨量,2日累计雨量
}
