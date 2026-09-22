package swzzmodeserver.workserver.data.share;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import swzzmodeserver.workserver.pojo.share.ShareST_WAS_RPojo;

import java.util.List;

@Mapper
public interface ShareST_WAS_RData {

    /**
     * 查询共享库堰闸水情表（水位/流量共用，转换时按需取 UPZ/TGTQ）
     */
    List<ShareST_WAS_RPojo> selectShare(@Param(value = "stcdList") List<String> stcdList,
                                        @Param(value = "stime") String stime,
                                        @Param(value = "etime") String etime);

}
