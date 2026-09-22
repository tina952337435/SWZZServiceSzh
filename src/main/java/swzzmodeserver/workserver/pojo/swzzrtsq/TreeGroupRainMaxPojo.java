package swzzmodeserver.workserver.pojo.swzzrtsq;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

import java.util.List;

/**
 * 树形分组多时段最大滑动雨量统计结果（5分钟精度）
 * 每个片区一条记录，包含片区汇总 + 片区内各站点明细
 */
@Data
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public class TreeGroupRainMaxPojo {

    /** 片区名称 */
    private String addvnm;

    /** 累计雨量最大站名 */
    private String maxStnm;
    /** 累计雨量最大值 */
    private Double maxDrp;
    /** 面平均雨量 */
    private Double avgDrp;

    /** 片区最大1小时雨量站点 */
    private String max1hStnm;
    /** 片区最大1小时雨量 */
    private Double max1hDrp;
    /** 片区最大3小时雨量站点 */
    private String max3hStnm;
    /** 片区最大3小时雨量 */
    private Double max3hDrp;
    /** 片区最大6小时雨量站点 */
    private String max6hStnm;
    /** 片区最大6小时雨量 */
    private Double max6hDrp;
    /** 片区最大12小时雨量站点 */
    private String max12hStnm;
    /** 片区最大12小时雨量 */
    private Double max12hDrp;
    /** 片区最大24小时雨量站点 */
    private String max24hStnm;
    /** 片区最大24小时雨量 */
    private Double max24hDrp;
    /** 片区最大1小时（小时数据滑动，整点小时）雨量站点 */
    private String hourMax1hStnm;
    /** 片区最大1小时（小时数据滑动，整点小时）雨量 */
    private Double hourMax1hDrp;

    /** 片区面平均最大60分钟雨量 */
    private Double areaMax60min;
    /** 片区面平均最大60分钟开始时间 */
    private String areaMax60minStime;
    /** 片区面平均最大60分钟结束时间 */
    private String areaMax60minEtime;
    /** 片区面平均最大1小时（小时数据滑动，整点小时）雨量 */
    private Double areaMax1h;
    /** 片区面平均最大1小时开始时间 */
    private String areaMax1hStime;
    /** 片区面平均最大1小时结束时间 */
    private String areaMax1hEtime;
    /** 片区面平均最大3小时雨量 */
    private Double areaMax3h;
    /** 片区面平均最大3小时开始时间 */
    private String areaMax3hStime;
    /** 片区面平均最大3小时结束时间 */
    private String areaMax3hEtime;
    /** 片区面平均最大6小时雨量 */
    private Double areaMax6h;
    /** 片区面平均最大6小时开始时间 */
    private String areaMax6hStime;
    /** 片区面平均最大6小时结束时间 */
    private String areaMax6hEtime;
    /** 片区面平均最大12小时雨量 */
    private Double areaMax12h;
    /** 片区面平均最大12小时开始时间 */
    private String areaMax12hStime;
    /** 片区面平均最大12小时结束时间 */
    private String areaMax12hEtime;
    /** 片区面平均最大24小时雨量 */
    private Double areaMax24h;
    /** 片区面平均最大24小时开始时间 */
    private String areaMax24hStime;
    /** 片区面平均最大24小时结束时间 */
    private String areaMax24hEtime;

    /** 片区内站点数量 */
    private Integer stationCount;

    /** 片区内各站点明细（各时段最大雨量 + 累计雨量） */
    private List<MaxRainResultPojo.StationItem> stations;
}
