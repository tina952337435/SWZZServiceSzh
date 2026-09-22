package swzzmodeserver.workserver.pojo.swzzflood;

import lombok.Data;
import org.springframework.stereotype.Component;

@Component
@Data
public class ST_RAINSTORMFREQUENCY_RDBZSWZFPojo {
    private String BYSTCD;  // 暴雨发生站点跟区域
    private String BGTM;  // 暴雨开始时间
    private String ENDTM;  // 暴雨结束时间
    private String STCD;  // 水位站站码
    private Double BGUPZ;  // 期初水位
    private Double ENDUPZ;  // 期末水位
    private Double MAXUPZ;  // 最高水位
    private String MAXUPZTM;  // 最高水位发生时间
    private Double UPZZF;  // 水位涨幅：最高水位跟初期水位差
    private Double UPZAVG;  // 平均水位
}
