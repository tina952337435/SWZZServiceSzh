package swzzmodeserver.workserver.pojo.swzzflood;

import lombok.Data;
import org.springframework.stereotype.Component;

@Component
@Data
public class MY_FLOODPojo {
    private String ID; // 主键
    private String STM; // 开始时间
    private String ETM; // 结束时间
    private String NOTE; // 备注
    private String TYPEID; // 类型编号
    private String YEAR; // 年份

    /**
     * 数值，比如TYPEID=MY就是梅雨量
     */
    private Double DRP;
}
