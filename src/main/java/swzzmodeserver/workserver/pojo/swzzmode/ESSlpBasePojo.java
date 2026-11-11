package swzzmodeserver.workserver.pojo.swzzmode;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;
import org.springframework.stereotype.Component;

/**
 * 水利片基础资料
 */
@Component
@Data
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public class ESSlpBasePojo {
    private String ID;          // 主键
    private Integer XH;         // 序号
    private String SLP_NAME;    // 水利片名
    private Double AREA;        // 面积(km2)
    private Double HH_AREA;     // 河湖面积(km2)
    private String STCD_LIST;   // 站点站码列表(逗号分隔,多站取平均)
    private String STNM_LIST;   // 站点名列表(逗号分隔,展示用)
    private Double YJ_SW;       // 预降水位(输入水位)
    private Double C_SW;        // 常水位
    private Double XJJ_SW;      // 新警戒水位
    private Double XJJ_SW2;     // 新警戒水位2(计算警戒水位对应槽蓄量用)
    private Double BZ_SW;       // 保证水位
    private Double BZ_SW2;      // 保证水位2(计算保证水位对应槽蓄量用)
    private Double FORMULA_A;   // 库容公式系数a (y=ax²+bx+c)
    private Double FORMULA_B;   // 系数b
    private Double FORMULA_C;   // 系数c
    private Double XJJ_KR;      // 警戒水位对应库容
    private Double BZ_KR;       // 保证水位对应库容
    private String REMARK;      // 备注
    private String MODITIME;    // 修改时间
    private Double PLNL;        // 排涝能力
    private String MXSW_ID;     // 与模型关联的水位id
    private String MXKR_ID;     // 与模型关联的库容id
    private Double JLXS1;       // 径流系数1
    private Double JLXS2;       // 径流系数2
    private String BYZD1;       // 备用字段1
    private String BYZD2;       // 备用字段2
    private Double LGTD;        // 经度
    private Double LTTD;        // 纬度
    private Double D_SWKR;      // 低水位库容
}
