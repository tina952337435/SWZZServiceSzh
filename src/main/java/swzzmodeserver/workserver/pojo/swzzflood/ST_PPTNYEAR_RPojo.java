package swzzmodeserver.workserver.pojo.swzzflood;

import lombok.Data;
import org.springframework.stereotype.Component;

@Component
@Data
public class ST_PPTNYEAR_RPojo {
    private String STCD;  // 站码或者区域码，此表记录年累计雨量和全市各区年累计面雨量
    private String TM;  // TM
    private Double DRP;  // DRP
    private String TYPE;  // 类型
    private String ISIN;  // 是否插补，1表示插补
    private String INSTCD;  // 插补用到的站
}
