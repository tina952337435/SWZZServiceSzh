package swzzmodeserver.workserver.pojo.wds;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;
import org.springframework.stereotype.Component;

/**
 * wds 库日/月/年统计表通用 Pojo
 * 对应 wds.daydb / wds.monthdb / wds.yeardb（三表结构一致，仅精度及 EDITT 字段差异）
 */
@Component
@Data
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public class WdsStatPojo {
    /**
     * 遥测设备码（关联本地 ST_STBPRP_B_STCD.ZSTCD）
     */
    private String senid;
    /**
     * 标志时间（统计截止时间）
     */
    private String time;
    /**
     * 累计值（雨量=累计降雨量 mm）
     */
    private Double v;
    /**
     * 平均值（潮位=平均潮位 m）
     */
    private Double avgv;
    /**
     * 最大值（潮位=最高潮位 m）
     */
    private Double maxv;
    /**
     * 最大值出现时间
     */
    private String maxt;
    /**
     * 最小值（潮位=最低潮位 m）
     */
    private Double minv;
    /**
     * 最小值出现时间
     */
    private String mint;
    /**
     * 状态标志
     */
    private Integer s;
    /**
     * 平均状态标志
     */
    private Integer avgs;
    /**
     * 最大状态标志
     */
    private Integer maxs;
    /**
     * 最小状态标志
     */
    private Integer mins;
    /**
     * 修改时间（仅 daydb 有）
     */
    private String editt;
}
