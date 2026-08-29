package swzzmodeserver.workserver.data.swzzrtsq;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_PDMMYAV_SPojo;

import java.util.List;

/**
 * 旬月降水量均值表 (ST_PDMMYAV_S) 数据访问层
 */
@Mapper
public interface ST_PDMMYAV_SData {

    /**
     * 查询多年平均旬月降水量
     * @param stcdList 测站编码列表
     * @param mnth     月份 (1-12)
     * @param prdtp    旬月标示 (1上旬 2中旬 3下旬 4全月)
     * @return 多年平均降水量列表
     */
    List<ST_PDMMYAV_SPojo> selectList(@Param(value = "stcdList") List<String> stcdList,
                                       @Param(value = "mnth") Integer mnth,
                                       @Param(value = "prdtp") Integer prdtp);
}
