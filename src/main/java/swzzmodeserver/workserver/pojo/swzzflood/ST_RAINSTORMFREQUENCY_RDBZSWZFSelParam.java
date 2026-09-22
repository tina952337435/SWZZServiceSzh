package swzzmodeserver.workserver.pojo.swzzflood;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import org.springframework.stereotype.Component;

@Component
@Data
public class ST_RAINSTORMFREQUENCY_RDBZSWZFSelParam {
    @JsonProperty("KEY")
    private String KEY;        // 关键字（模糊查 STCD）
    @JsonProperty("BYSTCD")
    private String BYSTCD;     // 暴雨发生站点
    @JsonProperty("BGTM")
    private String BGTM;       // 暴雨开始时间
    @JsonProperty("ENDTM")
    private String ENDTM;      // 暴雨结束时间
    @JsonProperty("STIME")
    private String STIME;      // 开始时间（BGTM >= STIME）
    @JsonProperty("ETIME")
    private String ETIME;      // 结束时间（BGTM <= ETIME）
    @JsonProperty("STCD")
    private String STCD;       // 水位站站码
    @JsonProperty("BGUPZ")
    private Double BGUPZ;      // 期初水位
    @JsonProperty("ENDUPZ")
    private Double ENDUPZ;     // 期末水位
    @JsonProperty("MAXUPZ")
    private Double MAXUPZ;     // 最高水位
    @JsonProperty("MAXUPZTM")
    private String MAXUPZTM;   // 最高水位发生时间
    @JsonProperty("UPZZF")
    private Double UPZZF;      // 水位涨幅
    @JsonProperty("UPZAVG")
    private Double UPZAVG;     // 平均水位
    @JsonProperty("PageIndex")
    private Integer PageIndex; // 页码
    @JsonProperty("PageSize")
    private Integer PageSize;  // 每页条数
}
