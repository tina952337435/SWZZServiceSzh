package swzzmodeserver.workserver.pojo.swzzflood;

import lombok.Data;
import org.springframework.stereotype.Component;

@Component
@Data
public class SN_TARGETDATASUBPojo {
    private String SNID;  // 数据编号
    private String STCD;  // 站码
    private String SID;  // 主记录编号
    private String TCD;  // 指标配置编号
    private String TNAME;  // 指标配置名称
    private Double SCORE;  // 分值
    private String TM;  // 时间
}
