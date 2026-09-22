package swzzmodeserver.workserver.data.swzzflood;

import swzzmodeserver.workserver.pojo.swzzflood.ND_PPTN_RHOURPojo;
import swzzmodeserver.tools.ParamField;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ND_PPTN_RHOURData {

    List<ND_PPTN_RHOURPojo> selectList(@Param(value = "key") String key);

    ND_PPTN_RHOURPojo selectOne(@Param(value = "STCD") String STCD, @Param(value = "TM") String TM);

    Integer insertOne(ND_PPTN_RHOURPojo pojo);

    Integer upDateOne(ND_PPTN_RHOURPojo pojo);

    Integer deleteOne(@Param(value = "STCD") String STCD, @Param(value = "TM") String TM);

    Integer insertALL(@Param(value = "bpPojo") List<ND_PPTN_RHOURPojo> bpPojo);

    Integer updateALL(@Param(value = "bpPojo") List<ND_PPTN_RHOURPojo> bpPojo);

    Integer deleteALL(@Param(value = "bpPojo") List<ParamField> bpPojo);
}
