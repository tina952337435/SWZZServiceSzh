package swzzmodeserver.workserver.data.swzzflood;

import swzzmodeserver.workserver.pojo.swzzflood.ST_PPTNDAY_RPojo;
import swzzmodeserver.tools.ParamField;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ST_PPTNDAY_RData {

    List<ST_PPTNDAY_RPojo> selectList(@Param(value = "key") String key);

    ST_PPTNDAY_RPojo selectOne(@Param(value = "STCD") String STCD, @Param(value = "TM") String TM, @Param(value = "DTYPE") String DTYPE);

    Integer insertOne(ST_PPTNDAY_RPojo pojo);

    Integer upDateOne(ST_PPTNDAY_RPojo pojo);

    Integer deleteOne(@Param(value = "STCD") String STCD, @Param(value = "TM") String TM, @Param(value = "DTYPE") String DTYPE);

    Integer insertALL(@Param(value = "bpPojo") List<ST_PPTNDAY_RPojo> bpPojo);

    Integer updateALL(@Param(value = "bpPojo") List<ST_PPTNDAY_RPojo> bpPojo);

    Integer deleteALL(@Param(value = "bpPojo") List<ParamField> bpPojo);
}
