package swzzmodeserver.workserver.pojo.swzzflood;

import lombok.Data;
import org.springframework.stereotype.Component;

@Component
@Data
public class ST_RAINORIGINAL_RPojo {
    private String STCD;  // 站码
    private String BGTM;  // 开始时间
    private String ENDTM;  // 结束时间
    private Double DRP;  // 时间降雨量mm
    private String DATATYPE;  // 数据类型
}
