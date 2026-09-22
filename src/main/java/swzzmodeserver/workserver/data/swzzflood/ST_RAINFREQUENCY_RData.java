package swzzmodeserver.workserver.data.swzzflood;

import swzzmodeserver.workserver.pojo.swzzflood.ST_RAINFREQUENCY_RPojo;
import swzzmodeserver.tools.ParamField;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ST_RAINFREQUENCY_RData {

    List<ST_RAINFREQUENCY_RPojo> selectList(@Param(value = "key") String key);

    ST_RAINFREQUENCY_RPojo selectOne(@Param(value = "STCD") String STCD, @Param(value = "TYPE") String TYPE);

    Integer insertOne(ST_RAINFREQUENCY_RPojo pojo);

    Integer upDateOne(ST_RAINFREQUENCY_RPojo pojo);

    Integer deleteOne(@Param(value = "STCD") String STCD, @Param(value = "TYPE") String TYPE);

    Integer insertALL(@Param(value = "bpPojo") List<ST_RAINFREQUENCY_RPojo> bpPojo);

    Integer updateALL(@Param(value = "bpPojo") List<ST_RAINFREQUENCY_RPojo> bpPojo);

    Integer deleteALL(@Param(value = "bpPojo") List<ParamField> bpPojo);
}
