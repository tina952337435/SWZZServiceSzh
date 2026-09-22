package swzzmodeserver.workserver.data.swzzflood;

import swzzmodeserver.workserver.pojo.swzzflood.ZHUANTI_TYPEPojo;
import swzzmodeserver.tools.ParamField;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ZHUANTI_TYPEData {

    List<ZHUANTI_TYPEPojo> selectList(@Param(value = "key") String key);

    ZHUANTI_TYPEPojo selectOne(@Param(value = "FZID") String FZID);

    Integer insertOne(ZHUANTI_TYPEPojo pojo);

    Integer upDateOne(ZHUANTI_TYPEPojo pojo);

    Integer deleteOne(@Param(value = "FZID") String FZID);

    Integer insertALL(@Param(value = "bpPojo") List<ZHUANTI_TYPEPojo> bpPojo);

    Integer updateALL(@Param(value = "bpPojo") List<ZHUANTI_TYPEPojo> bpPojo);

    Integer deleteALL(@Param(value = "bpPojo") List<ParamField> bpPojo);
}
