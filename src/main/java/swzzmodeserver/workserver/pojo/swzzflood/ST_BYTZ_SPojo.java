package swzzmodeserver.workserver.pojo.swzzflood;

import lombok.Data;
import org.springframework.stereotype.Component;

@Component
@Data
public class ST_BYTZ_SPojo {
    private String BYID;  // 主键，表中如果使用联合主键太多列了
    private String STCD;  // 测站编码
    private Double MNTH;  // 年份
    private Double DRP;  // 降雨量
    private Double MYDAVW;  // 历时时长
    private String BGYR;  // 开始时间
    private Double TYPE;  // 统计类型
    private Double STYPE;  // 统计时段
    private String BYZX;  // 暴雨中心
    private String RTYPE;  // 暴雨类型
    private Double RLEVEL;  // 暴雨级别
    private String COMMENTS;  // 备注
    private String MODITIME;  // 时间戳
}
