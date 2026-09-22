package swzzmodeserver.workserver.data.swzzflood;

import swzzmodeserver.workserver.pojo.swzzflood.ST_PPTNDAY_R_SQTZPojo;
import swzzmodeserver.tools.ParamField;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ST_PPTNDAY_R_SQTZData {

    List<ST_PPTNDAY_R_SQTZPojo> selectList(@Param(value = "key") String key);

    ST_PPTNDAY_R_SQTZPojo selectOne(@Param(value = "STCD") String STCD, @Param(value = "TM") String TM);

    Integer insertOne(ST_PPTNDAY_R_SQTZPojo pojo);

    Integer upDateOne(ST_PPTNDAY_R_SQTZPojo pojo);

    Integer deleteOne(@Param(value = "STCD") String STCD, @Param(value = "TM") String TM);

    Integer insertALL(@Param(value = "bpPojo") List<ST_PPTNDAY_R_SQTZPojo> bpPojo);

    Integer updateALL(@Param(value = "bpPojo") List<ST_PPTNDAY_R_SQTZPojo> bpPojo);

    Integer deleteALL(@Param(value = "bpPojo") List<ParamField> bpPojo);
}
