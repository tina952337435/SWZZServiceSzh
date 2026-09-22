package swzzmodeserver.workserver.controller.swzzflood;

import org.apache.commons.lang3.time.StopWatch;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import swzzmodeserver.tools.*;
import swzzmodeserver.workserver.data.swzzflood.ST_AREASTATION_BData;
import swzzmodeserver.workserver.pojo.swzzflood.ST_AREASTATION_BPojo;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping("/SWZZ_FLOOD_ST_AREASTATION_B")
public class ST_AREASTATION_BController {
    @Autowired
    private ST_AREASTATION_BData data;

    @RequestMapping("/findResult")
    public ResultUtils findResult(@RequestBody ParamField bpPojo){
        StopWatch watch = new StopWatch();
        watch.start();
        String bid = "", paid = "", btype = "";
        List<String> stcdList = new ArrayList<>();
        if(CommonUtills.isEmpty(FieldIsValid.getColumnName(bpPojo, ParamField.class))){
            watch.stop();
            return new ResultUtils<>(null,"存在非法字符",false,-1,watch.getTime());
        }
        if(null != bpPojo.getStcd()){
            bid = bpPojo.getStcd();
            stcdList = Arrays.asList(bpPojo.getStcd().split(","));
        }
        if(null != bpPojo.getPattem()){ paid = bpPojo.getPattem(); }
        if(null != bpPojo.getKwtxt()){ btype = bpPojo.getKwtxt(); }
        List<ST_AREASTATION_BPojo> list = data.selectList(bid, stcdList, paid, btype);
        watch.stop();
        if(list.size() > 0){
            return new ResultUtils<>(list, "操作成功",true, list.size(),watch.getTime());
        }else{
            return new ResultUtils<>(list, "操作成功",false, list.size(),watch.getTime());
        }
    }

    @RequestMapping("/add")
    public ResultUtils add(@RequestBody ST_AREASTATION_BPojo bpPojo){
        StopWatch watch = new StopWatch();
        watch.start();
        if(CommonUtills.isEmpty(FieldIsValid.getColumnName(bpPojo, ST_AREASTATION_BPojo.class))){
            watch.stop();
            return new ResultUtils<>(null,"存在非法字符",false,-1,watch.getTime());
        }
        Integer num = data.insertOne(bpPojo);
        watch.stop();
        if(num > 0){
            return new ResultUtils<>(num, "操作成功",true, num,watch.getTime());
        }else{
            return new ResultUtils<>(num, "操作成功",false, num,watch.getTime());
        }
    }

    @RequestMapping("/modify")
    public ResultUtils modify(@RequestBody ST_AREASTATION_BPojo bpPojo){
        StopWatch watch = new StopWatch();
        watch.start();
        if(CommonUtills.isEmpty(FieldIsValid.getColumnName(bpPojo, ST_AREASTATION_BPojo.class))){
            watch.stop();
            return new ResultUtils<>(null,"存在非法字符",false,-1,watch.getTime());
        }
        Integer num = data.updateOne(bpPojo);
        watch.stop();
        if(num > 0){
            return new ResultUtils<>(num, "操作成功",true, num,watch.getTime());
        }else{
            return new ResultUtils<>(num, "操作成功",false, num,watch.getTime());
        }
    }

    @RequestMapping("/remove")
    public ResultUtils remove(@RequestBody ParamField bpPojo){
        StopWatch watch = new StopWatch();
        watch.start();
        String bid = "";
        if(CommonUtills.isEmpty(FieldIsValid.getColumnName(bpPojo, ParamField.class))){
            watch.stop();
            return new ResultUtils<>(null,"存在非法字符",false,-1,watch.getTime());
        }
        if(null != bpPojo.getStcd()){ bid = bpPojo.getStcd(); }
        Integer num = data.deleteOne(bid);
        watch.stop();
        if(num > 0){
            return new ResultUtils<>(num, "操作成功",true, num,watch.getTime());
        }else{
            return new ResultUtils<>(num, "操作成功",false, num,watch.getTime());
        }
    }
}
