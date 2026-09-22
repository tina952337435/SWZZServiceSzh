package swzzmodeserver.workserver.data.swzzflood;

import swzzmodeserver.workserver.pojo.swzzflood.ST_RAINSTORMFREQUENCY_RDBZSWZFPojo;
import swzzmodeserver.workserver.pojo.swzzflood.ST_RAINSTORMFREQUENCY_RDBZSWZFSelParam;
import swzzmodeserver.tools.ParamField;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ST_RAINSTORMFREQUENCY_RDBZSWZFData {

    List<ST_RAINSTORMFREQUENCY_RDBZSWZFPojo> selectList(@Param(value = "param") ST_RAINSTORMFREQUENCY_RDBZSWZFSelParam param);

    ST_RAINSTORMFREQUENCY_RDBZSWZFPojo selectOne(@Param(value = "BYSTCD") String BYSTCD, @Param(value = "BGTM") String BGTM, @Param(value = "ENDTM") String ENDTM, @Param(value = "STCD") String STCD);

    Integer insertOne(ST_RAINSTORMFREQUENCY_RDBZSWZFPojo pojo);

    Integer upDateOne(ST_RAINSTORMFREQUENCY_RDBZSWZFPojo pojo);

    Integer deleteOne(@Param(value = "BYSTCD") String BYSTCD, @Param(value = "BGTM") String BGTM, @Param(value = "ENDTM") String ENDTM, @Param(value = "STCD") String STCD);

    Integer insertALL(@Param(value = "bpPojo") List<ST_RAINSTORMFREQUENCY_RDBZSWZFPojo> bpPojo);

    Integer updateALL(@Param(value = "bpPojo") List<ST_RAINSTORMFREQUENCY_RDBZSWZFPojo> bpPojo);

    Integer deleteALL(@Param(value = "bpPojo") List<ParamField> bpPojo);
}
