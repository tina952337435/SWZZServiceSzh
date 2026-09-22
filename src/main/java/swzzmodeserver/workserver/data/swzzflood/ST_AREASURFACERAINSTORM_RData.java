package swzzmodeserver.workserver.data.swzzflood;

import swzzmodeserver.workserver.pojo.swzzflood.ST_AREASURFACERAINSTORM_RPojo;
import swzzmodeserver.tools.ParamField;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ST_AREASURFACERAINSTORM_RData {

    List<ST_AREASURFACERAINSTORM_RPojo> selectList(@Param(value = "key") String key);

    ST_AREASURFACERAINSTORM_RPojo selectOne(@Param(value = "STCD") String STCD, @Param(value = "TM") String TM, @Param(value = "TYPE") String TYPE);

    Integer insertOne(ST_AREASURFACERAINSTORM_RPojo pojo);

    Integer upDateOne(ST_AREASURFACERAINSTORM_RPojo pojo);

    Integer deleteOne(@Param(value = "STCD") String STCD, @Param(value = "TM") String TM, @Param(value = "TYPE") String TYPE);

    Integer insertALL(@Param(value = "bpPojo") List<ST_AREASURFACERAINSTORM_RPojo> bpPojo);

    Integer updateALL(@Param(value = "bpPojo") List<ST_AREASURFACERAINSTORM_RPojo> bpPojo);

    Integer deleteALL(@Param(value = "bpPojo") List<ParamField> bpPojo);
}
