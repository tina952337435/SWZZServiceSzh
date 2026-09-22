package swzzmodeserver.workserver.data.swzzflood;

import swzzmodeserver.workserver.pojo.swzzflood.ST_RAINFALL_TREEPojo;
import swzzmodeserver.tools.ParamField;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ST_RAINFALL_TREEData {

    List<ST_RAINFALL_TREEPojo> selectList(@Param(value = "key") String key);

    ST_RAINFALL_TREEPojo selectOne(@Param(value = "ID") String ID);

    Integer insertOne(ST_RAINFALL_TREEPojo pojo);

    Integer upDateOne(ST_RAINFALL_TREEPojo pojo);

    Integer deleteOne(@Param(value = "ID") String ID);

    Integer insertALL(@Param(value = "bpPojo") List<ST_RAINFALL_TREEPojo> bpPojo);

    Integer updateALL(@Param(value = "bpPojo") List<ST_RAINFALL_TREEPojo> bpPojo);

    Integer deleteALL(@Param(value = "bpPojo") List<ParamField> bpPojo);
}
