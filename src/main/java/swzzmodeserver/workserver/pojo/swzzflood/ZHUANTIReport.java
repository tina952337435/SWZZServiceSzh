package swzzmodeserver.workserver.pojo.swzzflood;

import lombok.Data;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@Data
public class ZHUANTIReport {
    // —— ZHUANTI 基础字段 ——
    private String ID;
    private String TITLE;
    private String OWEN;
    private String STATUS;
    private String CREATE_TM;
    private String FD_TM;
    private String NOTE;
    private String TITLE2;
    private String TYPE;
    private String ADDRESS;
    private String BUMEN;
    private String SHIJIAN;
    private String STM;
    private String ETM;
    private String SHENHE;
    private String PIZHUN;
    private String ZONGSHU;
    private String STCD;
    private String GCDD;
    private String FXKHJB;
    private String NBCZDB;
    private String DHTZD;
    private String DDWJ;
    private String FAYA;
    private String MTLISTID;
    private String TQ;

    // —— 计算字段 ——
    private Double PSL;       // 潮位(TYPE=3)合计
    private Double DRP;       // 雨量(TYPE=2)最大值
    private String STNM;      // 站名
    private Double MAXZ;      // 吴淞口 1170181
    private Double MAXZG;     // 高桥 1680281
    private Double MAXZL;     // 芦潮港 1850281
    private Double MAXZM;     // 米市渡 1460281
    private Double MAXZH;     // 黄浦公园 2060881/2050181
    private Double MAXZJ;     // 金山嘴 1970281
    private List<Zhuanti_tzPojo> listTZ;
}
