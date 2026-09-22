package swzzmodeserver.workserver.pojo.swzzrtsq;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;
import org.springframework.stereotype.Component;

import java.util.List;

@Data
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public class ST_PPTN_RPojo {
    /**
     * 站码
     */
    private String STCD;
    /**
     * 时间
     */
    private String TM;
    /**
     * 降雨量
     */
    private Double DRP;
    private Double INTV;
    private Double PDR;
    private Double DYP;
    private String WTH;

    private String STNM;
    /**
     * 区镇
     */
    private String ADMAUTH;
    private String ADDVNM;
    /**
     * 河流名称
     */
    private String RVNM;
    /**
     * 流域名称
     */
    private String BSNM;
    private String HNNM;
    private String STLC;
    private String MTYPE;

    private Double LGTD;
    private Double LTTD;
    private String PATHNAME;
    private Double LGTD84;
    private Double LTTD84;
    /**
     * 场次排名
     */
    private Integer RANK;
    /**
     * 最大24小时雨量
     */
    private Double DRP24;
    /** 片区最大1小时雨量站点 */
    private String H1STNM;
    /** 片区最大1小时雨量 */
    private Double H1DRP;
    /** 片区最大3小时雨量站点 */
    private String H3STNM;
    /** 片区最大3小时雨量 */
    private Double H3DRP;
    /** 片区最大6小时雨量站点 */
    private String H6STNM;
    /** 片区最大6小时雨量 */
    private Double H6DRP;
    /** 片区最大12小时雨量站点 */
    private String H12STNM;
    /** 片区最大12小时雨量 */
    private Double H12DRP;
    /** 片区最大24小时雨量站点 */
    private String H24STNM;
    /** 片区最大1小时（小时数据滑动，整点小时）雨量站点 */
    private String HOURMAX1HSTNM;
    /** 片区最大1小时（小时数据滑动，整点小时）雨量 */
    private Double HOURMAX1HDRP;
    /** 片区面平均最大60分钟雨量 */
    private Double AREAMAX60MIN;
    /** 片区面平均最大60分钟开始时间 */
    private String AREAMAX60MINSTIME;
    /** 片区面平均最大60分钟结束时间 */
    private String AREAMAX60MINETIME;
    /** 片区面平均最大1小时（小时数据滑动，整点小时）雨量 */
    private Double AREAMAX1H;
    /** 片区面平均最大1小时开始时间 */
    private String AREAMAX1HSTIME;
    /** 片区面平均最大1小时结束时间 */
    private String AREAMAX1HETIME;
    /** 片区面平均最大3小时雨量 */
    private Double AREAMAX3H;
    /** 片区面平均最大3小时开始时间 */
    private String AREAMAX3HSTIME;
    /** 片区面平均最大3小时结束时间 */
    private String AREAMAX3HETIME;
    /** 片区面平均最大6小时雨量 */
    private Double AREAMAX6H;
    /** 片区面平均最大6小时开始时间 */
    private String AREAMAX6HSTIME;
    /** 片区面平均最大6小时结束时间 */
    private String AREAMAX6HETIME;
    /** 片区面平均最大12小时雨量 */
    private Double AREAMAX12H;
    /** 片区面平均最大12小时开始时间 */
    private String AREAMAX12HSTIME;
    /** 片区面平均最大12小时结束时间 */
    private String AREAMAX12HETIME;
    /** 片区面平均最大24小时雨量 */
    private Double AREAMAX24H;
    /** 片区面平均最大24小时开始时间 */
    private String AREAMAX24HSTIME;
    /** 片区面平均最大24小时结束时间 */
    private String AREAMAX24HETIME;
    /** 片区内站点数量 */
    private Integer STATIONCOUNT;
    /** 片区内各站点明细 */
    private List<MaxRainResultPojo.StationItem> STATIONLIST;
    private Integer STORMTOTAL;// 暴雨场次
    /**
     * 数据来源
     */
    private String ATCUNIT;

    private String SLP;// 水利片

    private String DIR;
    private String MAPSIZE;
    private String ROTATE;

}
