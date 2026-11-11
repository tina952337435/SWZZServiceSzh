package swzzmodeserver.workserver.pojo.swzzmode;

import lombok.Data;

/**
 * es_tidalforecastgc 与 es_tidalforecast 联查请求参数
 */
@Data
public class ES_TIDALFORECAST_JOINParam {

    /**
     * 开始时间
     */
    private String stime;

    /**
     * 结束时间
     */
    private String etime;

    /**
     * 站点编码
     */
    private String stcd;

    /**
     * 过程表插值类型（es_tidalforecastgc.type）
     */
    private String type;
}
