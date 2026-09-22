package swzzmodeserver.workserver.pojo.swzzrtsq;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.List;

/**
 * 多站同期流量对比 结果对象（单站一条）
 */
@Data
public class ST_RVAV_RCompareMultiPojo {

    @JsonProperty("paraCname") private String paraCname;
    @JsonProperty("dw") private String dw;
    @JsonProperty("warnvalue") private Double warnvalue;
    @JsonProperty("lowvalue") private Double lowvalue;
    @JsonProperty("amplitude") private String amplitude;
    @JsonProperty("warnday") private Integer warnday;
    @JsonProperty("warnsumtime") private Double warnsumtime;
    @JsonProperty("warncount") private Integer warncount;
    @JsonProperty("warn") private String warn;
    @JsonProperty("cz") private Double cz;
    @JsonProperty("para") private String para;
    @JsonProperty("src") private String src;
    @JsonProperty("max") private Double max;
    @JsonProperty("maxTime") private String maxTime;
    @JsonProperty("min") private Double min;
    @JsonProperty("minTime") private String minTime;
    @JsonProperty("avg") private Double avg;
    @JsonProperty("avgSameTime") private Double avgSameTime;
    @JsonProperty("avgHigh") private Double avgHigh;
    @JsonProperty("now") private Double now;
    @JsonProperty("nowyear") private String nowyear;
    @JsonProperty("bgTime") private String bgTime;
    @JsonProperty("endTime") private String endTime;
    @JsonProperty("nowMonth") private String nowMonth;
    @JsonProperty("sameTimeCount") private Integer sameTimeCount;
    @JsonProperty("stcd") private String stcd;
    @JsonProperty("stnm") private String stnm;
    @JsonProperty("lon") private Double lon;
    @JsonProperty("lat") private Double lat;
    @JsonProperty("sum") private Double sum;
    @JsonProperty("dataList") private List<String> dataList;
    @JsonProperty("sumdataList") private List<String> sumdataList;
    @JsonProperty("timeList") private List<String> timeList;
    @JsonProperty("tide") private String tide;
    @JsonProperty("pasttime") private Integer pasttime;
    @JsonProperty("year") private String year;
    @JsonProperty("timemode") private String timemode;
}
