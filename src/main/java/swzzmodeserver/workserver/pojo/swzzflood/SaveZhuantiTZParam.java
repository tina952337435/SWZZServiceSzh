package swzzmodeserver.workserver.pojo.swzzflood;

import lombok.Data;
import org.springframework.stereotype.Component;

@Component
@Data
public class SaveZhuantiTZParam {
    private String ZT_ID;    // 专题ID，逗号分隔
    private String STCD;     // 站码
    private String TFBH;     // 台风编号
    private String SYEAR;    // 开始年
    private String EYEAR;    // 结束年
    private String DDWJ;     // 单位文件
    private String STIME;    // 开始时间
    private String ETIME;    // 结束时间
}
