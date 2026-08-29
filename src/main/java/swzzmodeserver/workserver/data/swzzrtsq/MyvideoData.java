package swzzmodeserver.workserver.data.swzzrtsq;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import swzzmodeserver.workserver.pojo.swzzrtsq.MyvideoPojo;

import java.util.List;

@Mapper
public interface MyvideoData {

    List<MyvideoPojo> selectList(@Param(value = "key") String key,
            @Param(value = "picshow") String picshow,
            @Param(value = "stcd") String stcd,
            @Param(value = "startindex") Integer startindex,
            @Param(value = "pagesize") Integer pagesize);

    Integer selectCount(@Param(value = "key") String key, @Param(value = "picshow") String picshow);

    Integer insertOne(MyvideoPojo pojo);

    Integer updateOne(MyvideoPojo pojo);

    Integer deleteOne(@Param(value = "ID") String ID);
}
