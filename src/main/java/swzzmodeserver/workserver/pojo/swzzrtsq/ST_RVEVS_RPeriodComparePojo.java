package swzzmodeserver.workserver.pojo.swzzrtsq;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.List;

/**
 * 多年历史时段对比 结果对象（单站单年一条）
 * 水位极值取时段内各日极值的最大/最小者，平均水位取时段内各日平均值的算术平均
 */
@Data
public class ST_RVEVS_RPeriodComparePojo {

    /** 站码 */
    @JsonProperty("stcd")
    private String stcd;

    /** 站名 */
    @JsonProperty("stnm")
    private String stnm;

    /** 年份 */
    @JsonProperty("year")
    private String year;

    /** 时段开始时间（该行所有取数段的首边界，yyyy-MM-dd 00:00:00） */
    @JsonProperty("bgTime")
    private String bgTime;

    /** 时段结束时间（该行所有取数段的末边界，yyyy-MM-dd 23:59:59） */
    @JsonProperty("endTime")
    private String endTime;

    /** 最高水位（m） */
    @JsonProperty("htz")
    private Double htz;

    /** 最高水位出现时间 */
    @JsonProperty("htztm")
    private String htztm;

    /** 最低水位（m） */
    @JsonProperty("ltz")
    private Double ltz;

    /** 最低水位出现时间 */
    @JsonProperty("ltztm")
    private String ltztm;

    /** 平均水位（m） */
    @JsonProperty("avz")
    private Double avz;

    /** 时段内参与统计的日平均水位序列（m），用于核对 */
    @JsonProperty("avzList")
    private List<String> avzList;
}
