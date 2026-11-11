package swzzmodeserver.workserver.data.wds;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import swzzmodeserver.workserver.pojo.wds.WdsStatPojo;

import java.util.List;

/**
 * wds 库小时统计表 (wds.hourdb) 数据访问层
 */
@Mapper
public interface HourdbData {

    /**
     * 按设备码 + 时间区间查询小时统计数据
     * @param senidList 遥测设备码列表
     * @param stime     开始时间 yyyy-MM-dd HH:mm:ss
     * @param etime     结束时间 yyyy-MM-dd HH:mm:ss
     */
    List<WdsStatPojo> selectList(@Param("senidList") List<String> senidList,
                                 @Param("stime") String stime,
                                 @Param("etime") String etime);
}
