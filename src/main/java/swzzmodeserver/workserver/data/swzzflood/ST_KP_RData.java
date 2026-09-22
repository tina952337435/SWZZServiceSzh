package swzzmodeserver.workserver.data.swzzflood;

import swzzmodeserver.workserver.pojo.swzzflood.ST_KP_RPojo;
import swzzmodeserver.tools.ParamField;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ST_KP_RData {

    List<ST_KP_RPojo> selectList(@Param(value = "key") String key);

    ST_KP_RPojo selectOne(@Param(value = "KPID") String KPID);

    Integer insertOne(ST_KP_RPojo pojo);

    Integer upDateOne(ST_KP_RPojo pojo);

    Integer deleteOne(@Param(value = "KPID") String KPID);

    Integer insertALL(@Param(value = "bpPojo") List<ST_KP_RPojo> bpPojo);

    Integer updateALL(@Param(value = "bpPojo") List<ST_KP_RPojo> bpPojo);

    Integer deleteALL(@Param(value = "bpPojo") List<ParamField> bpPojo);
}
