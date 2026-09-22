package swzzmodeserver.workserver.pojo.swzzflood;

import lombok.Data;
import org.springframework.stereotype.Component;

@Component
@Data
public class ZHUANTI_TYPEPojo {
    private String FZID;  // 分组编号
    private String FZNAME;  // 分组名称
    private String FLAG;  // 标志
    private String NOTE;  // 备注
    private String IDENT;  // 标识
}
