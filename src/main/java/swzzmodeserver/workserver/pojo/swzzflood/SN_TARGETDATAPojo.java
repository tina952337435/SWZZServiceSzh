package swzzmodeserver.workserver.pojo.swzzflood;

import lombok.Data;
import org.springframework.stereotype.Component;

@Component
@Data
public class SN_TARGETDATAPojo {
    private String SID;  // 编号
    private String FILENAME;  // 文件名称
    private String PATHNAME;  // 所属分类
    private String OWEN;  // 上报人员
    private Double FILESIZE;  // 文件大小
    private String TIME;  // TCD
    private String FILEPATH;  // 文件路径
}
