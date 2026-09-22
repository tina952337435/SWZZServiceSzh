package swzzmodeserver.workserver.controller.swzzflood;

import swzzmodeserver.tools.ColumnName;
import swzzmodeserver.tools.ResultUtils;
import swzzmodeserver.workserver.data.swzzflood.Flood_ST_STBPRP_BData;
import swzzmodeserver.workserver.data.swzzflood.ST_AREASTATION_BData;
import swzzmodeserver.workserver.data.swzzflood.ST_PPTN_RData;
import swzzmodeserver.workserver.data.swzzflood.ST_RAINSTORMFREQUENCY_RData;
import swzzmodeserver.workserver.data.swzzmode.ES_MODELGUANLIANData;
import swzzmodeserver.workserver.data.swzzflood.Flood_ST_RIVER_RData;
import swzzmodeserver.workserver.data.swzzwater.ST_GATE_RData;
import swzzmodeserver.workserver.pojo.swzzflood.Flood_ST_STBPRP_BDto;
import swzzmodeserver.workserver.pojo.swzzflood.ST_AREASTATION_BPojo;
import swzzmodeserver.workserver.pojo.swzzflood.ST_PPTN_RPojo;
import swzzmodeserver.workserver.pojo.swzzflood.ST_RAINSTORMFREQUENCY_RPojo;
import swzzmodeserver.workserver.pojo.swzzflood.ST_RAINSTORMFREQUENCYWaterParam;
import swzzmodeserver.workserver.pojo.swzzflood.ST_RAINSTORMFREQUENCYWaterRiverParam;
import swzzmodeserver.workserver.pojo.swzzmode.ES_MODELGUANLIANPojo;
import swzzmodeserver.workserver.pojo.swzzflood.Flood_ST_RIVER_RPojo;
import swzzmodeserver.workserver.pojo.swzzwater.ST_GATE_RPojo;
import org.apache.commons.lang3.time.StopWatch;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;

@RestController("FloodST_RAINSTORMFREQUENCY_RController")
@RequestMapping("/SWZZ_FLOOD_ST_RAINSTORMFREQUENCY_R")
public class ST_RAINSTORMFREQUENCY_RController {

    @Autowired
    private ST_RAINSTORMFREQUENCY_RData data;
    @Autowired
    private ST_PPTN_RData stPptnRData;
    @Autowired
    private Flood_ST_RIVER_RData floodStRiverRData;
    @Autowired
    private ST_AREASTATION_BData stAreastationBData;
    @Autowired
    private ES_MODELGUANLIANData esModelGuanlianData;
    @Autowired
    private ST_GATE_RData stGateRData;
    @Autowired
    private Flood_ST_STBPRP_BData floodStStbprpBData;

    @RequestMapping("/findResult")
    public ResultUtils selectList(@RequestBody ColumnName param) {
        StopWatch watch = new StopWatch();
        watch.start();
        String stcd = "", stime = "", etime = "";

        if (param.getStcd() != null) {
            stcd = param.getStcd();
        }
        if (param.getStime() != null) {
            stime = param.getStime();
        }
        if (param.getEtime() != null) {
            etime = param.getEtime();
        }

        List<ST_RAINSTORMFREQUENCY_RPojo> list = data.selectList(stcd, stime, etime);
        watch.stop();
        if (list.size() > 0) {
            return new ResultUtils<>(list, "操作成功", true, list.size(), watch.getTime());
        } else {
            return new ResultUtils<>(list, "操作成功", false, list.size(), watch.getTime());
        }
    }

