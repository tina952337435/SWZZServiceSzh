package swzzmodeserver.workserver.pojo.swzzrtsq;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.List;

/**
 * 单站多年流量对比 结果对象（单站单年一条）
 */
@Data
public class ST_RVAV_RComparePojo {

    /** 站码 */
    @JsonProperty("stcd")
    private String stcd;

    /** 站名 */
    @JsonProperty("stnm")
    private String stnm;

    /** 经度 */
    @JsonProperty("lon")
    private Double lon;

    /** 纬度 */
    @JsonProperty("lat")
    private Double lat;

    /** 年份 */
    @JsonProperty("year")
    private String year;

    /** 开始时间（水文日 8 时） */
    @JsonProperty("bgTime")
    private String bgTime;

    /** 结束时间（水文日 8 时） */
    @JsonProperty("endTime")
    private String endTime;

    /** 时间序列（yyyy-MM-dd） */
    @JsonProperty("timeList")
    private List<String> timeList;

    /** 日平均流量序列（m³/s） */
    @JsonProperty("dataList")
    private List<String> dataList;

    /** 最大值 */
    @JsonProperty("max")
    private Double max;

    /** 最小值 */
    @JsonProperty("min")
    private Double min;

    /** 最大值出现时间 */
    @JsonProperty("maxTime")
    private String maxTime;

    /** 最小值出现时间 */
    @JsonProperty("minTime")
    private String minTime;

    /** 平均值 */
    @JsonProperty("avg")
    private Double avg;

    /** 极差（max - min） */
    @JsonProperty("cz")
    private Double cz;

    /** 日水量序列（m³，= 日均流量 × 86400） */
    @JsonProperty("sumdataList")
    private List<String> sumdataList;

    /** 累计水量（m³，= Σ日水量） */
    @JsonProperty("sum")
    private Double sum;
}
