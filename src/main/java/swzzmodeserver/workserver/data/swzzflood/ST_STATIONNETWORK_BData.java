package swzzmodeserver.workserver.data.swzzflood;

import swzzmodeserver.workserver.pojo.swzzflood.ST_STATIONNETWORK_BPojo;
import swzzmodeserver.tools.ParamField;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ST_STATIONNETWORK_BData {

    List<ST_STATIONNETWORK_BPojo> selectList(@Param(value = "key") String key);

    ST_STATIONNETWORK_BPojo selectOne(@Param(value = "STCD") String STCD);

    Integer insertOne(ST_STATIONNETWORK_BPojo pojo);

    Integer upDateOne(ST_STATIONNETWORK_BPojo pojo);

    Integer deleteOne(@Param(value = "STCD") String STCD);

    Integer insertALL(@Param(value = "bpPojo") List<ST_STATIONNETWORK_BPojo> bpPojo);

    Integer updateALL(@Param(value = "bpPojo") List<ST_STATIONNETWORK_BPojo> bpPojo);

    Integer deleteALL(@Param(value = "bpPojo") List<ParamField> bpPojo);
}
