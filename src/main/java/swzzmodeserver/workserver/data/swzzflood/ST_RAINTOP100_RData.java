package swzzmodeserver.workserver.data.swzzflood;

import swzzmodeserver.workserver.pojo.swzzflood.ST_RAINTOP100_RPojo;
import swzzmodeserver.tools.ParamField;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ST_RAINTOP100_RData {

    List<ST_RAINTOP100_RPojo> selectList(@Param(value = "key") String key);

    ST_RAINTOP100_RPojo selectOne(@Param(value = "STCD") String STCD, @Param(value = "ORDERNO") Integer ORDERNO, @Param(value = "TYPE") String TYPE);

    Integer insertOne(ST_RAINTOP100_RPojo pojo);

    Integer upDateOne(ST_RAINTOP100_RPojo pojo);

    Integer deleteOne(@Param(value = "STCD") String STCD, @Param(value = "ORDERNO") Integer ORDERNO, @Param(value = "TYPE") String TYPE);

    Integer insertALL(@Param(value = "bpPojo") List<ST_RAINTOP100_RPojo> bpPojo);

    Integer updateALL(@Param(value = "bpPojo") List<ST_RAINTOP100_RPojo> bpPojo);

    Integer deleteALL(@Param(value = "bpPojo") List<ParamField> bpPojo);
}
