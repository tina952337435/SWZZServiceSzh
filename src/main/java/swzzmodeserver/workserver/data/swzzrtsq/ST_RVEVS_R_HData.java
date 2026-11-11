package swzzmodeserver.workserver.data.swzzrtsq;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_RVEVS_RPojo;

import java.util.List;

/**
 * 水情极值小时统计表 (ST_RVEVS_R_H) 数据访问层
 */
@Mapper
public interface ST_RVEVS_R_HData {

    /**
     * 批量 MERGE（原子 upsert）：存在则覆盖、不存在则插入，基于联合主键 (STCD, IDTM)
     * @param quPojo 极值小时数据列表
     * @return 受影响行数
     */
    Integer upsertAll(@Param(value = "quPojo") List<ST_RVEVS_RPojo> quPojo);
}
