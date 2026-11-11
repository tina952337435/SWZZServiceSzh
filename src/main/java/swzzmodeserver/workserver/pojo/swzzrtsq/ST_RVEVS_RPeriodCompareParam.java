package swzzmodeserver.workserver.pojo.swzzrtsq;

import lombok.Data;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 多年历史时段对比 查询参数
 * 数据源：ST_RVEVS_R（河道水情极值表，STTDRCD='1' 日极值）取最高/最低水位及出现时间
 *        ST_RVAV_R（河道水情多日均值表，STTDRCD='1' 日平均）取平均水位
 */
@Component
@Data
public class ST_RVEVS_RPeriodCompareParam {
    /**
     * 站点编码，逗号分隔多个
     */
    private String stcd;
    /**
     * 逐年时段集合：一条记录 = 一段取数区间。
     * 同一年可以传多段（非汛期 = 1.1-5.31 + 10.1-12.31 两段，不含汛期 6-9 月），
     * 服务端按年归组后合并为一行输出。
     * 梅雨的入梅/出梅逐年不同，必须按年传入；汛期/非汛期为固定月日。
     * 取数边界按自然日 00:00:00 ~ 23:59:59
     */
    private List<YearRange> ranges;

    /**
     * 单年时段
     */
    @Data
    public static class YearRange {
        /**
         * 年份（同一年多段时合并为一行）
         */
        private String year;
        /**
         * 取数开始时间 yyyy-MM-dd 00:00:00
         */
        private String stime;
        /**
         * 取数结束时间 yyyy-MM-dd 23:59:59
         */
        private String etime;
    }
}
