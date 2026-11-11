package swzzmodeserver.workserver.pojo.swzzmode;

import lombok.Data;
import org.springframework.stereotype.Component;

/**
 * es_tidalforecastgc 与 es_tidalforecast 联查结果
 * 关联字段 stcd，时间字段以 es_tidalforecastgc 的 tm 为准
 */
@Component
@Data
public class ES_TIDALFORECAST_JOINPojo {

    /**
     * 过程曲线潮位（es_tidalforecastgc.tdz）
     */
    private Double gcz;

    /**
     * 站点编码
     */
    private String stcd;

    /**
     * 时间（es_tidalforecastgc.tm）
     */
    private String tm;

    /**
     * 高低潮潮位（es_tidalforecast.tdz）
     */
    private Double tdz;

    /**
     * 站名
     */
    private String stnm;
}
