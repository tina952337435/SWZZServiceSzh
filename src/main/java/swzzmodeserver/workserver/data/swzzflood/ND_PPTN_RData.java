package swzzmodeserver.workserver.data.swzzflood;

import swzzmodeserver.workserver.pojo.swzzflood.ND_PPTN_RPojo;
import swzzmodeserver.tools.ParamField;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ND_PPTN_RData {

    List<ND_PPTN_RPojo> selectList(@Param(value = "key") String key);

    ND_PPTN_RPojo selectOne(@Param(value = "STCD") String STCD, @Param(value = "TM") String TM);

    Integer insertOne(ND_PPTN_RPojo pojo);

    Integer upDateOne(ND_PPTN_RPojo pojo);

    Integer deleteOne(@Param(value = "STCD") String STCD, @Param(value = "TM") String TM);

    Integer insertALL(@Param(value = "bpPojo") List<ND_PPTN_RPojo> bpPojo);

    Integer updateALL(@Param(value = "bpPojo") List<ND_PPTN_RPojo> bpPojo);

    Integer deleteALL(@Param(value = "bpPojo") List<ParamField> bpPojo);
}
