package swzzmodeserver.workserver.controller.swzzmode;

import org.apache.commons.lang3.time.StopWatch;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import swzzmodeserver.tools.CommonUtills;
import swzzmodeserver.tools.FieldIsValid;
import swzzmodeserver.tools.ParamField;
import swzzmodeserver.tools.ResultUtils;
import swzzmodeserver.workserver.data.swzzmode.ES_PUMP_BData;
import swzzmodeserver.workserver.data.swzzmode.ES_PUMP_RData;
import swzzmodeserver.workserver.data.swzzrtsq.RTSQST_GATE_RData;
import swzzmodeserver.workserver.pojo.swzzmode.ES_PUMP_BPojo;
import swzzmodeserver.workserver.pojo.swzzmode.ES_PUMP_LATESTDtoPojo;
import swzzmodeserver.workserver.pojo.swzzmode.ES_PUMP_RPojo;
import swzzmodeserver.workserver.pojo.swzzmode.ES_PUMP_STAVPojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_GATE_RPojo;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;

@RestController
@RequestMapping("/SWZZ_MODE_ES_PUMP_R")
public class ES_PUMP_RController {
    @Autowired
    private ES_PUMP_RData data;

    @Autowired
    private ES_PUMP_BData esPumpBData;

    @Autowired
    private RTSQST_GATE_RData rtsqStGateRData;

