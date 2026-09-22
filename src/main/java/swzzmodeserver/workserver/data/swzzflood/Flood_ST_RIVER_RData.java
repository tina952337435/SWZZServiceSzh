package swzzmodeserver.workserver.data.swzzflood;

import swzzmodeserver.workserver.pojo.swzzflood.Flood_ST_RIVER_RPojo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface Flood_ST_RIVER_RData {
    List<Flood_ST_RIVER_RPojo> selectListByTime(@Param(value = "stcdList") List<String> stcdList,
                                                @Param(value = "stime") String stime,
                                                @Param(value = "etime") String etime);
}
