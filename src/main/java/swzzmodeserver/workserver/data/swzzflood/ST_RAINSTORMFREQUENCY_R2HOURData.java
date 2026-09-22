package swzzmodeserver.workserver.data.swzzflood;

import swzzmodeserver.workserver.pojo.swzzflood.ST_RAINSTORMFREQUENCY_R2HOURPojo;
import swzzmodeserver.tools.ParamField;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ST_RAINSTORMFREQUENCY_R2HOURData {

    List<ST_RAINSTORMFREQUENCY_R2HOURPojo> selectList(@Param(value = "key") String key);

    ST_RAINSTORMFREQUENCY_R2HOURPojo selectOne(@Param(value = "STCD") String STCD, @Param(value = "BGTM") String BGTM, @Param(value = "ENDTM") String ENDTM);

    Integer insertOne(ST_RAINSTORMFREQUENCY_R2HOURPojo pojo);

    Integer upDateOne(ST_RAINSTORMFREQUENCY_R2HOURPojo pojo);

    Integer deleteOne(@Param(value = "STCD") String STCD, @Param(value = "BGTM") String BGTM, @Param(value = "ENDTM") String ENDTM);

    Integer insertALL(@Param(value = "bpPojo") List<ST_RAINSTORMFREQUENCY_R2HOURPojo> bpPojo);

    Integer updateALL(@Param(value = "bpPojo") List<ST_RAINSTORMFREQUENCY_R2HOURPojo> bpPojo);

    Integer deleteALL(@Param(value = "bpPojo") List<ParamField> bpPojo);
}
