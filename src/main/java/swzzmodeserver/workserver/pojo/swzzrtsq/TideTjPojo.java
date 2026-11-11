package swzzmodeserver.workserver.pojo.swzzrtsq;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;
import org.springframework.stereotype.Component;

/**
 * 潮位统计结果对象
 */
@Component
@Data
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public class TideTjPojo {
    private String STCD;      // 站码
    private String STNM;      // 站名
    private String BSNM;      // 流域名称
    private Double MINZ;      // 最低潮水位
    private String MINZTM;    // 最低潮水位出现时间
    private Double MAXZ;      // 最高潮水位
    private String MAXZTM;    // 最高潮水位出现时间
    private Double AVGHZ;     // 平均高潮位
    private Double AVGZ;      // 平均水位
    private Double WRZ;       // 警戒水位
    private Double GRZ;       // 保证水位
    private Double WRZFD;     // 超警戒水位幅度
    private Double GRZFD;     // 超保证水位幅度
    private Double OBHTZ;     // 历史最高水位（ST_RVFCCH_B.OBHTZ，刷新前的历史极值）
    private String OBHTZTM;   // 历史最高水位发生时间
    private Double IVHZ;      // 历史最高水位（ST_RVFCCH_B.IVHZ，含本年刷新后的极值）
    private String IVHZTM;    // 历史最高水位发生时间（IVHZ 对应）
    private Double ZF;        // 水位涨幅
    private Integer WRZCS;    // 超警戒次数
    private Integer WRZTS;    // 潮警天数
    private Double WRZSC;     // 超警时长(小时)
}
