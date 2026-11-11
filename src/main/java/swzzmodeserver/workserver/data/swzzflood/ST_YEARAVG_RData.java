package swzzmodeserver.workserver.data.swzzflood;

import swzzmodeserver.workserver.pojo.swzzflood.ST_YEARAVG_RPojo;
import swzzmodeserver.tools.ParamField;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ST_YEARAVG_RData {

    List<ST_YEARAVG_RPojo> selectList(@Param(value = "stcd") String stcd,
                                      @Param(value = "type") String type,
                                      @Param(value = "key") String key);

    ST_YEARAVG_RPojo selectOne(@Param(value = "STCD") String STCD,
                               @Param(value = "YEAR") Integer YEAR,
                               @Param(value = "TYPE") String TYPE);

    Integer insertOne(ST_YEARAVG_RPojo pojo);

    Integer upDateOne(ST_YEARAVG_RPojo pojo);

    Integer deleteOne(@Param(value = "STCD") String STCD,
                      @Param(value = "YEAR") Integer YEAR,
                      @Param(value = "TYPE") String TYPE);

    Integer insertALL(@Param(value = "bpPojo") List<ST_YEARAVG_RPojo> bpPojo);

    Integer updateALL(@Param(value = "bpPojo") List<ST_YEARAVG_RPojo> bpPojo);

    Integer deleteALL(@Param(value = "bpPojo") List<ParamField> bpPojo);
}
