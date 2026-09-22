package swzzmodeserver.workserver.pojo.swzzflood;

import lombok.Data;
import org.springframework.stereotype.Component;

@Component
@Data
public class ST_INTERPOLATIONSCHEME_BPojo {
    private String CID;  // 主键
    private String STCD;  // 站码
    private String STNM;  // 站名
    private String QUEDATE;  // 所缺日降水量资料年份
    private String ZHAIQUEDATE;  // 摘录表所缺年份
    private String FANGAN;  // 暴雨日降水总量和过程插补方案
    private String NOTE;  // 备注
    private Integer STARTYEAR;  // 插补开始年份
    private Integer ENDYEAR;  // 插补结束年份
    private String CSTCD;  // 才有站点数据：插补数据
    private String ISDAITI;  // 是代替还是插补 1 插补，2代替
    private String SPECIALYEAR;  // 特殊年份，比如泖甸1986年用的其他站点
}