    @RequestMapping("/findResult")
    public ResultUtils findResult(@RequestBody ParamField bpPojo){
        StopWatch watch = new StopWatch();
        watch.start();
        String ID = null;
        String key = "",pageindex = "",pagesize = "10";
        List<String> type = new ArrayList<>();
        String stime = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date().getTime() - 24 * 60 * 60 * 1000),etime = "";
        if(CommonUtills.isEmpty(FieldIsValid.getColumnName(bpPojo,ParamField.class))){
            watch.stop();
            return new ResultUtils<>(null,"存在非法字符",false,-1,watch.getTime());
        }
        if(null != bpPojo.getStcd()){
            ID = bpPojo.getStcd();
        }
        if(null != bpPojo.getKwtxt()){
            key = bpPojo.getKwtxt();
        }
        if(null != bpPojo.getStartdate()){
            stime = bpPojo.getStartdate();
        }
        if(null != bpPojo.getEnddate()){
            etime = bpPojo.getEnddate();
        }
        if(null != bpPojo.getPattem()){
            type = Arrays.asList(bpPojo.getPattem().split(","));
        }
        if(null != bpPojo.getPageindex()){
            pageindex = bpPojo.getPageindex();
        }
        if(null != bpPojo.getPagesize()){
            pagesize = bpPojo.getPagesize();
        }
        Integer startindex = null;
        if(!"".equals(pageindex) && !"".equals(pagesize)){
            startindex = (Integer.parseInt(pageindex) - 1) * Integer.parseInt(pagesize);
        }
        List<ES_PUMP_RPojo> fxList = data.selectList(ID,stime,etime,startindex, Integer.valueOf(pagesize));
        Integer integer = data.selectCount(ID);
        Integer count = 1;
        if(null != pagesize && !"".equals(pagesize)){
            count = integer / Integer.parseInt(pagesize);
            if(integer % Integer.parseInt(pagesize) != 0){
                count += 1;
            }
        }
        watch.stop();
        if(!"".equals(pagesize) && !"".equals(pageindex)){
            if(fxList.size() > 0){
                return new ResultUtils<>(fxList, "操作成功",true,Integer.parseInt(pagesize) ,Integer.parseInt(pageindex),count,integer,fxList.size(),watch.getTime());
            }else {
                return new ResultUtils<>(fxList, "操作成功",false,Integer.parseInt(pagesize) ,Integer.parseInt(pageindex),count,integer,fxList.size(),watch.getTime());
            }
        }else {
            if(fxList.size() > 0){
                return new ResultUtils<>(fxList, "操作成功",true ,fxList.size(),watch.getTime());
            }else {
                return new ResultUtils<>(fxList, "操作成功",false,fxList.size(),watch.getTime());
            }
        }
    }
    @RequestMapping("/add")
    public ResultUtils add(@RequestBody ES_PUMP_RPojo bpPojo){
        StopWatch watch = new StopWatch();
        watch.start();
        if(CommonUtills.isEmpty(FieldIsValid.getColumnName(bpPojo,ES_PUMP_RPojo.class))){
            watch.stop();
            return new ResultUtils<>(null,"存在非法字符",false,-1,watch.getTime());
        }
        Integer num = data.insertOne(bpPojo);
        watch.stop();
        if(num > 0){
            return new ResultUtils<>(num, "操作成功",true, num,watch.getTime());
        }else {
            return new ResultUtils<>(num, "操作成功",false, num,watch.getTime());
        }
    }
    @RequestMapping("/modify")
    public ResultUtils modify(@RequestBody ES_PUMP_RPojo bpPojo){
        StopWatch watch = new StopWatch();
        watch.start();
        if(CommonUtills.isEmpty(FieldIsValid.getColumnName(bpPojo,ES_PUMP_RPojo.class))){
            watch.stop();
            return new ResultUtils<>(null,"存在非法字符",false,-1,watch.getTime());
        }
        Integer num = data.updateOne(bpPojo);
        watch.stop();
        if(num > 0){
            return new ResultUtils<>(num, "操作成功",true, num,watch.getTime());
        }else {
            return new ResultUtils<>(num, "操作成功",false, num,watch.getTime());
        }
    }
    @RequestMapping("/remove")
    public ResultUtils remove(@RequestBody ParamField bpPojo){
        StopWatch watch = new StopWatch();
        watch.start();
        String ID = null;
        if(CommonUtills.isEmpty(FieldIsValid.getColumnName(bpPojo,ParamField.class))){
            watch.stop();
            return new ResultUtils<>(null,"存在非法字符",false,-1,watch.getTime());
        }
        if(null != bpPojo.getStcd()){
            ID = bpPojo.getStcd();
        }
        Integer num = data.deleteOne(ID);
        watch.stop();
        if(num > 0){
            return new ResultUtils<>(num, "操作成功",true, num,watch.getTime());
        }else {
            return new ResultUtils<>(num, "操作成功",false, num,watch.getTime());
        }
    }

    /**
     * 按模型预报时间(RLSTM)联查ES_PUMP_B，求每个泵站的平均流量和最大流量
     * @param bpPojo startdate: 模型预报时间(RLSTM)
     * @return 站点编码、站名、经纬度、平均流量、最大流量
     */
    @RequestMapping("/findStAvByRlstm")
    public ResultUtils findStAvByRlstm(@RequestBody ParamField bpPojo){
        StopWatch watch = new StopWatch();
        watch.start();
        if(CommonUtills.isEmpty(FieldIsValid.getColumnName(bpPojo,ParamField.class))){
            watch.stop();
            return new ResultUtils<>(null,"存在非法字符",false,-1,watch.getTime());
        }
        String rlstm = "";
        if(null != bpPojo.getStartdate()){
            rlstm = bpPojo.getStartdate();
        }
        if("".equals(rlstm)){
            watch.stop();
            return new ResultUtils<>(null,"模型预报时间不能为空",false,0,watch.getTime());
        }
        List<ES_PUMP_STAVPojo> result = data.selectStAvByRlstm(rlstm);
        watch.stop();
        if(result != null && result.size() > 0){
            return new ResultUtils<>(result, "操作成功",true, result.size(), watch.getTime());
        }else {
            return new ResultUtils<>(result, "未查到数据",false, 0, watch.getTime());
        }
    }

    /**
     * 按模型计算时间(RLSTM)和站点(STCD)查询ES_PUMP_R数据
     * @param bpPojo startdate: 模型计算时间(RLSTM), stcd: 站点编码(可选)
     */
    @RequestMapping("/findByRlstmAndStcd")
    public ResultUtils findByRlstmAndStcd(@RequestBody ParamField bpPojo){
        StopWatch watch = new StopWatch();
        watch.start();
        if(CommonUtills.isEmpty(FieldIsValid.getColumnName(bpPojo,ParamField.class))){
            watch.stop();
            return new ResultUtils<>(null,"存在非法字符",false,-1,watch.getTime());
        }
        String rlstm = "";
        String stcd = "";
        if(null != bpPojo.getStartdate()){
            rlstm = bpPojo.getStartdate();
        }
        if(null != bpPojo.getStcd()){
            stcd = bpPojo.getStcd();
        }
        if("".equals(rlstm)){
            watch.stop();
            return new ResultUtils<>(null,"模型计算时间不能为空",false,0,watch.getTime());
        }
        List<ES_PUMP_RPojo> result = data.selectByRlstmAndStcd(rlstm, stcd);
        watch.stop();
        if(result != null && result.size() > 0){
            return new ResultUtils<>(result, "操作成功",true, result.size(), watch.getTime());
        }else {
            return new ResultUtils<>(result, "未查到数据",false, 0, watch.getTime());
        }
    }

    /**
     * 按站点查询最新起报的泵站预报流量（含实测对比）
     * 每个预报时间(TM)取起报时间(RLSTM)最新的一条
     * @param bpPojo stcd=站码(模型对应码ZHANID), startdate=开始时间, enddate=结束时间, hour=0查整点起报/其余查所有起报
     * @return 预报流量时序：TM预报时间、PMPQ预报流量、OMCN开机台数、RLSTM起报时间、GTQ实测流量、GTQTM实测时间、STNM站名
     */
    @RequestMapping("/findLatestPredictByStation")
    public ResultUtils findLatestPredictByStation(@RequestBody ParamField bpPojo){
        StopWatch watch = new StopWatch();
        watch.start();
        if(CommonUtills.isEmpty(FieldIsValid.getColumnName(bpPojo,ParamField.class))){
            watch.stop();
            return new ResultUtils<>(null,"存在非法字符",false,-1,watch.getTime());
        }
        String stcd = bpPojo.getStcd();
        String stime = bpPojo.getStartdate();
        String etime = bpPojo.getEnddate();
        if(stcd == null || stime == null || etime == null){
            watch.stop();
            return new ResultUtils<>(null,"参数不能为空",false,-1,watch.getTime());
        }
        // hour=0 查整点起报；不传/其他值查所有起报
        Integer hour = bpPojo.getHour();
        boolean wholeHour = (hour != null && hour == 0);
        List<ES_PUMP_RPojo> forecastList = data.selectListNew(stcd, stime, etime, wholeHour);
        if(forecastList == null || forecastList.size() == 0){
            watch.stop();
            return new ResultUtils<>(new ArrayList<>(), "未查到数据",false, 0, watch.getTime());
        }
        // 站名 + 真实站码（ES_PUMP_R.STCD 是模型对应码 ZHANID，经 ES_PUMP_B 转真实站码 ZSTCD）
        ES_PUMP_BPojo pumpB = esPumpBData.selectByZhanid(stcd);
        String stnm = pumpB != null ? pumpB.getSTNM() : null;
        String zstcd = pumpB != null ? pumpB.getZSTCD() : null;
        // 实测流量：ST_GATE_R 按站求和（EQPNO='2' 泵站），已按 TM 排序
        List<ST_GATE_RPojo> gateList = new ArrayList<>();
        if(zstcd != null && !"".equals(zstcd)){
            gateList = rtsqStGateRData.selectFlowSum(zstcd, stime, etime, "2");
            if(gateList == null){
                gateList = new ArrayList<>();
            }
        }
        // 预解析实测时间(毫秒)，供最近匹配用
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        long[] gateMillis = new long[gateList.size()];
        for(int i = 0; i < gateList.size(); i++){
            try {
                gateMillis[i] = gateList.get(i).getTM() == null ? Long.MIN_VALUE : sdf.parse(gateList.get(i).getTM()).getTime();
            } catch (Exception e) {
                gateMillis[i] = Long.MIN_VALUE;
            }
        }
        List<ES_PUMP_LATESTDtoPojo> list = new ArrayList<>();
        for(ES_PUMP_RPojo f : forecastList){
            ES_PUMP_LATESTDtoPojo dto = new ES_PUMP_LATESTDtoPojo();
            dto.setTM(f.getTM());
            dto.setPMPQ(f.getPMPQ());
            dto.setOMCN(f.getOMCN());
            dto.setRLSTM(f.getRLSTM());
            dto.setSTNM(stnm);
            // 每个预报点取时间最近的实测快照：有整5分钟的就精确命中，没有就取最靠近的，并返回实测时间
            if(gateList.size() > 0 && f.getTM() != null){
                long ft;
                try {
                    ft = sdf.parse(f.getTM()).getTime();
                } catch (Exception e) {
                    ft = 0;
                }
                int bestIdx = -1;
                long bestDiff = Long.MAX_VALUE;
                for(int i = 0; i < gateMillis.length; i++){
                    if(gateMillis[i] == Long.MIN_VALUE) continue;
                    long diff = Math.abs(gateMillis[i] - ft);
                    if(diff < bestDiff){
                        bestDiff = diff;
                        bestIdx = i;
                    }
                }
                // 容差 ±10 分钟，超过则不匹配
                if(bestIdx >= 0 && bestDiff <= 10L * 60 * 1000){
                    dto.setGTQ(gateList.get(bestIdx).getGTQ());
                    dto.setGTQTM(gateList.get(bestIdx).getTM());
                }
            }
            list.add(dto);
        }
        watch.stop();
        if(list.size() > 0){
            return new ResultUtils<>(list, "操作成功",true, list.size(), watch.getTime());
        }else {
            return new ResultUtils<>(list, "操作成功",false, list.size(), watch.getTime());
        }
    }
}