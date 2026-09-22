package swzzmodeserver.workserver.pojo.swzzrtsq;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;
import org.springframework.stereotype.Component;

@Component
@Data
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public class WaterFeaturePojo {
    private String STCD;   // 站码
    private String BSNM;   // 地理区位
    private String STNM;   // 站名
    private String RVNM;   // 所在河道
    private String STTP;   // 测站性质
    private String FRGRD;  // 级别
    private String ESSTYM; // 建站时间
    private Double WRZ;    // 警戒水位
    private Double GRZ;    // 保证水位
    private Double IVHZ;   // 历史最高水位
    private String IVHZTM; // 历史最高水位发生日期
}
