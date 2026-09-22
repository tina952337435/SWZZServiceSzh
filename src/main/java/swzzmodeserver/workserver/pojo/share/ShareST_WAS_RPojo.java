package swzzmodeserver.workserver.pojo.share;

import lombok.Data;

/**
 * SWZZ_MODE_SHARE.ST_WAS_R 堰闸水情表（共享库源表）
 */
@Data
public class ShareST_WAS_RPojo {
    /** 站点编码（对应 V_ST_STBPRP_BTZ.admauth 设备码） */
    private String stcd;
    /** 时间 */
    private String tm;
    /** 上游水位（对应旧接口 OUTWATER） */
    private String upz;
    /** 下游水位（对应旧接口 INWATER） */
    private String dwz;
    /** 流量 */
    private String tgtq;
}
