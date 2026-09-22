package swzzmodeserver.workserver.controller.swzzflood;

import swzzmodeserver.tools.ColumnName;
import swzzmodeserver.tools.ResultUtils;
import swzzmodeserver.tools.ParamField;
import swzzmodeserver.tools.FieldIsValid;
import swzzmodeserver.tools.CommonUtills;
import swzzmodeserver.workserver.data.swzzflood.ZHUANTI_TYPEData;
import swzzmodeserver.workserver.pojo.swzzflood.ZHUANTI_TYPEPojo;
import org.apache.commons.lang3.time.StopWatch;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;

@RestController("FloodZHUANTI_TYPEController")
@RequestMapping("/SWZZ_FLOOD_ZHUANTI_TYPE")
public class ZHUANTI_TYPEController {

    @Autowired
    private ZHUANTI_TYPEData data;

    @RequestMapping("/findResult")
    public ResultUtils selectList(@RequestBody ColumnName param) {
        StopWatch watch = new StopWatch();
        watch.start();
        String key = param.getKey();
        List<ZHUANTI_TYPEPojo> list = data.selectList(key);
        watch.stop();
        if (list.size() > 0) {
            return new ResultUtils<>(list, "操作成功", true, list.size(), watch.getTime());
        } else {
            return new ResultUtils<>(list, "操作成功", false, list.size(), watch.getTime());
        }
    }

    @RequestMapping("/findResultOne")
    public ResultUtils selectListOne(@RequestBody ColumnName param) {
        StopWatch watch = new StopWatch();
        watch.start();
        String fzid = param.getStcd();
        ZHUANTI_TYPEPojo list = data.selectOne(fzid);
        watch.stop();
        return new ResultUtils<>(list, "操作成功", false, 1, watch.getTime());
    }

    @RequestMapping("/add")
    public ResultUtils insertOne(@RequestBody ZHUANTI_TYPEPojo pojo) {
        StopWatch watch = new StopWatch();
        watch.start();
        Integer result = data.insertOne(pojo);
        watch.stop();
        if (result > 0) {
            return new ResultUtils<>(result, "操作成功", true, result, watch.getTime());
        } else {
            return new ResultUtils<>(result, "操作成功", false, result, watch.getTime());
        }
    }

    @RequestMapping("/modify")
    public ResultUtils upDateOne(@RequestBody ZHUANTI_TYPEPojo pojo) {
        StopWatch watch = new StopWatch();
        watch.start();
        Integer result = data.upDateOne(pojo);
        watch.stop();
        if (result > 0) {
            return new ResultUtils<>(result, "操作成功", true, result, watch.getTime());
        } else {
            return new ResultUtils<>(result, "操作成功", false, result, watch.getTime());
        }
    }

    @RequestMapping("/remove")
    public ResultUtils deleteOne(@RequestBody ZHUANTI_TYPEPojo pojo) {
        StopWatch watch = new StopWatch();
        watch.start();
        Integer result = data.deleteOne(pojo.getFZID());
        watch.stop();
        if (result > 0) {
            return new ResultUtils<>(result, "操作成功", true, result, watch.getTime());
        } else {
            return new ResultUtils<>(result, "操作成功", false, result, watch.getTime());
        }
    }

    @RequestMapping("/batchResult/{pattem}")
    public ResultUtils batchResult(@PathVariable("pattem") String pattem, @RequestBody List<ZHUANTI_TYPEPojo> bpPojo) {
        StopWatch watch = new StopWatch();
        watch.start();
        if (CommonUtills.isEmpty(FieldIsValid.getListColumnName(bpPojo, ZHUANTI_TYPEPojo.class))
                || !FieldIsValid.isValid(pattem)) {
            watch.stop();
            return new ResultUtils<>(null, "存在非法字符", false, -1, watch.getTime());
        }
        Integer num = 0;
        int count = 80;
        int number = bpPojo.size() / count;
        if (bpPojo.size() % count != 0) {
            number = number + 1;
        }
        List<ZHUANTI_TYPEPojo> list = new ArrayList<>();
        for (int i = 0; i < number; i++) {
            if (i == number - 1) {
                list = bpPojo.subList(count * i, bpPojo.size());
            } else {
                list = bpPojo.subList(count * i, count * (i + 1));
            }
            if ("true".equals(pattem)) {
                num += data.updateALL(list);
            } else {
                num += data.insertALL(list);
            }
        }
        watch.stop();
        if (num > 0) {
            return new ResultUtils<>(num, "操作成功", true, num, watch.getTime());
        } else {
            return new ResultUtils<>(num, "操作成功", false, num, watch.getTime());
        }
    }

    @RequestMapping("/batchRemove")
    public ResultUtils batchRemove(@RequestBody List<ParamField> bpPojo) {
        StopWatch watch = new StopWatch();
        watch.start();
        if (CommonUtills.isEmpty(FieldIsValid.getListColumnName(bpPojo, ParamField.class))) {
            watch.stop();
            return new ResultUtils<>(null, "存在非法字符", false, -1, watch.getTime());
        }
        Integer num = 0;
        int count = 80;
        int number = bpPojo.size() / count;
        if (bpPojo.size() % count != 0) {
            number = number + 1;
        }
        List<ParamField> list = new ArrayList<>();
        for (int i = 0; i < number; i++) {
            if (i == number - 1) {
                list = bpPojo.subList(count * i, bpPojo.size());
            } else {
                list = bpPojo.subList(count * i, count * (i + 1));
            }
            num += data.deleteALL(list);
        }
        watch.stop();
        if (num > 0) {
            return new ResultUtils<>(num, "操作成功", true, num, watch.getTime());
        } else {
            return new ResultUtils<>(num, "操作成功", false, num, watch.getTime());
        }
    }
}
