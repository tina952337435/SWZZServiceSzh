package swzzmodeserver.workserver.pojo.swzzflood;

import lombok.Data;
import org.springframework.stereotype.Component;

@Component
@Data
public class UpdateZhuantiTZParam {
    private String STIME;   // 开始时间
    private String ETIME;   // 结束时间
    private String TFBH;    // 台风编号
}
