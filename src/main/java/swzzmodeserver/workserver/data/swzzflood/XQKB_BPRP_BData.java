package swzzmodeserver.workserver.data.swzzflood;

import swzzmodeserver.workserver.pojo.swzzflood.XQKB_BPRP_BPojo;
import swzzmodeserver.tools.ParamField;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface XQKB_BPRP_BData {

    List<XQKB_BPRP_BPojo> selectList(@Param(value = "key") String key);

    XQKB_BPRP_BPojo selectOne(@Param(value = "STCD") String STCD);

    Integer insertOne(XQKB_BPRP_BPojo pojo);

    Integer upDateOne(XQKB_BPRP_BPojo pojo);

    Integer deleteOne(@Param(value = "STCD") String STCD);

    Integer insertALL(@Param(value = "bpPojo") List<XQKB_BPRP_BPojo> bpPojo);

    Integer updateALL(@Param(value = "bpPojo") List<XQKB_BPRP_BPojo> bpPojo);

    Integer deleteALL(@Param(value = "bpPojo") List<ParamField> bpPojo);
}
