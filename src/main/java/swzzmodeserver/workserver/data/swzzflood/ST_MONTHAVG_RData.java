package swzzmodeserver.workserver.data.swzzflood;

import swzzmodeserver.workserver.pojo.swzzflood.ST_MONTHAVG_RPojo;
import swzzmodeserver.tools.ParamField;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ST_MONTHAVG_RData {

    List<ST_MONTHAVG_RPojo> selectList(@Param(value = "stcd") String stcd,
                                       @Param(value = "type") String type,
                                       @Param(value = "key") String key);

    ST_MONTHAVG_RPojo selectOne(@Param(value = "STCD") String STCD,
                                 @Param(value = "MONTH") Integer MONTH,
                                 @Param(value = "TYPE") String TYPE);

    Integer insertOne(ST_MONTHAVG_RPojo pojo);

    Integer upDateOne(ST_MONTHAVG_RPojo pojo);

    Integer deleteOne(@Param(value = "STCD") String STCD,
                      @Param(value = "MONTH") Integer MONTH,
                      @Param(value = "TYPE") String TYPE);

    Integer insertALL(@Param(value = "bpPojo") List<ST_MONTHAVG_RPojo> bpPojo);

    Integer updateALL(@Param(value = "bpPojo") List<ST_MONTHAVG_RPojo> bpPojo);

    Integer deleteALL(@Param(value = "bpPojo") List<ParamField> bpPojo);
}
