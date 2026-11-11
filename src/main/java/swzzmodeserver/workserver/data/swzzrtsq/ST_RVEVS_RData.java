package swzzmodeserver.workserver.data.swzzrtsq;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_RVEVS_RPojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_RVEVS_RTopNParam;

import java.util.List;

/**
 * SL323-2011 表90 河道水情极值表 (ST_RVEVS_R) 数据访问层
 */
@Mapper
public interface ST_RVEVS_RData {

    /**
     * 按站点+统计时段标志查询极值列表
     * @param stcdList 站点编码列表
     * @param sttdrcd 统计时段标志
     * @return 极值数据列表
     */
    List<ST_RVEVS_RPojo> selectListByStcdAndPeriod(
            @Param(value = "stcdList") List<String> stcdList,
            @Param(value = "sttdrcd") String sttdrcd);

    /**
     * 按站点+时段+时间范围查询极值列表
     * @param stcdList 站点编码列表
     * @param sttdrcd 统计时段标志
     * @param stime 开始时间
     * @param etime 结束时间
     * @return 极值数据列表
     */
    List<ST_RVEVS_RPojo> selectListByStcdAndPeriodAndTime(
            @Param(value = "stcdList") List<String> stcdList,
            @Param(value = "sttdrcd") String sttdrcd,
            @Param(value = "stime") String stime,
            @Param(value = "etime") String etime);

    /**
     * 按时间范围查询极值列表
     * @param stime 开始时间
     * @param etime 结束时间
     * @return 极值数据列表
     */
    List<ST_RVEVS_RPojo> selectListByTimeRange(
            @Param(value = "stime") String stime,
            @Param(value = "etime") String etime);

    /**
     * 多年历史时段对比查询：IDTM（截止后的次日零点）在 SQL 里减一天，直接返回数据日期
     * 与 ST_RVAV_RData.selectCompareList 口径一致，保证两张表的日数据落在同一自然日
     * @param stcdList 站点编码列表
     * @param sttdrcd 统计时段标志（1=一日）
     * @param stime 数据日期开始 yyyy-MM-dd HH:mm:ss
     * @param etime 数据日期结束 yyyy-MM-dd HH:mm:ss
     * @return 日极值列表（IDTM 为数据日期）
     */
    List<ST_RVEVS_RPojo> selectExtremeCompareList(
            @Param(value = "stcdList") List<String> stcdList,
            @Param(value = "sttdrcd") String sttdrcd,
            @Param(value = "stime") String stime,
            @Param(value = "etime") String etime);

    /**
     * 每站取日最高水位前 N 条 + 日最低水位前 N 条，按名次一一对齐（ROW_NUMBER 窗口函数在库内完成排名）
     * @param stcdList 站点编码列表
     * @param ranges 时间区间集合（可多段，非汛期一年两段）
     * @param topN 每站最高/最低各取前 N 条
     * @return 每站 N 条记录：RN(名次)、HTZ/HTZTM(最高前N)、LTZ/LTZTM(最低前N)
     */
    List<ST_RVEVS_RPojo> selectTopNExtreme(
            @Param(value = "stcdList") List<String> stcdList,
            @Param(value = "ranges") List<ST_RVEVS_RTopNParam.TimeRange> ranges,
            @Param(value = "topN") Integer topN);

    /**
     * 批量插入
     * @param quPojo 极值数据列表
     * @return 受影响行数
     */
    Integer insertAll(@Param(value = "quPojo") List<ST_RVEVS_RPojo> quPojo);

    /**
     * 按站点+标志时间+统计时段标志查询单条记录
     * @param stcd 测站编码
     * @param idtm 标志时间
     * @param sttdrcd 统计时段标志
     * @return 极值数据
     */
    ST_RVEVS_RPojo selectOne(
            @Param(value = "stcd") String stcd,
            @Param(value = "idtm") String idtm,
            @Param(value = "sttdrcd") String sttdrcd);

    /**
     * 批量 MERGE（原子 upsert）：存在则更新，不存在则插入，无空档期
     * 基于联合主键 (STCD, IDTM, STTDRCD) 匹配
     * @param quPojo 极值数据列表
     * @return 受影响行数
     */
    Integer upsertAll(@Param(value = "quPojo") List<ST_RVEVS_RPojo> quPojo);
}
