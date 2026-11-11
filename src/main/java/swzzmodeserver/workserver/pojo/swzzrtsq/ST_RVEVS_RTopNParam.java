package swzzmodeserver.workserver.pojo.swzzrtsq;

import lombok.Data;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 站点水位前N统计 查询参数
 * 数据源：ST_RVEVS_R（河道水情极值表）中 STTDRCD='1' 的日极值
 */
@Component
@Data
public class ST_RVEVS_RTopNParam {
    /**
     * 站点编码，逗号分隔多个
     */
    private String stcd;
    /**
     * 每站取前 N 条（按日最高水位降序），为空取 10
     */
    private Integer topN;
    /**
     * 时间区间集合：汛期/非汛期/梅雨按年份展开后的若干段
     * 非汛期一年有两段，故用集合传多段，为空表示不限制时间
     */
    private List<TimeRange> ranges;

    /**
     * 单个时间区间
     */
    @Data
    public static class TimeRange {
        /**
         * 开始时间 yyyy-MM-dd HH:mm:ss
         */
        private String stime;
        /**
         * 结束时间 yyyy-MM-dd HH:mm:ss
         */
        private String etime;
    }
}
