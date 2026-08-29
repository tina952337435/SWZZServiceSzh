package swzzmodeserver.workserver.data.swzzmode;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import swzzmodeserver.workserver.pojo.swzzmode.ESSlpPlnlPojo;

import java.util.List;

@Mapper
public interface ESSlpPlnlData {

    List<ESSlpPlnlPojo> selectList(@Param("TYPHOON_CODE") String typhoonCode);

    List<ESSlpPlnlPojo> selectByTyphoon(@Param("TYPHOON_CODE") String typhoonCode, @Param("TYPE") String type);

    ESSlpPlnlPojo selectOne(@Param("ID") String ID);

    Integer insertOne(ESSlpPlnlPojo pojo);

    Integer updateOne(ESSlpPlnlPojo pojo);

    Integer deleteOne(@Param("ID") String ID);
}
