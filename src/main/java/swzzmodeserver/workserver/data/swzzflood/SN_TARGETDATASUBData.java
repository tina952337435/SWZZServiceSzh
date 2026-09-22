package swzzmodeserver.workserver.data.swzzflood;

import swzzmodeserver.workserver.pojo.swzzflood.SN_TARGETDATASUBPojo;
import swzzmodeserver.tools.ParamField;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface SN_TARGETDATASUBData {

    List<SN_TARGETDATASUBPojo> selectList(@Param(value = "key") String key);

    SN_TARGETDATASUBPojo selectOne(@Param(value = "SNID") String SNID);

    Integer insertOne(SN_TARGETDATASUBPojo pojo);

    Integer upDateOne(SN_TARGETDATASUBPojo pojo);

    Integer deleteOne(@Param(value = "SNID") String SNID);

    Integer insertALL(@Param(value = "bpPojo") List<SN_TARGETDATASUBPojo> bpPojo);

    Integer updateALL(@Param(value = "bpPojo") List<SN_TARGETDATASUBPojo> bpPojo);

    Integer deleteALL(@Param(value = "bpPojo") List<ParamField> bpPojo);
}
