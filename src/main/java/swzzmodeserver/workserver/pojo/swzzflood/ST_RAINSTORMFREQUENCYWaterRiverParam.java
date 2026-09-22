package swzzmodeserver.workserver.pojo.swzzflood;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import org.springframework.stereotype.Component;

@Component
@Data
public class ST_RAINSTORMFREQUENCYWaterRiverParam {
    @JsonProperty("STCD")
    private String STCD;    // 站码/区域码
    @JsonProperty("STIME")
    private String STIME;   // 开始时间
    @JsonProperty("ETIME")
    private String ETIME;   // 结束时间
    @JsonProperty("AID")
    private String AID;     // 区域ID（null=单站暴雨）
}
