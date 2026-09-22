package swzzmodeserver.workserver.data.swzzflood;

import swzzmodeserver.workserver.pojo.swzzflood.SN_TARGETDATAPojo;
import swzzmodeserver.tools.ParamField;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface SN_TARGETDATAData {

    List<SN_TARGETDATAPojo> selectList(@Param(value = "key") String key);

    SN_TARGETDATAPojo selectOne(@Param(value = "SID") String SID);

    Integer insertOne(SN_TARGETDATAPojo pojo);

    Integer upDateOne(SN_TARGETDATAPojo pojo);

    Integer deleteOne(@Param(value = "SID") String SID);

    Integer insertALL(@Param(value = "bpPojo") List<SN_TARGETDATAPojo> bpPojo);

    Integer updateALL(@Param(value = "bpPojo") List<SN_TARGETDATAPojo> bpPojo);

    Integer deleteALL(@Param(value = "bpPojo") List<ParamField> bpPojo);
}
