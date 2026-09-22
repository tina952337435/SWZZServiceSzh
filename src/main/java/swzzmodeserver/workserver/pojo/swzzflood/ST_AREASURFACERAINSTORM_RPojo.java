package swzzmodeserver.workserver.pojo.swzzflood;

import lombok.Data;
import org.springframework.stereotype.Component;

@Component
@Data
public class ST_AREASURFACERAINSTORM_RPojo {
    private String STCD;  // 区域编号，此表记录全市各区面暴雨总量
    private String TM;  // BGTM
    private Double SDRP;  // 面暴雨总量
    private String TYPE;  // TYPE
}
