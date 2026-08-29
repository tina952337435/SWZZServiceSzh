package swzzmodeserver.workserver.pojo.swzzrtsq;

import lombok.Data;
import org.springframework.stereotype.Component;

/**
 * 视频监控点（表在 SWZZ_RTSQ 库）
 */
@Component
@Data
public class MyvideoPojo {
    private String ID;
    private String NAME;
    private String CITYNAME;
    private String LGTD;
    private String LTTD;
    private String USERNAME;
    private String PWD;
    private String IP;
    private String STREAMTYPE;
    private String CHANNELS;
    private String FLAG;
    private String PORT;
    private String PID;
    private String PICSHOW;
    private String ORDERBYID;
    private String PTZIP;
    private String PTZPORT;
    private String PTZSHOW;
    private String SERIAL;   // 设备编码（GB28181，播放地址需要 serial+code）
}