    @RequestMapping("/add")
    public ResultUtils insertOne(@RequestBody ST_RAINSTORMFREQUENCY_RPojo pojo) {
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
    public ResultUtils upDateOne(@RequestBody ST_RAINSTORMFREQUENCY_RPojo pojo) {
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
    public ResultUtils deleteOne(@RequestBody ColumnName param) {
        StopWatch watch = new StopWatch();
        watch.start();
        String stcd = "", bgTm = "", endTm = "";

        if (param.getStcd() != null) {
            stcd = param.getStcd();
        }
        if (param.getStime() != null) {
            bgTm = param.getStime();
        }
        if (param.getEtime() != null) {
            endTm = param.getEtime();
        }

        Integer result = data.deleteOne(stcd, bgTm, endTm);
        watch.stop();
        if (result > 0) {
            return new ResultUtils<>(result, "操作成功", true, result, watch.getTime());
        } else {
            return new ResultUtils<>(result, "操作成功", false, result, watch.getTime());
        }
    }

    /**
     * 暴雨频率-内河水位/雨量对照：单站（AID空）或区域（AID非空）两种口径
     */
    @RequestMapping("/WaterRiverSel")
    public ResultUtils waterRiverSel(@RequestBody ST_RAINSTORMFREQUENCYWaterRiverParam param) {
        StopWatch watch = new StopWatch();
        watch.start();
        try {
            if (param.getSTCD() == null || param.getSTCD().isEmpty()) {
                watch.stop();
                return new ResultUtils<>(null, "操作失败,STCD参数不能为空", false, -1, watch.getTime());
            }
            String stcd = param.getSTCD();
            String stime = param.getSTIME();
            String etime = param.getETIME();
            String aid = param.getAID();

            // 河道水位（多查1小时算涨幅，过滤整点）
            String etimeSw = addHours(etime, 1);
            List<String> stcdList = Arrays.asList(stcd.split(","));
            List<Flood_ST_RIVER_RPojo> listSW = floodStRiverRData.selectListByTime(stcdList, stime, etimeSw);
            if (listSW == null) listSW = new ArrayList<>();
            listSW.removeIf(u -> u == null || !isHour(u.getTM()));

            List<ST_PPTN_RPojo> listR;
            List<ST_AREASTATION_BPojo> listSTAB = new ArrayList<>();
            List<ST_GATE_RPojo> listGate = new ArrayList<>();
            if (aid == null || aid.isEmpty()) {
                // 单站暴雨
                listR = stPptnRData.selectList(stime, etime, Arrays.asList(stcd));
            } else {
                // 区域：模型关联 → 闸门 + 区域站点 → 雨量
                List<ES_MODELGUANLIANPojo> listGuan = esModelGuanlianData.selectList(null, "ASLP", null, null);
                List<String> gcstcdAgg = new ArrayList<>();
                if (listGuan != null) {
                    for (ES_MODELGUANLIANPojo g : listGuan) {
                        if (g != null && "ASLP".equals(g.getTYPE()) && aid.equals(g.getSTCD())
                                && g.getMKEYID() != null) {
                            gcstcdAgg.add(g.getMKEYID());
                        }
                    }
                }
                listGate = stGateRData.selectList(stime, etime, gcstcdAgg);
                if (listGate == null) listGate = new ArrayList<>();
                listGate.removeIf(g -> g == null || !isHour(g.getTM()));

                listSTAB = stAreastationBData.selectList(null, null, aid, null);
                if (listSTAB == null) listSTAB = new ArrayList<>();
                List<String> stcdAgg = new ArrayList<>();
                for (ST_AREASTATION_BPojo s : listSTAB) {
                    if (s.getSTCD() != null) stcdAgg.add(s.getSTCD());
                }
                listR = stPptnRData.selectList(stime, etime, stcdAgg);
            }
            if (listR == null) listR = new ArrayList<>();

            List<ST_RAINSTORMFREQUENCYWaterParam> userData = new ArrayList<>();
            for (int num = 0; num < listSW.size(); num++) {
                Flood_ST_RIVER_RPojo u = listSW.get(num);
                ST_RAINSTORMFREQUENCYWaterParam dto = new ST_RAINSTORMFREQUENCYWaterParam();
                dto.setSTCD(stcd);
                dto.setTM(u.getTM());
                dto.setUPZ(u.getZ());
                if (num != listSW.size() - 1) {
                    dto.setUPZCHA(round2(listSW.get(num + 1).getZ() - u.getZ()));
                }
                if (aid == null || aid.isEmpty()) {
                    // 单站：该站该时刻雨量
                    for (ST_PPTN_RPojo r : listR) {
                        if (stcd.equals(r.getSTCD()) && u.getTM().equals(r.getTM())) {
                            dto.setDRP(r.getDRP());
                            break;
                        }
                    }
                } else {
                    // 区域：分区平均雨量（sum AREARATIO * DRP）
                    double hourDrp = 0;
                    for (ST_PPTN_RPojo sta : listR) {
                        if (!u.getTM().equals(sta.getTM())) continue;
                        for (ST_AREASTATION_BPojo stab : listSTAB) {
                            if (sta.getSTCD().equals(stab.getSTCD())) {
                                hourDrp += stab.getAREARATIO() * sta.getDRP();
                                break;
                            }
                        }
                    }
                    dto.setDRP(round1(hourDrp));
                    int kongshu = 0;
                    for (ST_GATE_RPojo g : listGate) {
                        if (!u.getTM().equals(g.getTM())) continue;
                        if ("闸坝开度".equals(g.getEQPTP()) && g.getGTQ() != null && g.getGTQ() > 0.002) kongshu++;
                        if ("泵站状态".equals(g.getEQPTP()) && g.getGTQ() != null && g.getGTQ() > 0) kongshu++;
                    }
                    dto.setKONGSHU(kongshu);
                }
                userData.add(dto);
            }
            userData.removeIf(p -> p.getTM() == null
                    || (stime != null && p.getTM().compareTo(stime) < 0)
                    || (etime != null && p.getTM().compareTo(etime) > 0));

            watch.stop();
            return new ResultUtils<>(userData, "操作成功", true, userData.size(), watch.getTime());
        } catch (Exception e) {
            watch.stop();
            return new ResultUtils<>(null, "操作失败：" + e.getMessage(), false, -1, watch.getTime());
        }
    }

    private String addHours(String time, int hours) {
        if (time == null) return null;
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            Calendar cal = Calendar.getInstance();
            cal.setTime(sdf.parse(time));
            cal.add(Calendar.HOUR_OF_DAY, hours);
            return sdf.format(cal.getTime());
        } catch (Exception e) {
            return time;
        }
    }

    private boolean isHour(String tm) {
        if (tm == null || tm.length() < 16) return false;
        return "00".equals(tm.substring(14, 16));
    }

    private double round2(double v) {
        return Math.round(v * 100) / 100.0;
    }

    private double round1(double v) {
        return Math.round(v * 10) / 10.0;
    }
}