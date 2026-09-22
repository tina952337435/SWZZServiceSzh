package swzzmodeserver.workserver.data.zongzhan;

import org.apache.ibatis.annotations.Mapper;

import java.util.List;
import java.util.Map;

/**
 * 总站高汽库（SWYWSK schema）防汛响应视图数据访问层
 */
@Mapper
public interface ZongzhanYjxyData {

    /**
     * 市级当前防汛响应视图
     */
    List<Map<String, Object>> selectSJYJXYCurrent();

    /**
     * 区级当前防汛响应视图
     */
    List<Map<String, Object>> selectQJYJXYCurrent();
}
