package swzzmodeserver.workserver.data.swzzmode;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import swzzmodeserver.workserver.pojo.swzzmode.ESSlpModelResultPojo;

import java.util.List;

@Mapper
public interface ESSlpModelResultData {

    /** 查某台风/类型下最新批次的 BATCH_ID（按入库时间倒序取第一条），无数据返回 null */
    String selectLatestBatchId(@Param("TYPHOON_CODE") String typhoonCode, @Param("TYPE") String type);

    List<ESSlpModelResultPojo> selectListByBatch(@Param("BATCH_ID") String batchId);

    Integer insertBatch(@Param("list") List<ESSlpModelResultPojo> list);

    /** 删除某台风/类型下除指定批次外的旧批次 */
    Integer deleteOldBatch(@Param("TYPHOON_CODE") String typhoonCode, @Param("TYPE") String type,
                           @Param("BATCH_ID") String batchId);
}
