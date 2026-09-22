package swzzmodeserver.workserver.data.swzzflood;

import swzzmodeserver.workserver.pojo.swzzflood.ST_STATIONDISTANCE_BPojo;
import swzzmodeserver.tools.ParamField;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ST_STATIONDISTANCE_BData {

    List<ST_STATIONDISTANCE_BPojo> selectList(@Param(value = "key") String key);

    ST_STATIONDISTANCE_BPojo selectOne(@Param(value = "GID") String GID);

    Integer insertOne(ST_STATIONDISTANCE_BPojo pojo);

    Integer upDateOne(ST_STATIONDISTANCE_BPojo pojo);

    Integer deleteOne(@Param(value = "GID") String GID);

    Integer insertALL(@Param(value = "bpPojo") List<ST_STATIONDISTANCE_BPojo> bpPojo);

    Integer updateALL(@Param(value = "bpPojo") List<ST_STATIONDISTANCE_BPojo> bpPojo);

    Integer deleteALL(@Param(value = "bpPojo") List<ParamField> bpPojo);
}
