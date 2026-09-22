package swzzmodeserver.workserver.data.swzzflood;

import swzzmodeserver.workserver.pojo.swzzflood.ST_BYTZ_SPojo;
import swzzmodeserver.tools.ParamField;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ST_BYTZ_SData {

    List<ST_BYTZ_SPojo> selectList(@Param(value = "key") String key);

    ST_BYTZ_SPojo selectOne(@Param(value = "BYID") String BYID);

    Integer insertOne(ST_BYTZ_SPojo pojo);

    Integer upDateOne(ST_BYTZ_SPojo pojo);

    Integer deleteOne(@Param(value = "BYID") String BYID);

    Integer insertALL(@Param(value = "bpPojo") List<ST_BYTZ_SPojo> bpPojo);

    Integer updateALL(@Param(value = "bpPojo") List<ST_BYTZ_SPojo> bpPojo);

    Integer deleteALL(@Param(value = "bpPojo") List<ParamField> bpPojo);
}
