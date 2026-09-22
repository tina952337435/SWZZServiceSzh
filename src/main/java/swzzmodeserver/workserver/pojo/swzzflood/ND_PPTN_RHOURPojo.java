package swzzmodeserver.workserver.pojo.swzzflood;

import lombok.Data;
import org.springframework.stereotype.Component;

@Component
@Data
public class ND_PPTN_RHOURPojo {
    private String STCD;  // STCD
    private String TM;  // TM
    private Double DRP;  // DRP
    private Double INTV;  // 1代表有日雨量，用最近的同比例缩放，2表示无合并，用距离算法
    private Double PDR;  // INTV等于1时，代表的是合并降雨量，INTV等于2时，两个站的比例雨量
    private Double DYP;  // INTV等于1时，代表的是同比例站的累计雨量，INTV等于2时，两个站的距离比例和
    private String WTH;  // 天气现象
    private String ISIN;  // 是否插补，1表示插补
    private String INSTCD;  // 插补用到的站码
}
