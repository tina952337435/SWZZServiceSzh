package swzzmodeserver.workserver.data.swzzrtsq;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_RVAV_RPojo;

import java.util.List;

/**
 * 水情均值小时统计表 (ST_RVAV_R_H) 数据访问层
 */
@Mapper
public interface ST_RVAV_R_HData {

    /**
     * 批量 MERGE（原子 upsert）：存在则覆盖、不存在则插入，基于联合主键 (STCD, IDTM)
     * @param quPojo 均值小时数据列表
     * @return 受影响行数
     */
    Integer upsertAll(@Param(value = "quPojo") List<ST_RVAV_RPojo> quPojo);
}
