package swzzmodeserver.workserver.data.swzzrtsq;

import org.apache.ibatis.annotations.Mapper;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_FLOW_RPojo;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ST_FLOW_RData {

    List<ST_FLOW_RPojo> selectNew(@Param(value = "stcdList") List<String> stcdList,@Param(value = "stime") String stime,@Param(value = "etime") String etime);

    List<ST_FLOW_RPojo> selectHis(@Param(value = "stcdList") List<String> stcdList,@Param(value = "stime") String stime,@Param(value = "etime") String etime);

    Integer insertAll(@Param(value = "quPojo") List<ST_FLOW_RPojo> quPojo);
    Integer upsertAll(@Param(value = "quPojo") List<ST_FLOW_RPojo> quPojo);


    List<ST_FLOW_RPojo> selectHisAll(
        @Param(value = "stcdList") List<String> stcdList,
        @Param(value = "stime") String stime,
        @Param(value = "etime") String etime,
        @Param(value = "startindex") Integer startindex,
        @Param(value = "pagesize") Integer pagesize);



    public Integer selectHisAllCount(
        @Param(value = "stcdList") List<String> stcdList,
        @Param(value = "stime") String stime,
        @Param(value = "etime") String etime
    );



    List<ST_FLOW_RPojo> selectHisQV(
        @Param(value = "stcdList") List<String> stcdList,
        @Param(value = "stime") String stime,
        @Param(value = "etime") String etime
    );

    List<ST_FLOW_RPojo> selectHisDayAvg(
        @Param(value = "stcdList") List<String> stcdList,
        @Param(value = "stime") String stime,
        @Param(value = "etime") String etime
    );

    /**
     * 日平均流量（带有效性过滤）：剔除 |Q| 超过 maxQ 的遥测异常值（如蒋古渡 -70 万、+3.6 万的坏值），
     * 返回每站每日一条，CNT 为该日参与计算的样本数，供调用方剔除采样过稀的日。
     */
    List<ST_FLOW_RPojo> selectDayAvgSane(
        @Param(value = "stcdList") List<String> stcdList,
        @Param(value = "stime") String stime,
        @Param(value = "etime") String etime,
        @Param(value = "maxQ") Double maxQ
    );


}
