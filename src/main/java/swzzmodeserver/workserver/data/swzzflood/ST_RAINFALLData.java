package swzzmodeserver.workserver.data.swzzflood;

import swzzmodeserver.workserver.pojo.swzzflood.ST_RAINFALLPojo;
import swzzmodeserver.tools.ParamField;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ST_RAINFALLData {

    List<ST_RAINFALLPojo> selectList(@Param(value = "key") String key);

    ST_RAINFALLPojo selectOne(@Param(value = "ID") String ID);

    Integer insertOne(ST_RAINFALLPojo pojo);

    Integer upDateOne(ST_RAINFALLPojo pojo);

    Integer deleteOne(@Param(value = "ID") String ID);

    Integer insertALL(@Param(value = "bpPojo") List<ST_RAINFALLPojo> bpPojo);

    Integer updateALL(@Param(value = "bpPojo") List<ST_RAINFALLPojo> bpPojo);

    Integer deleteALL(@Param(value = "bpPojo") List<ParamField> bpPojo);
}
