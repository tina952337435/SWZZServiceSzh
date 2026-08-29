package swzzmodeserver.workserver.controller.video;

import com.alibaba.fastjson.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import swzzmodeserver.tools.ResultUtils;
import swzzmodeserver.tools.apihelper;

import java.util.HashMap;
import java.util.Map;

/**
 * 视频监控对接（LiveGBS 国标 GB28181 流媒体平台）
 * 平台取流接口：POST /api/v1/stream/start，body {serial, code, channel}
 * 免鉴权，channel 必须为数字类型（传字符串平台会报 unmarshal 错误）
 */
@RestController
@RequestMapping("/video")
public class VideoMonitorController {

    /** 视频平台地址（仅部署服务器的内网可访问） */
    @Value("${http.urlPath.videoApi}")
    private String videoApi;

    /** 视频播放代理前缀（前端通过 Nginx 访问视频，留空则原样返回平台地址） */
    @Value("${http.urlPath.videoProxyPrefix:}")
    private String videoProxyPrefix;

    /**
     * 获取实时视频播放地址
     *
     * @param serial  设备编码（20位，如 34020000002000000002）
     * @param code    通道编码（20位，如 31010415581314000177）
     * @param channel 通道号，默认 1
     */
    @GetMapping("/getPlayUrl")
    public ResultUtils getPlayUrl(@RequestParam String serial,
                                  @RequestParam String code,
                                  @RequestParam(defaultValue = "1") int channel) {
        long start = System.currentTimeMillis();

        // 组装取流请求体（channel 必须是数字，不能是字符串）
        String body = "{\"serial\":\"" + serial + "\",\"code\":\"" + code + "\",\"channel\":" + channel + "}";

        HashMap<String, Object> header = new HashMap<>();
        header.put("Content-Type", "application/json");

        try {
            // 调平台取流接口（https 自签证书，忽略校验）
            String resp = apihelper.apiposthttps(videoApi + "/api/v1/stream/start", body, header);
            if (resp == null || resp.trim().isEmpty()) {
                return new ResultUtils<>(null, "视频平台无响应", false, 0, System.currentTimeMillis() - start);
            }
            JSONObject json = JSONObject.parseObject(resp);

            // 平台返回里没有 FLV/HLS 说明取流失败（编码错误、设备离线等）
            if (json.getString("FLV") == null && json.getString("HLS") == null) {
                return new ResultUtils<>(resp, "取流失败：" + resp, false, 0, System.currentTimeMillis() - start);
            }

            // 浏览器播放用 FLV（经 Nginx 代理）；HLS 是 on-demand，流没起来时返回 404，仅作兜底
            String flv = rewrite(json.getString("FLV"));
            String wsFlv = rewrite(json.getString("WS_FLV"));
            String hls = rewrite(json.getString("HLS"));

            // SnapURL 是相对路径，补全并改写为代理地址
            String snap = json.getString("SnapURL");
            if (snap != null && snap.startsWith("/")) {
                snap = rewrite(snap);
            }

            Map<String, Object> result = new HashMap<>();
            result.put("recommended", flv);             // 推荐：http-flv，前端用 flv.js 播放
            result.put("flv", flv);
            result.put("wsFlv", wsFlv);
            result.put("hls", hls);
            result.put("rtmp", json.getString("RTMP"));     // 浏览器不能直接播，仅供拉流/录播用
            result.put("webRtc", json.getString("WEBRTC")); // WebRTC，需专门 SDK
            result.put("snapUrl", snap);
            result.put("channelName", json.getString("ChannelName"));
            result.put("streamId", json.getString("StreamID"));

            return new ResultUtils<>(result, "操作成功", true, 1, System.currentTimeMillis() - start);
        } catch (Exception e) {
            e.printStackTrace();
            return new ResultUtils<>(null, "获取视频播放地址失败：" + e.getMessage(), false, 0,
                    System.currentTimeMillis() - start);
        }
    }

    /**
     * 获取录像回放播放地址
     *
     * @param serial    设备编码（20位）
     * @param code      通道编码（20位）
     * @param starttime 回放开始时间（格式 yyyy-MM-dd HH:mm:ss，按平台约定）
     * @param endtime   回放结束时间
     */
    @GetMapping("/getPlaybackUrl")
    public ResultUtils getPlaybackUrl(@RequestParam String serial,
                                      @RequestParam String code,
                                      @RequestParam String starttime,
                                      @RequestParam String endtime) {
        long start = System.currentTimeMillis();

        // 回放接口 body 不含 channel，字段与平台 play.html 一致
        String body = "{\"serial\":\"" + serial + "\",\"code\":\"" + code
                + "\",\"starttime\":\"" + starttime + "\",\"endtime\":\"" + endtime + "\"}";

        HashMap<String, Object> header = new HashMap<>();
        header.put("Content-Type", "application/json");

        try {
            String resp = apihelper.apiposthttps(videoApi + "/api/v1/playback/start", body, header);
            if (resp == null || resp.trim().isEmpty()) {
                return new ResultUtils<>(null, "视频平台无响应", false, 0, System.currentTimeMillis() - start);
            }
            JSONObject json = JSONObject.parseObject(resp);

            // 回放返回 HLS 为主，没有 HLS/FLV 说明取流失败
            if (json.getString("HLS") == null && json.getString("FLV") == null) {
                return new ResultUtils<>(resp, "回放取流失败：" + resp, false, 0, System.currentTimeMillis() - start);
            }

            String snap = json.getString("SnapURL");
            if (snap != null && snap.startsWith("/")) {
                snap = rewrite(snap);
            }

            Map<String, Object> result = new HashMap<>();
            result.put("recommended", rewrite(json.getString("HLS"))); // 回放用 HLS（可 seek/拖进度）
            result.put("hls", rewrite(json.getString("HLS")));
            result.put("flv", rewrite(json.getString("FLV")));
            result.put("wsFlv", rewrite(json.getString("WS_FLV")));
            result.put("snapUrl", snap);
            result.put("channelName", json.getString("ChannelName"));
            result.put("streamId", json.getString("StreamID"));

            return new ResultUtils<>(result, "操作成功", true, 1, System.currentTimeMillis() - start);
        } catch (Exception e) {
            e.printStackTrace();
            return new ResultUtils<>(null, "获取回放地址失败：" + e.getMessage(), false, 0,
                    System.currentTimeMillis() - start);
        }
    }

    /**
     * 把平台返回的地址改写成前端可访问的代理地址。
     * 例：https://10.91.7.240:10002/sms/xxx  ->  http://网关/videoProxy/sms/xxx
     * 未配置代理前缀时原样返回。
     */
    private String rewrite(String platformUrl) {
        if (platformUrl == null || platformUrl.isEmpty()
                || videoProxyPrefix == null || videoProxyPrefix.isEmpty()) {
            return platformUrl;
        }
        // 相对路径（如 SnapURL 的 /sms/...）直接拼代理前缀
        if (platformUrl.startsWith("/")) {
            return trimSlash(videoProxyPrefix) + platformUrl;
        }
        // 绝对地址：剥掉 scheme://host:port，只保留 path 拼到代理前缀后
        int schemeIdx = platformUrl.indexOf("://");
        if (schemeIdx < 0) {
            return platformUrl;
        }
        int pathIdx = platformUrl.indexOf('/', schemeIdx + 3);
        if (pathIdx < 0) {
            return platformUrl;
        }
        return trimSlash(videoProxyPrefix) + platformUrl.substring(pathIdx);
    }

    private String trimSlash(String s) {
        return s.endsWith("/") ? s.substring(0, s.length() - 1) : s;
    }
}
