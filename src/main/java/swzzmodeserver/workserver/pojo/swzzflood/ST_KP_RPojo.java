package swzzmodeserver.workserver.pojo.swzzflood;

import lombok.Data;
import org.springframework.stereotype.Component;

@Component
@Data
public class ST_KP_RPojo {
    private String KPID;  // KPID
    private String P;  // 频率
    private Double CV;  // CV值
    private Double KP;  // Kp值
    private Double CS;  // CS值
}
