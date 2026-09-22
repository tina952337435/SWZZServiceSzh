package swzzmodeserver.workserver.pojo.swzzflood;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import org.springframework.stereotype.Component;

@Component
@Data
public class MultiplicationBYZSParam {
    @JsonProperty("XSTR")
    private double[] XSTR;       // 已知点 x 坐标集合
    @JsonProperty("YSTR")
    private double[] YSTR;       // 已知点 y 坐标集合
    @JsonProperty("DATALENGTH")
    private Integer DATALENGTH;  // 已知点个数
    @JsonProperty("DIMENSION")
    private Integer DIMENSION;   // 方程最高次数
}
