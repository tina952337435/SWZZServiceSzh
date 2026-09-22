package swzzmodeserver.workserver.data.swzzflood;

import swzzmodeserver.workserver.pojo.swzzflood.MY_FLOODPojo;
import swzzmodeserver.tools.ParamField;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface MY_FLOODData {

    List<MY_FLOODPojo> selectList(@Param(value = "key") String key);

    MY_FLOODPojo selectOne(@Param(value = "ID") String ID);

    Integer insertOne(MY_FLOODPojo pojo);

    Integer upDateOne(MY_FLOODPojo pojo);

    Integer deleteOne(@Param(value = "ID") String ID);

    Integer insertALL(@Param(value = "bpPojo") List<MY_FLOODPojo> bpPojo);

    Integer updateALL(@Param(value = "bpPojo") List<MY_FLOODPojo> bpPojo);

    Integer deleteALL(@Param(value = "bpPojo") List<ParamField> bpPojo);
}
