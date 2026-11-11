package swzzmodeserver.workserver.data.swzzflood;

import swzzmodeserver.workserver.pojo.swzzflood.ST_RAINYDAY_RPojo;
import swzzmodeserver.tools.ParamField;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ST_RAINYDAY_RData {

    List<ST_RAINYDAY_RPojo> selectList(@Param(value = "key") String key);

    /** 查指定月份、指定起始年份之后的多年雨日记录（多年平均面雨量用） */
    List<ST_RAINYDAY_RPojo> selectByMonthYear(@Param(value = "month") Integer month, @Param(value = "year") Integer year);

    ST_RAINYDAY_RPojo selectOne(@Param(value = "STCD") String STCD, @Param(value = "TM") String TM);

    Integer insertOne(ST_RAINYDAY_RPojo pojo);

    Integer upDateOne(ST_RAINYDAY_RPojo pojo);

    Integer deleteOne(@Param(value = "STCD") String STCD, @Param(value = "TM") String TM);

    Integer insertALL(@Param(value = "bpPojo") List<ST_RAINYDAY_RPojo> bpPojo);

    Integer updateALL(@Param(value = "bpPojo") List<ST_RAINYDAY_RPojo> bpPojo);

    Integer deleteALL(@Param(value = "bpPojo") List<ParamField> bpPojo);
}
