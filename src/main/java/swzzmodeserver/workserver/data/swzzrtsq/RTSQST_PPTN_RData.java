package swzzmodeserver.workserver.data.swzzrtsq;

import swzzmodeserver.workserver.pojo.swzzrtsq.GetWaterViewNewPojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_PPTN_RDto;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_PPTN_RPojo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import swzzmodeserver.workserver.pojo.swzzrtsq.TSDBPojo;

import java.util.List;

@Mapper
public interface RTSQST_PPTN_RData {
    List<ST_PPTN_RPojo> selectListIsDay(@Param(value = "stcdList") List<String> stcdList,
            @Param(value = "stime") String stime, @Param(value = "etime") String etime);

    List<ST_PPTN_RPojo> selectList(@Param(value = "stcdList") List<String> stcdList,
            @Param(value = "stime") String stime, @Param(value = "etime") String etime);

    List<ST_PPTN_RPojo> queryList(@Param(value = "stcdList") List<String> stcdList,
            @Param(value = "stime") String stime, @Param(value = "etime") String etime);

    List<ST_PPTN_RPojo> selectListByHouse(@Param(value = "stcdList") List<String> stcdList,
            @Param(value = "stime") String stime, @Param(value = "etime") String etime,
            @Param(value = "mtype") String mtype);

    List<ST_PPTN_RPojo> selectListByTime(@Param(value = "stcdList") List<String> stcdList,
            @Param(value = "stime") String stime, @Param(value = "etime") String etime,
            @Param(value = "mtype") String mtype);

    /**
     * 最大 60 分钟雨量：60 分钟累计滑动和放到数据库窗口函数算，只回最大那一条
     * （STCD=站码、TM=60min 起始时间、DRP=60min 累计雨量）。
     * 月报「全市最大 60min 雨量」用，避免把整月 5 分钟雨量全量拉进内存。
     */
    List<ST_PPTN_RPojo> selectMax60Rain(@Param(value = "stcdList") List<String> stcdList,
            @Param(value = "stime") String stime, @Param(value = "etime") String etime);

    /*
     * 过滤掉降雨量为0的记录
     */
    List<ST_PPTN_RPojo> selectListByTimeNull(@Param(value = "stcdList") List<String> stcdList,
            @Param(value = "stime") String stime, @Param(value = "etime") String etime,
            @Param(value = "mtype") String mtype);

    Integer insertAll(@Param(value = "quPojo") List<ST_PPTN_RPojo> quPojo);

    List<ST_PPTN_RDto> selectListBySen(@Param(value = "stcdList") List<String> stcdList,
            @Param(value = "etime") String etime, @Param(value = "stcd") String stcd);

    List<ST_PPTN_RPojo> selectListDanZhanByHouse(@Param(value = "stcdList") List<String> stcdList,
            @Param(value = "stime") String stime, @Param(value = "etime") String etime);

    List<ST_PPTN_RPojo> selectListSumByHour(@Param(value = "stcdList") List<String> stcdList,
            @Param(value = "stime") String stime, @Param(value = "etime") String etime,
            @Param(value = "flag") String flag);

    List<ST_PPTN_RPojo> selectListSumByDay(@Param(value = "stcdList") List<String> stcdList,
            @Param(value = "stime") String stime, @Param(value = "etime") String etime,
            @Param(value = "flag") String flag);

    List<ST_PPTN_RPojo> queryDRPList(@Param(value = "stime") String stime, @Param(value = "etime") String etime,
            @Param(value = "MTYPE") String MTYPE, @Param(value = "listSTCD") List<String> listSTCD);

    List<ST_PPTN_RPojo> queryHOURDRPList(@Param(value = "stime") String stime, @Param(value = "etime") String etime,
            @Param(value = "MTYPE") String MTYPE, @Param(value = "listSTCD") List<String> listSTCD);

    List<ST_PPTN_RPojo> queryDAYDRPList(@Param(value = "stime") String stime, @Param(value = "etime") String etime,
            @Param(value = "MTYPE") String MTYPE, @Param(value = "listSTCD") List<String> listSTCD);

    List<ST_PPTN_RPojo> querySUMDRPList(@Param(value = "stime") String stime, @Param(value = "etime") String etime,
            @Param(value = "MTYPE") String MTYPE, @Param(value = "listSTCD") List<String> listSTCD);

    List<ST_PPTN_RPojo> queryMAXHOURDRPList(@Param(value = "stime") String stime, @Param(value = "etime") String etime,
            @Param(value = "MTYPE") String MTYPE, @Param(value = "listSTCD") List<String> listSTCD);

    List<TSDBPojo> selectTSDBList(@Param(value = "stcdList") List<String> stcdList,
            @Param(value = "stime") String stime, @Param(value = "etime") String etime);

    List<TSDBPojo> selectTSDBListtTop(@Param(value = "stcdList") List<String> stcdList,
            @Param(value = "stime") String stime, @Param(value = "etime") String etime);

    List<ST_PPTN_RPojo> selectListTotal(@Param(value = "stcdList") List<String> stcdList,
            @Param(value = "stime") String stime, @Param(value = "etime") String etime);

    List<ST_PPTN_RPojo> selectListHourly(@Param(value = "stcdList") List<String> stcdList,
            @Param(value = "stime") String stime, @Param(value = "etime") String etime);

    List<ST_PPTN_RPojo> selectListHourlyArea(@Param(value = "stcdList") List<String> stcdList,
            @Param(value = "stime") String stime, @Param(value = "etime") String etime);

    List<ST_PPTN_RPojo> selectListMinuArea(
            @Param(value = "stcdList") List<String> stcdList,
            @Param(value = "stime") String stime,
            @Param(value = "etime") String etime);

    List<ST_PPTN_RPojo> queryDRPListAll(
            @Param(value = "stime") String stime,
            @Param(value = "etime") String etime,
            @Param(value = "MTYPE") String MTYPE,
            @Param(value = "listSTCD") List<String> listSTCD,
            @Param(value = "startindex") Integer startindex,
            @Param(value = "pagesize") Integer pagesize);

    public Integer queryDRPListAllCount(@Param(value = "stime") String stime,
            @Param(value = "etime") String etime,
            @Param(value = "MTYPE") String MTYPE,
            @Param(value = "listSTCD") List<String> listSTCD);

    List<ST_PPTN_RPojo> selectListSL323(
            @Param(value = "stcdList") List<String> stcdList,
            @Param(value = "stime") String stime,
            @Param(value = "etime") String etime);

    /**
     * 批量 upsert：存在 (STCD, TM) 则更新 DRP/INTV/PDR/DYP/WTH，不存在则插入
     * 
     * @param quPojo 数据列表
     * @return 受影响行数
     */
    Integer upsertAll(@Param("quPojo") List<ST_PPTN_RPojo> quPojo);

    /**
     * 批量更新（仅更新已存在的记录，不插入新记录）
     * 用于补录同步：只覆盖已有 (STCD, TM) 的数据，不创建新记录
     * 
     * @param quPojo 数据列表
     * @return 受影响行数
     */
    Integer updatePptnBatch(@Param("quPojo") List<ST_PPTN_RPojo> quPojo);

    /**
     * 从 SL323 源查询雨量数据（无 top 限制，用于补录场景避免数据截断）
     */
    List<ST_PPTN_RPojo> selectListSL323NoLimit(
            @Param(value = "stcdList") List<String> stcdList,
            @Param(value = "stime") String stime,
            @Param(value = "etime") String etime);

}
