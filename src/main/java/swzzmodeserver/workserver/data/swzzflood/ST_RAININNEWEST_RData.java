package swzzmodeserver.workserver.data.swzzflood;

import swzzmodeserver.workserver.pojo.swzzflood.ST_RAININNEWEST_RPojo;
import swzzmodeserver.tools.ParamField;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ST_RAININNEWEST_RData {

    List<ST_RAININNEWEST_RPojo> selectList(@Param(value = "key") String key);

    ST_RAININNEWEST_RPojo selectOne(@Param(value = "ID") String ID);

    Integer insertOne(ST_RAININNEWEST_RPojo pojo);

    Integer upDateOne(ST_RAININNEWEST_RPojo pojo);

    Integer deleteOne(@Param(value = "ID") String ID);

    Integer insertALL(@Param(value = "bpPojo") List<ST_RAININNEWEST_RPojo> bpPojo);

    Integer updateALL(@Param(value = "bpPojo") List<ST_RAININNEWEST_RPojo> bpPojo);

    Integer deleteALL(@Param(value = "bpPojo") List<ParamField> bpPojo);
}
