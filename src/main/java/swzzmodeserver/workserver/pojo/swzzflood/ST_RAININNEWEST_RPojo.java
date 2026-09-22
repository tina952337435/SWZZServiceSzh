package swzzmodeserver.workserver.pojo.swzzflood;

import lombok.Data;
import org.springframework.stereotype.Component;

@Component
@Data
public class ST_RAININNEWEST_RPojo {
    private String ID;  // ID
    private String TM;  // 最新插补时间，每次都从这个时间往后进行降雨量插补
    private String TYPE;  // 插补类型：场次雨量插补(HOUR)、逐时雨量插补(NUMBER)
}
