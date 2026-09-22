package swzzmodeserver.workserver.pojo.swzzflood;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import org.springframework.stereotype.Component;

@Component
@Data
public class ST_RAINSTORMFREQUENCYWaterParam {
    @JsonProperty("STCD")
    private String STCD;      // 站码
    @JsonProperty("TM")
    private String TM;        // 时间
    @JsonProperty("UPZ")
    private Double UPZ;       // 水位
    @JsonProperty("UPZCHA")
    private Double UPZCHA;    // 水位涨幅（下一时刻-当前时刻）
    @JsonProperty("DRP")
    private Double DRP;       // 雨量（单站雨量 或 分区平均雨量）
    @JsonProperty("KONGSHU")
    private Integer KONGSHU;  // 闸门/泵站开启数量
}
