package swzzmodeserver.workserver.data.swzzflood;

import swzzmodeserver.workserver.pojo.swzzflood.ST_RAINFALLPATTERN_BPojo;
import swzzmodeserver.tools.ParamField;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ST_RAINFALLPATTERN_BData {

    List<ST_RAINFALLPATTERN_BPojo> selectList(@Param(value = "key") String key);

    ST_RAINFALLPATTERN_BPojo selectOne(@Param(value = "TYPE") String TYPE);

    Integer insertOne(ST_RAINFALLPATTERN_BPojo pojo);

    Integer upDateOne(ST_RAINFALLPATTERN_BPojo pojo);

    Integer deleteOne(@Param(value = "TYPE") String TYPE);

    Integer insertALL(@Param(value = "bpPojo") List<ST_RAINFALLPATTERN_BPojo> bpPojo);

    Integer updateALL(@Param(value = "bpPojo") List<ST_RAINFALLPATTERN_BPojo> bpPojo);

    Integer deleteALL(@Param(value = "bpPojo") List<ParamField> bpPojo);
}
