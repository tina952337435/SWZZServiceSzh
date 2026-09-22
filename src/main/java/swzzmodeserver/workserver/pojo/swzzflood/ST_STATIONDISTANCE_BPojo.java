package swzzmodeserver.workserver.pojo.swzzflood;

import lombok.Data;
import org.springframework.stereotype.Component;

@Component
@Data
public class ST_STATIONDISTANCE_BPojo {
    private String GID;  // 主键
    private String STCD;  // 站码
    private String GSTCD;  // 关联站站码
    private Double DISTANCE;  // 关联站与站点距离，单位km
    private Integer SORTNUM;  // 按距离排序
}
