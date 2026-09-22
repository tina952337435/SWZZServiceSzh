package swzzmodeserver.workserver.data.swzzflood;

import swzzmodeserver.workserver.pojo.swzzflood.ST_INTERPOLATIONSCHEME_BPojo;
import swzzmodeserver.tools.ParamField;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ST_INTERPOLATIONSCHEME_BData {

    List<ST_INTERPOLATIONSCHEME_BPojo> selectList(@Param(value = "key") String key);

    ST_INTERPOLATIONSCHEME_BPojo selectOne(@Param(value = "CID") String CID);

    Integer insertOne(ST_INTERPOLATIONSCHEME_BPojo pojo);

    Integer upDateOne(ST_INTERPOLATIONSCHEME_BPojo pojo);

    Integer deleteOne(@Param(value = "CID") String CID);

    Integer insertALL(@Param(value = "bpPojo") List<ST_INTERPOLATIONSCHEME_BPojo> bpPojo);

    Integer updateALL(@Param(value = "bpPojo") List<ST_INTERPOLATIONSCHEME_BPojo> bpPojo);

    Integer deleteALL(@Param(value = "bpPojo") List<ParamField> bpPojo);
}
