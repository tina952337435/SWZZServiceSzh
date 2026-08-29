package swzzmodeserver.workserver.pojo.swzzrtsq;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;
import org.springframework.stereotype.Component;

/**
 * 旬月降水量均值表 (ST_PDMMYAV_S)
 * 存储各测站多年平均旬月降水量
 */
@Component
@Data
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public class ST_PDMMYAV_SPojo {
    /**
     * 测站编码
     */
    private String STCD;
    /**
     * 月份 (1-12)
     */
    private Integer MNTH;
    /**
     * 旬月标示: 1=上旬, 2=中旬, 3=下旬, 4=全月
     */
    private Integer PRDTP;
    /**
     * 多年平均旬月降水量 (mm)
     */
    private Double MYMAVP;
    /**
     * 开始年份
     */
    private Integer BGYR;
    /**
     * 结束年份
     */
    private Integer EDYR;
    /**
     * 统计年数
     */
    private Integer STTYRNUM;
    /**
     * 备注
     */
    private String COMMENTS;
    /**
     * 时间戳
     */
    private String MODITIME;
}
