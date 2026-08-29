package swzzmodeserver.workserver.controller.swzzrtsq;

import org.apache.commons.lang3.time.StopWatch;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import swzzmodeserver.tools.CommonUtills;
import swzzmodeserver.tools.FieldIsValid;
import swzzmodeserver.tools.ParamField;
import swzzmodeserver.tools.ResultUtils;
import swzzmodeserver.workserver.data.swzzrtsq.MyvideoData;
import swzzmodeserver.workserver.pojo.swzzrtsq.MyvideoPojo;

import java.util.List;

@RestController
@RequestMapping("/SWZZ_RTSQ_myvideo")
public class MyvideoController {
    @Autowired
    private MyvideoData data;

    /**
     * 查询视频监控点列表（表在 SWZZ_RTSQ 库）
     * kwtxt=名称关键字，pattem=视频分类(102内网等)，pageindex/pagesize 分页
     */
    @RequestMapping("/findResult")
    public ResultUtils findResult(@RequestBody ParamField param) {
        StopWatch watch = new StopWatch();
        watch.start();
        String key = "", picshow = "", pageindex = "", pagesize = "100", stcd = "";
        ParamField params = FieldIsValid.getColumnName(param, ParamField.class);
        if (CommonUtills.isEmpty(params)) {
            watch.stop();
            return new ResultUtils<>(null, "存在非法字符", false, -1, watch.getTime());
        }
        if (null != param.getKwtxt()) {
            key = param.getKwtxt();
        }
        if (null != param.getPattem()) {
            picshow = param.getPattem();
        }
        if (null != param.getPageindex()) {
            pageindex = param.getPageindex();
        }
        if (null != param.getPagesize()) {
            pagesize = param.getPagesize();
        }
        if (null != param.getStcd()) {
            stcd = param.getStcd();
        }
        Integer startindex = null;
        if (!"".equals(pageindex) && !"".equals(pagesize)) {
            startindex = (Integer.parseInt(pageindex) - 1) * Integer.parseInt(pagesize);
        }
        List<MyvideoPojo> list = data.selectList(key, picshow, stcd, startindex, Integer.valueOf(pagesize));
        Integer total = data.selectCount(key, picshow);
        watch.stop();
        if (list.size() > 0) {
            return new ResultUtils<>(list, "操作成功", true, list.size(), watch.getTime());
        } else {
            return new ResultUtils<>(list, "操作成功", false, list.size(), watch.getTime());
        }
    }

    @RequestMapping("/add")
    public ResultUtils add(@RequestBody MyvideoPojo pojo) {
        StopWatch watch = new StopWatch();
        watch.start();
        MyvideoPojo params = FieldIsValid.getColumnName(pojo, MyvideoPojo.class);
        if (CommonUtills.isEmpty(params)) {
            watch.stop();
            return new ResultUtils<>(null, "存在非法字符", false, -1, watch.getTime());
        }
        Integer num = data.insertOne(pojo);
        watch.stop();
        return new ResultUtils<>(num, "操作成功", num > 0, num, watch.getTime());
    }

    @RequestMapping("/modify")
    public ResultUtils modify(@RequestBody MyvideoPojo pojo) {
        StopWatch watch = new StopWatch();
        watch.start();
        MyvideoPojo params = FieldIsValid.getColumnName(pojo, MyvideoPojo.class);
        if (CommonUtills.isEmpty(params)) {
            watch.stop();
            return new ResultUtils<>(null, "存在非法字符", false, -1, watch.getTime());
        }
        Integer num = data.updateOne(pojo);
        watch.stop();
        return new ResultUtils<>(num, "操作成功", num > 0, num, watch.getTime());
    }

    @RequestMapping("/remove")
    public ResultUtils remove(@RequestBody ParamField param) {
        StopWatch watch = new StopWatch();
        watch.start();
        ParamField params = FieldIsValid.getColumnName(param, ParamField.class);
        if (CommonUtills.isEmpty(params)) {
            watch.stop();
            return new ResultUtils<>(null, "存在非法字符", false, -1, watch.getTime());
        }
        Integer num = data.deleteOne(param.getStcd());
        watch.stop();
        return new ResultUtils<>(num, "操作成功", num > 0, num, watch.getTime());
    }
}
