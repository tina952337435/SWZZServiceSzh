package swzzmodeserver.workserver.data.swzzrtsq;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_TIDE_RPojo;

import java.util.List;

@Mapper
public interface RTSQST_TIDE_RData {
    Integer insertAll(@Param(value = "quPojo") List<ST_TIDE_RPojo> quPojo);
    Integer upsertAll(@Param(value = "quPojo") List<ST_TIDE_RPojo> quPojo);

    /**
     * 查询潮位分钟序列（用于高低潮识别）
     */
    List<ST_TIDE_RPojo> selectTideSeq(@Param(value = "stcdList") List<String> stcdList,
                                      @Param(value = "stime") String stime,
                                      @Param(value = "etime") String etime);

    /**
     * 查询潮位序列（含高低潮标记 HLTDMK）
     */
    List<ST_TIDE_RPojo> selectTideList(@Param(value = "stcdList") List<String> stcdList,
                                       @Param(value = "stime") String stime,
                                       @Param(value = "etime") String etime);

    /**
     * 批量更新高低潮标记 HLTDMK（按 STCD+TM）
     */
    Integer updateHltAll(@Param(value = "objList") List<ST_TIDE_RPojo> objList);
}
