package swzzmodeserver.workserver.data.swzzmode;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import swzzmodeserver.workserver.pojo.swzzmode.ESSlpModelProcessPojo;

import java.util.List;

@Mapper
public interface ESSlpModelProcessData {

    List<ESSlpModelProcessPojo> selectListByBatch(@Param("BATCH_ID") String batchId);

    Integer insertBatch(@Param("list") List<ESSlpModelProcessPojo> list);

    /** 删除某台风/类型下除指定批次外的旧批次 */
    Integer deleteOldBatch(@Param("TYPHOON_CODE") String typhoonCode, @Param("TYPE") String type,
                           @Param("BATCH_ID") String batchId);
}
