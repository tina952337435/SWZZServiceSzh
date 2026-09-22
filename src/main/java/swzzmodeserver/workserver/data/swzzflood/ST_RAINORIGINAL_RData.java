package swzzmodeserver.workserver.data.swzzflood;

import swzzmodeserver.workserver.pojo.swzzflood.ST_RAINORIGINAL_RPojo;
import swzzmodeserver.tools.ParamField;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ST_RAINORIGINAL_RData {

    List<ST_RAINORIGINAL_RPojo> selectList(@Param(value = "key") String key);

    ST_RAINORIGINAL_RPojo selectOne(@Param(value = "STCD") String STCD, @Param(value = "BGTM") String BGTM, @Param(value = "ENDTM") String ENDTM);

    Integer insertOne(ST_RAINORIGINAL_RPojo pojo);

    Integer upDateOne(ST_RAINORIGINAL_RPojo pojo);

    Integer deleteOne(@Param(value = "STCD") String STCD, @Param(value = "BGTM") String BGTM, @Param(value = "ENDTM") String ENDTM);

    Integer insertALL(@Param(value = "bpPojo") List<ST_RAINORIGINAL_RPojo> bpPojo);

    Integer updateALL(@Param(value = "bpPojo") List<ST_RAINORIGINAL_RPojo> bpPojo);

    Integer deleteALL(@Param(value = "bpPojo") List<ParamField> bpPojo);
}
