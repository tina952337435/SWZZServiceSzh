package swzzmodeserver.workserver.data.swzzrtsq;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_PSTAT_RPojo;

import java.util.List;

/**
 * 雨量小时统计表 (ST_PSTAT_R_H) 数据访问层
 */
@Mapper
public interface ST_PSTAT_R_HData {

    /**
     * 批量 MERGE（原子 upsert）：存在则覆盖、不存在则插入，基于联合主键 (STCD, IDTM)
     * @param quPojo 雨量小时数据列表
     * @return 受影响行数
     */
    Integer upsertAll(@Param(value = "quPojo") List<ST_PSTAT_RPojo> quPojo);

    /**
     * 各站最大小时雨量，按最大雨量降序返回
     */
    List<ST_PSTAT_RPojo> selectMaxAccpHour(@Param(value = "stcdList") List<String> stcdList,@Param(value = "stime") String stime,@Param(value = "etime") String etime);
}
