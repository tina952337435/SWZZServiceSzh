package swzzmodeserver.workserver.pojo.swzzflood;

import lombok.Data;
import org.springframework.stereotype.Component;

@Component
@Data
public class ZHUANTIReportParam {
    private String KEY;       // 关键字（模糊查标题/综述/副标题/备注）
    private String DDWJ;      // 单位文件
    private String STIME;     // 开始年份
    private String ETIME;     // 结束年份
    private String YLSTCD;    // 雨量站过滤-站码
    private String YLFUHAO;   // 雨量站过滤-符号(>/=/<)
    private Double YLVALUE;   // 雨量站过滤-阈值
    private String CWSTCD;    // 潮位站过滤-站码
    private String CWFUHAO;   // 潮位站过滤-符号(>/=/<)
    private Double CWVALUE;   // 潮位站过滤-阈值
}
