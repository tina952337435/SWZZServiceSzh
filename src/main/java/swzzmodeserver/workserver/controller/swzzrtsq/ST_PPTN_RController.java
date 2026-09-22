package swzzmodeserver.workserver.controller.swzzrtsq;

import swzzmodeserver.workserver.data.swzzqxsj.Tz_watersheddataData;
import swzzmodeserver.workserver.data.swzzrtsq.*;
import swzzmodeserver.workserver.pojo.swzzqxsj.Tz_watersheddataPojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.*;
import swzzmodeserver.workserver.server.swzzrtsq.GetWaterViewNewServer;
import swzzmodeserver.workserver.server.swzzrtsq.ST_PPTN_RServer;
import swzzmodeserver.workserver.server.swzzrtsq.TongbuServer;
import swzzmodeserver.tools.*;
import swzzmodeserver.tools.RainfallAnalyzer.EventRainResult;
import swzzmodeserver.workserver.data.swzzflood.ST_RAINSTORMFREQUENCY_RData;
import swzzmodeserver.workserver.pojo.swzzflood.ST_RAINSTORMFREQUENCY_RPojo;

import com.alibaba.fastjson.JSONObject;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.time.StopWatch;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

import java.io.File;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

import static java.util.stream.Collectors.toList;

// 【修改点】在 @RestController 中指定唯一名称
@RestController("RtsqST_PPTN_RController")
@RequestMapping("/SWZZ_RTSQ_ST_PPTN_R")
public class ST_PPTN_RController {
    @Autowired
    private RTSQST_PPTN_RData data;
    @Autowired
    private ST_STBPRP_B_QUData quData;
    @Autowired
    private ST_STBPRP_B_TREEData treeData;
    @Autowired
    private RTSQST_STBPRP_BData stbprpBData;
    @Autowired
    private ST_PPTN_RServer pptnServer;

    @Autowired
    private ST_STBPRP_B_STTPData sttpData;

    @Autowired
    private GetWaterViewNewServer viewNewServer;

    @Autowired
    private Tz_watersheddataData tzWatersheddataData;

    @Autowired
    private GetWaterViewNewServer server;

    @Autowired
    private ST_RAINSTORMFREQUENCY_RData stormData;

    @Autowired
    private TongbuServer tongbuServer;

    @Autowired
    private CommonUtills commonUtills;

    // 文件存储路径
    @Value("${file.path.templatefilepath}")
    private String templatefilepath;

    @RequestMapping("/selectListIsDay")
    public ResultUtils selectListIsDay(@RequestBody ColumnName param) {
        StopWatch watch = new StopWatch();
        watch.start();
        Date date = new Date(new Date().getTime() - 24 * 60 * 60 * 1000);
        String stcd = "", stime = DateUtil.dateFormat(date, "yyyy-MM-dd HH:mm:ss"), etime = "", PID = "", ADMAUTH = "",
                STNM = "";
        if (null != param.getPid()) {
            PID = param.getPid();
        }
        if (null != param.getStcd()) {
            stcd = param.getStcd();
        }
        if (null != param.getStime()) {
            stime = param.getStime();
        }
        if (null != param.getEtime()) {
            etime = param.getEtime();
        }
        if (null != param.getKey()) {
            STNM = param.getKey();
        }
        if (null != param.getDatasource()) {
            ADMAUTH = param.getDatasource();
        }
        // 查询配置的站码
        List<ST_STBPRP_B_QUPojo> quList = quData.selectList("", STNM, null, PID, ADMAUTH);
        List<String> stcdList = new ArrayList<>();
        if (null != quList && quList.size() > 0) {
            for (ST_STBPRP_B_QUPojo quPojo : quList) {
                if (null != quPojo.getSTCD()) {
                    stcdList.add(quPojo.getSTCD());
                }
            }
        }
        // 查询累计降雨
        List<ST_PPTN_RPojo> sprlist = data.selectListIsDay(stcdList, stime, etime);
        // 查询基础站码信息
        List<ST_STBPRP_BPojo> stStbprpBPList = stbprpBData.selectList(stcdList, null);
        List<ST_PPTN_RPojo> mList = new ArrayList<>();
        if (stcdList.size() > 0) {
            for (String item : stcdList) {
                List<ST_STBPRP_BPojo> collect = stStbprpBPList.stream().filter(i -> i.getSTCD().equals(item))
                        .collect(toList());
                if (collect.size() > 0) {
                    ST_PPTN_RPojo model = new ST_PPTN_RPojo();

                    ST_STBPRP_BPojo stbprpBPojo = collect.get(0);
                    model.setSTCD(item);
                    model.setSTNM(stbprpBPojo.getSTNM());
                    if (null != stbprpBPojo.getADMAUTH()) {
                        model.setADMAUTH(stbprpBPojo.getADMAUTH());
                    }
                    if (null != stbprpBPojo.getADDVNM()) {
                        model.setADDVNM(stbprpBPojo.getADDVNM());
                    }
                    if (null != stbprpBPojo.getRVNM()) {
                        model.setRVNM(stbprpBPojo.getRVNM());
                    }
                    if (null != stbprpBPojo.getBSNM()) {
                        model.setBSNM(stbprpBPojo.getBSNM());
                    }
                    if (null != stbprpBPojo.getLGTD()) {
                        model.setLGTD(stbprpBPojo.getLGTD());
                    }
                    if (null != stbprpBPojo.getLTTD()) {
                        model.setLTTD(stbprpBPojo.getLTTD());
                    }
                    model.setMTYPE(stbprpBPojo.getMTYPE());
                    List<ST_PPTN_RPojo> drpList = sprlist.stream().filter(i -> i.getSTCD().equals(item))
                            .collect(toList());
                    if (drpList.size() > 0) {
                        model.setDRP(Double.parseDouble(String.format("%.1f", drpList.get(0).getDRP())));
                    }
                    mList.add(model);
                }
            }
        }
        if (null != mList && mList.size() > 0) {
            mList.sort((a, b) -> {
                if (a.getDRP() != null && b.getDRP() != null) {
                    return (int) (b.getDRP() * 1000 - a.getDRP() * 1000);
                }
                return -1;
            });
        }
        watch.stop();
        if (mList.size() > 0) {
            return new ResultUtils<>(mList, "操作成功", true, mList.size(), watch.getTime());
        } else {
            return new ResultUtils<>(mList, "操作成功", false, mList.size(), watch.getTime());
        }
    }

    @RequestMapping("/selectListByDay")
    public ResultUtils selectList(@RequestBody ColumnName param) {
        StopWatch watch = new StopWatch();
        watch.start();

        Date date = new Date(new Date().getTime() - 24 * 60 * 60 * 1000);
        String stime = DateUtil.dateFormat(date, "yyyy-MM-dd 08:00:00"), etime = "", PID = "";

        if (null != param.getPid()) {
            PID = param.getPid();
        }
        if (null != param.getStime()) {
            stime = param.getStime();
        }
        if (null != param.getEtime()) {
            etime = param.getEtime();
        }
        String mtype = "";
        if (!CommonUtills.isEmpty(param.getDatasource())) {
            mtype = param.getDatasource();
        }
        List<ST_STBPRP_B_QUPojo> quList = quData.selectList("", "", null, PID, null);

        // 查询配置的站码
        List<String> stcdList = new ArrayList<>();
        if (null != quList && quList.size() > 0) {
            for (ST_STBPRP_B_QUPojo quPojo : quList) {
                if (null != quPojo.getSTCD()) {
                    stcdList.add(quPojo.getSTCD());
                }
            }
        }

        List<ST_PPTN_RPojo> pptnList = pptnServer.selectListByDay(stcdList, stime, etime, mtype);

        List<ST_STBPRP_B_QUDto> quDtoList = new ArrayList<>();
        if (null != quList) {
            for (ST_STBPRP_B_QUPojo quPojo : quList) {
                ST_STBPRP_B_QUDto quDto = new ST_STBPRP_B_QUDto();
                BeanUtils.copyProperties(quPojo, quDto);
                List<ST_PPTN_RPojo> collect = pptnList.stream().filter(i -> i.getSTCD().equals(quDto.getSTCD()))
                        .collect(toList());
                quDto.setPptnList(collect);
                quDtoList.add(quDto);
            }
        }

        watch.stop();
        if (quDtoList.size() > 0) {
            return new ResultUtils<>(quDtoList, "操作成功", true, quDtoList.size(), watch.getTime());
        } else {
            return new ResultUtils<>(quDtoList, "操作成功", false, quDtoList.size(), watch.getTime());
        }
    }

    @RequestMapping("/selectListByHouseMax")
    public ResultUtils selectListByHouseMax(@RequestBody ColumnName param) {
        StopWatch watch = new StopWatch();
        watch.start();
        Date date = new Date(new Date().getTime() - 24 * 60 * 60 * 1000);
        String stcd = "", stime = DateUtil.dateFormat(date, "yyyy-MM-dd HH:mm:ss"), etime = "", PID = "";
        if (null != param.getPid()) {
            PID = param.getPid();
        }
        if (null != param.getStcd()) {
            stcd = param.getStcd();
        }
        if (null != param.getStime()) {
            stime = param.getStime();
        }
        if (null != param.getEtime()) {
            etime = param.getEtime();
        }
        String mtype = "";
        if (!CommonUtills.isEmpty(param.getDatasource())) {
            mtype = param.getDatasource();
        }
        List<ST_STBPRP_B_QUPojo> quList = quData.selectList("", "", null, PID, null);
        List<String> stcdList = new ArrayList<>();
        List<ST_STBPRP_B_QUDto> quDtoList = new ArrayList<>();
        if (null != quList && quList.size() > 0) {
            for (ST_STBPRP_B_QUPojo quPojo : quList) {
                if (null != quPojo.getSTCD()) {
                    stcdList.add(quPojo.getSTCD());
                }
            }
            List<ST_PPTN_RPojo> sprlist = data.selectListByHouse(stcdList, stime, etime, mtype);
            for (ST_STBPRP_B_QUPojo quPojo : quList) {
                ST_STBPRP_B_QUDto quDto = new ST_STBPRP_B_QUDto();
                BeanUtils.copyProperties(quPojo, quDto);
                List<ST_PPTN_RPojo> collect = sprlist.stream().filter(i -> i.getSTCD().equals(quDto.getSTCD()))
                        .collect(toList());
                if (collect.size() > 0) {
                    ST_PPTN_RPojo pptnRPojo = collect.get(0);
                    if (null != pptnRPojo.getDRP()) {
                        quDto.setDRP(pptnRPojo.getDRP());
                    }
                }
                quDtoList.add(quDto);
            }
            quDtoList.sort((a, b) -> {
                if (a.getDRP() != null && b.getDRP() != null) {
                    return (int) (b.getDRP() * 1000 - a.getDRP() * 1000);
                }
                return -1;
            });
        }

        watch.stop();
        if (quDtoList.size() > 0) {
            return new ResultUtils<>(quDtoList, "操作成功", true, quDtoList.size(), watch.getTime());
        } else {
            return new ResultUtils<>(quDtoList, "操作成功", false, quDtoList.size(), watch.getTime());
        }
    }

    @RequestMapping("/selectListByXZ")
    public ResultUtils selectListByXZ(@RequestBody ColumnName param) {
        StopWatch watch = new StopWatch();
        watch.start();
        Date date = new Date(new Date().getTime() - 24 * 60 * 60 * 1000);
        String stime = DateUtil.dateFormat(date, "yyyy-MM-dd HH:mm:ss"), etime = "", PID = "";

        List<ST_PPTN_RPojo> xzList = new ArrayList<>();

        if (null != param.getPid()) {
            PID = param.getPid();
            if (null != param.getStime()) {
                stime = param.getStime();
            }
            if (null != param.getEtime()) {
                etime = param.getEtime();
            }

            ST_STBPRP_B_TREEPojo model = new ST_STBPRP_B_TREEPojo();
            model.setPID(param.getPid());

            List<ST_STBPRP_B_TREEPojo> quList = treeData.selectList(model);
            List<ST_STBPRP_B_QUPojo> quPojosAll = quData.queryList(null, null, null, null);
            //// List<ST_PPTN_RPojo> pptnPojos = data.selectListIsDay(stcds, stime, etime);
            List<ST_PPTN_RPojo> pptnPojosAll = data.selectListIsDay(new ArrayList<>(), stime, etime);
            // Map<String, Double> groupSum = pptnPojosAll.stream()
            // .collect(Collectors.groupingBy(
            // ST_PPTN_RPojo::getSTCD,
            // Collectors.summingDouble(ST_PPTN_RPojo::getDRP)
            // ));
            // List<ST_PPTN_RPojo> pptnPojosAllList = new ArrayList<>();
            // groupSum.forEach((category, sum) ->
            // {
            // ST_PPTN_RPojo onePojo=new ST_PPTN_RPojo();
            // onePojo.setSTCD(category);
            // onePojo.setDRP(sum);
            // pptnPojosAllList.add(onePojo);
            // }
            // );

            for (ST_STBPRP_B_TREEPojo xzpojo : quList) {
                List<ST_STBPRP_B_QUPojo> quPojos = quPojosAll.stream().filter(u -> u.getPID().equals(xzpojo.getID()))
                        .collect(toList());
                List<String> stcds = new ArrayList<>();
                if (quPojos.size() > 0) {
                    for (ST_STBPRP_B_QUPojo quPojo : quPojos) {
                        stcds.add(quPojo.getSTCD());
                    }
                }
                // List<ST_PPTN_RPojo> pptnPojos = data.selectListIsDay(stcds, stime, etime);
                List<ST_PPTN_RPojo> pptnPojos = pptnPojosAll.stream().filter(u -> stcds.contains(u.getSTCD()))
                        .collect(toList());// data.selectListIsDay(stcds, stime, etime);
                Double DRPSUM = 0.00, DRPAVG = 0.00;
                if (quPojos.size() > 0 && null != pptnPojos && pptnPojos.size() > 0) {
                    if (quPojos.size() > 1) {
                        for (ST_PPTN_RPojo pptnRPojo : pptnPojos) {
                            if (null != pptnRPojo.getDRP()) {
                                DRPSUM += pptnRPojo.getDRP();
                            }
                        }
                        DRPAVG = DRPSUM / quPojos.size();
                    } else {
                        DRPAVG = pptnPojos.get(0).getDRP();
                    }
                }
                ST_PPTN_RPojo xzobj = new ST_PPTN_RPojo();
                xzobj.setSTNM(xzpojo.getTITLE());
                xzobj.setDRP(DRPAVG);
                xzList.add(xzobj);
            }
        }
        watch.stop();
        if (xzList.size() > 0) {
            return new ResultUtils<>(xzList, "操作成功", true, xzList.size(), watch.getTime());
        } else {
            return new ResultUtils<>(xzList, "操作成功", false, xzList.size(), watch.getTime());
        }
    }

    @RequestMapping("/selectListByTime")
    public ResultUtils selectListByTime(@RequestBody ColumnName param) {
        StopWatch watch = new StopWatch();
        watch.start();
        Date date = new Date(new Date().getTime() - 24 * 60 * 60 * 1000);
        String stime = DateUtil.dateFormat(date, "yyyy-MM-dd HH:mm:ss"), etime = "", PID = "";
        if (null != param.getPid()) {
            PID = param.getPid();
        }
        if (null != param.getStime()) {
            stime = param.getStime();
        }
        if (null != param.getEtime()) {
            etime = param.getEtime();
        }
        String mtype = "";
        if (!CommonUtills.isEmpty(param.getDatasource())) {
            mtype = param.getDatasource();
        }
        List<ST_STBPRP_B_QUDto> quList = quData.selectQUAndRPBList(PID);
        if (null != quList && quList.size() > 0) {
            List<String> stcdList = new ArrayList<>();
            for (ST_STBPRP_B_QUDto quPojo : quList) {
                if (null != quPojo.getSTCD()) {
                    stcdList.add(quPojo.getSTCD());
                }
            }
            List<ST_PPTN_RPojo> sprlist = data.selectListByTime(stcdList, stime, etime, mtype);
            List<ST_STBPRP_BPojo> bPojos = stbprpBData.selectList(stcdList, null);
            for (ST_STBPRP_B_QUDto quPojo : quList) {
                List<ST_PPTN_RPojo> collect = sprlist.stream().filter(i -> i.getSTCD().equals(quPojo.getSTCD()))
                        .collect(toList());
                List<ST_STBPRP_BPojo> collectList = bPojos.stream().filter(i -> {
                    return i.getSTCD().equals(quPojo.getSTCD());
                }).collect(toList());
                if (collectList.size() > 0) {
                    ST_STBPRP_BPojo stb = collectList.get(0);
                    if (stb.getSTNM() != null) {
                        quPojo.setSTNM(stb.getSTNM());
                    }
                    if (stb.getADMAUTH() != null) {
                        quPojo.setADMAUTH(stb.getADMAUTH());
                    }
                }
                quPojo.setPptnList(collect);
            }
        }
        watch.stop();
        if (quList.size() > 0) {
            return new ResultUtils<>(quList, "操作成功", true, quList.size(), watch.getTime());
        } else {
            return new ResultUtils<>(quList, "操作成功", false, quList.size(), watch.getTime());
        }
    }

    @RequestMapping("/batchResultI")
    public ResultUtils insertAll(@RequestBody List<ST_PPTN_RPojo> quPojo) {
        StopWatch watch = new StopWatch();
        watch.start();
        Integer num = data.insertAll(quPojo);
        watch.stop();
        if (num > 0) {
            return new ResultUtils<>(num, "操作成功", true, num, watch.getTime());
        } else {
            return new ResultUtils<>(num, "操作成功", false, num, watch.getTime());
        }
    }

    @RequestMapping("/selectListBySen")
    public ResultUtils selectListBySen(@RequestBody ColumnName param) {
        StopWatch watch = new StopWatch();
        watch.start();
        Date date = new Date(new Date().getTime() - 24 * 60 * 60 * 1000);
        String etime = DateUtil.dateFormat(date, "yyyy-MM-dd 08:00:00"), PID = "", stcd = "";
        if (null != param.getPid()) {
            PID = param.getPid();
        }
        if (null != param.getEtime()) {
            etime = param.getEtime();
        }
        if (null != param.getStcd()) {
            stcd = param.getStcd();
        }
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        // Date parse = dateFormat.parse(etime);
        // if(parse.getTime() > new Date().getTime()){
        // etime = DateUtil.dateFormat(date,"yyyy-MM-dd 08:00:00");
        // }else{
        etime = DateUtil.dateFormat(DateUtil.strToDate(etime, DateUtil.YMDHMS), "yyyy-MM-dd 08:00:00");
        // }
        List<ST_STBPRP_B_QUPojo> quList = quData.selectList("", "", null, PID, null);
        List<String> stcdList = new ArrayList<>();
        List<ST_STBPRP_BDto> rpbList = new ArrayList<>();
        if (null != quList && quList.size() > 0) {
            for (ST_STBPRP_B_QUPojo quPojo : quList) {
                if (null != quPojo.getSTCD()) {
                    stcdList.add(quPojo.getSTCD());
                }
            }
            List<ST_PPTN_RDto> sprlist = data.selectListBySen(stcdList, etime, stcd);
            List<ST_STBPRP_BPojo> stbbList = stbprpBData.selectList(stcdList, "");
            for (ST_STBPRP_BPojo rpBPojo : stbbList) {
                ST_STBPRP_BDto rpBDto = new ST_STBPRP_BDto();
                BeanUtils.copyProperties(rpBPojo, rpBDto);
                List<ST_PPTN_RDto> collect = sprlist.stream().filter(i -> i.getSTCD().equals(rpBDto.getSTCD()))
                        .collect(toList());
                if (collect.size() > 0) {
                    ST_PPTN_RDto pptnRDto = collect.get(0);
                    if (null != pptnRDto.getYear()) {
                        rpBDto.setYear(pptnRDto.getYear());
                    }
                    if (null != pptnRDto.getTm()) {
                        rpBDto.setTm(pptnRDto.getTm());
                    }
                    if (null != pptnRDto.getZ()) {
                        rpBDto.setZ(pptnRDto.getZ());
                    }
                    if (null != pptnRDto.getOrderIndex()) {
                        rpBDto.setOrderIndex(pptnRDto.getOrderIndex());
                    }
                }
                rpbList.add(rpBDto);
            }
        }
        watch.stop();
        if (rpbList.size() > 0) {
            return new ResultUtils<>(rpbList, "操作成功", true, rpbList.size(), watch.getTime());
        } else {
            return new ResultUtils<>(rpbList, "操作成功", false, rpbList.size(), watch.getTime());
        }
    }

    @RequestMapping("/selectListDanZhan")
    public ResultUtils selectListDanZhan(@RequestBody ColumnName param) {
        StopWatch watch = new StopWatch();
        watch.start();
        Date date = new Date(new Date().getTime() - 24 * 60 * 60 * 1000);
        String stime = DateUtil.dateFormat(date, "yyyy-MM-dd 08:00:00"), etime = "", type = "Minute";
        List<String> stcdList = new ArrayList<>();
        if (null != param.getStcd()) {
            stcdList = Arrays.asList(param.getStcd().split(","));
        }
        if (null != param.getPathname()) {
            type = param.getPathname();
        }
        if (null != param.getStime()) {
            stime = param.getStime();
        }
        if (null != param.getEtime()) {
            etime = param.getEtime();
        }
        String mtype = "";
        if (!CommonUtills.isEmpty(param.getDatasource())) {
            mtype = param.getDatasource();
        }
        List<ST_PPTN_RPojo> pptnList = new ArrayList<>();
        if ("Minute".equals(type)) {
            pptnList = data.selectListByTime(stcdList, stime, etime, mtype);
        } else if ("HOUR".equals(type)) {
            // pptnList = data.selectListDanZhanByHouse(stcdList,stime,etime);
            pptnList = pptnServer.selectListByHour(stcdList, stime, etime, mtype);
        } else if ("DAY".equals(type)) {
            pptnList = pptnServer.selectListByDay(stcdList, stime, etime, mtype);
        }
        List<ST_STBPRP_BPojo> bPojos = stbprpBData.selectList(stcdList, null);
        for (ST_PPTN_RPojo pptnRPojo : pptnList) {
            List<ST_STBPRP_BPojo> collect = bPojos.stream().filter(i -> {
                if (null != i.getSTCD() && null != pptnRPojo.getSTCD()) {
                    return i.getSTCD().equals(pptnRPojo.getSTCD());
                }
                return false;
            }).collect(toList());
            if (collect.size() > 0) {
                ST_STBPRP_BPojo stb = collect.get(0);
                if (stb.getSTNM() != null) {
                    pptnRPojo.setSTNM(stb.getSTNM());
                }
                if (stb.getADMAUTH() != null) {
                    pptnRPojo.setADMAUTH(stb.getADMAUTH());
                }
            }
            if ("HOUR".equals(type)) {
                if ("" != pptnRPojo.getTM() && pptnRPojo.getTM().length() < 16) {
                    pptnRPojo.setTM(pptnRPojo.getTM() + ":00:00");
                }
            }
        }
        watch.stop();
        if (pptnList.size() > 0) {
            return new ResultUtils<>(pptnList, "操作成功", true, pptnList.size(), watch.getTime());
        } else {
            return new ResultUtils<>(pptnList, "操作成功", false, pptnList.size(), watch.getTime());
        }
    }

    // @RequestMapping(value = "/dengzhixian",method = RequestMethod.POST)
    // @ResponseBody
    // public List<Map<String,Object>> dengzhixian(@RequestBody DENGZHIXIANYQPojo
    // param){
    // StopWatch watch = new StopWatch();
    // // 计时器开始
    // watch.start();
    // List<String> listSTCD= new ArrayList<>();
    // String filePath=templatefilepath;
    // filePath = FilePathUtils.getRealFilePath(templatefilepath+"Rainfall\\");
    // File savefile = new File(filePath);
    // if (!savefile.exists()) {
    // savefile.mkdirs();
    // }
    //
    // String filename = "dzx"+UUID.randomUUID().toString()+".png";
    // MyDZXUtils dzxUtils=new MyDZXUtils();
    // dzxUtils.bijiao_x=0.1;
    // String filenameNew =
    // dzxUtils.init(param.getLEVELDATA(),"",FilePathUtils.getRealFilePath(filePath+"/"+filename),param.getLEVELRANGE());
    //
    // List<Map<String,Object>> list = new ArrayList<>();
    // Map<String,Object> map = new HashMap<>();
    // if(!ObjUtils.isEmpty(filenameNew)){
    // map.put("filename",filename);
    // }
    // list.add(map);
    // //计时器结束
    // watch.stop();
    //
    // return list;
    // }

    //
    // @RequestMapping(value = "/dengzhixianNew",method = RequestMethod.POST)
    // @ResponseBody
    // public ResultUtils<List> dengzhixianNew(@RequestBody DENGZHIXIANYQPojo
    // param){
    // StopWatch watch = new StopWatch();
    // // 计时器开始
    // watch.start();
    // List<String> listSTCD= new ArrayList<>();
    // String filePath=templatefilepath;
    // filePath = FilePathUtils.getRealFilePath(templatefilepath+"Rainfall\\");
    // File savefile = new File(filePath);
    // if (!savefile.exists()) {
    // savefile.mkdirs();
    // }
    //
    // String filename = "dzx"+UUID.randomUUID().toString()+".png";
    // MyDZXUtils dzxUtils=new MyDZXUtils();
    // dzxUtils.bijiao_x=0.1;
    // String filenameNew =
    // dzxUtils.init(param.getLEVELDATA(),"",FilePathUtils.getRealFilePath(filePath+"/"+filename),param.getLEVELRANGE());
    //
    // List<Map<String,Object>> list = new ArrayList<>();
    // Map<String,Object> map = new HashMap<>();
    // if(!ObjUtils.isEmpty(filenameNew)){
    // map.put("filename",filename);
    // }
    // list.add(map);
    // //计时器结束
    // watch.stop();
    //
    // return new ResultUtils<>(list, "操作成功", true, 1, 1, 0, 0, watch.getTime(),
    // null);
    // }

    /**
     * 查询日最大降雨站点，过程数据
     */
    @RequestMapping("/selectListDayMaxRain")
    public ResultUtils selectListDayMaxRain(@RequestBody ColumnName param) {
        StopWatch watch = new StopWatch();
        watch.start();
        List<Map<String, Object>> mListRain = new ArrayList<>();
        Date date = new Date(new Date().getTime() - 24 * 60 * 60 * 1000);
        String stime = DateUtil.dateFormat(date, "yyyy-MM-dd 08:00:00"), etime = "", type = "DAY";
        String PID = "";
        List<String> stcdList = new ArrayList<>();
        if (null != param.getPid()) {
            PID = param.getPid();
            // 查询配置的站码
            List<ST_STBPRP_B_QUPojo> quList = quData.selectList("", "", null, PID, "");
            if (null != quList && quList.size() > 0) {
                for (ST_STBPRP_B_QUPojo quPojo : quList) {
                    if (null != quPojo.getSTCD()) {
                        stcdList.add(quPojo.getSTCD());
                    }
                }
            }
        }
        if (null != param.getStcd()) {
            stcdList = Arrays.asList(param.getStcd().split(","));
        }
        if (null != param.getPathname()) {
            type = param.getPathname();
        }
        if (null != param.getStime()) {
            stime = param.getStime();
        }
        if (null != param.getEtime()) {
            etime = param.getEtime();
        }
        String mtype = "";
        if (!CommonUtills.isEmpty(param.getDatasource())) {
            mtype = param.getDatasource();
        }
        List<ST_PPTN_RPojo> pptnList = new ArrayList<>();
        if ("Minute".equals(type)) {
            pptnList = data.selectListByTime(stcdList, stime, etime, mtype);
        } else if ("HOUR".equals(type)) {
            // pptnList = data.selectListDanZhanByHouse(stcdList,stime,etime);
            pptnList = pptnServer.selectListByHour(stcdList, stime, etime, mtype);
        } else if ("DAY".equals(type)) {
            pptnList = pptnServer.selectListByDay(stcdList, stime, etime, mtype);
        }
        List<ST_STBPRP_BPojo> bPojos = stbprpBData.selectList(stcdList, null);

        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        long timedif = 2, sTime = 0, eTime = 0;
        if (!(etime.equals("") && stime.equals(""))) {
            try {
                sTime = dateFormat.parse(stime).getTime();
                eTime = dateFormat.parse(etime).getTime();
                timedif = (eTime - sTime) / (24 * 60 * 60 * 1000);
                if (Integer.valueOf(new SimpleDateFormat("HH").format(eTime)) > 8) {
                    timedif = timedif + 1;
                }
            } catch (ParseException e) {
                e.printStackTrace();
            }
        }
        System.out.println("timedif = " + timedif);
        for (int i = 0; i < timedif; i++) {
            Double DRPSum = 0.00;
            int finalI = i;
            long finalSTime = sTime;
            List<ST_PPTN_RPojo> collect = pptnList.stream().filter(n -> null != n.getDRP() && n.getDRP() > 0)
                    .collect(toList());
            List<ST_PPTN_RPojo> collectList = collect.stream().filter(j -> {
                if (null != j.getTM()) {
                    Date stm = DateUtil.addTimeToDate(new Date(finalSTime), "d", finalI);
                    Date etm = DateUtil.addTimeToDate(DateUtil.addTimeToDate(new Date(finalSTime), "d", finalI + 1),
                            "n", 5);
                    try {
                        return dateFormat.parse(j.getTM()).after(stm) && dateFormat.parse(j.getTM()).before(etm);
                    } catch (ParseException e) {
                        e.printStackTrace();
                    }
                }
                return false;
            }).collect(toList());

            // 日累计降雨
            DRPSum = collectList.stream().mapToDouble(ST_PPTN_RPojo::getDRP).sum();

            // 计算日最大降雨站点
            List<ST_PPTN_RPojo> mRainListMax = collectList.stream().filter(u -> null != u.getDRP() && u.getDRP() > 0.1)
                    .sorted(Comparator.comparing(ST_PPTN_RPojo::getDRP).reversed()).collect(toList());
            Date newDate = DateUtil.addTimeToDate(new Date(sTime), "d", finalI);
            if (null != mRainListMax && mRainListMax.size() > 0 && mRainListMax.get(0).getDRP() > 0.2) {
                Map<String, Object> map = new HashMap<>();
                map.put("stcd", mRainListMax.get(0).getSTCD()); // 最大降雨站站码

                List<ST_STBPRP_BPojo> info = bPojos.stream()
                        .filter(k -> k.getSTCD().equals(mRainListMax.get(0).getSTCD())).collect(toList());
                if (null != info && info.size() > 0) {
                    map.put("stnm", info.get(0).getSTNM()); // 最大降雨站名称
                }
                map.put("tm", dateFormat.format(newDate)); // 降雨日期
                map.put("drp", Double.parseDouble(String.format("%.1f", mRainListMax.get(0).getDRP())));// 日累计降雨
                map.put("drpday", Double.parseDouble(String.format("%.1f", (DRPSum / stcdList.size()))));// 日累计降雨
                mListRain.add(map);
            }
            System.out.println(" = " + dateFormat.format(newDate));
        }

        watch.stop();
        if (mListRain.size() > 0) {
            return new ResultUtils<>(mListRain, "操作成功", true, mListRain.size(), watch.getTime());
        } else {
            return new ResultUtils<>(mListRain, "操作成功", false, mListRain.size(), watch.getTime());
        }
    }

    /**
     * 查询时段行政分区小时最大降雨站点及日最大降雨站点
     */
    @RequestMapping("/selectListCityMaxRainHourToDay")
    public ResultUtils selectListCityMaxRainHourToDay(@RequestBody ColumnName param) {
        StopWatch watch = new StopWatch();
        watch.start();
        List<Map<String, Object>> mListRain = new ArrayList<>();
        Date date = new Date(new Date().getTime() - 24 * 60 * 60 * 1000);
        String stime = DateUtil.dateFormat(date, "yyyy-MM-dd HH:mm:ss"), etime = "", PID = "";

        List<ST_PPTN_RPojo> xzList = new ArrayList<>();

        if (null != param.getPid()) {
            PID = param.getPid();
            if (null != param.getStime()) {
                stime = param.getStime();
            }
            if (null != param.getEtime()) {
                etime = param.getEtime();
            }

            ST_STBPRP_B_TREEPojo model = new ST_STBPRP_B_TREEPojo();
            model.setPID(param.getPid());

            List<ST_STBPRP_B_TREEPojo> quList = treeData.selectList(model);

            // flag 1 过滤降雨为0、 0 不进行降雨过滤
            List<ST_PPTN_RPojo> sprlist = data.selectListSumByHour(null, stime, etime, "1");
            List<ST_PPTN_RPojo> sprlistDay = data.selectListSumByDay(null, stime, etime, "1");
            for (ST_STBPRP_B_TREEPojo xzpojo : quList) {
                Map<String, Object> map = new HashMap<>();
                map.put("cityname", xzpojo.getTITLE().trim());

                List<ST_STBPRP_B_QUPojo> quPojos = quData.selectList(null, null, null, xzpojo.getID(), null);
                List<String> stcds = new ArrayList<>();
                if (quPojos.size() > 0) {
                    for (ST_STBPRP_B_QUPojo quPojo : quPojos) {
                        stcds.add(quPojo.getSTCD());
                    }
                }
                List<ST_PPTN_RPojo> pptnList = new ArrayList<>();
                String type = "HOUR";
                pptnList = sprlist;
                // 查询多站小时 降雨过程
                // if("HOUR".equals(type)){
                // pptnList = pptnServer.selectListByHour(sprlist,stcds,stime,etime,true);
                // }

                if (null != pptnList && pptnList.size() > 0) {
                    String stnm = "";
                    Double drp = Double.valueOf("0");
                    String tm = "";
                    for (ST_STBPRP_B_QUPojo quPojo : quPojos) {
                        // 对象根据降雨属性降序排序
                        List<ST_PPTN_RPojo> newList = pptnList.stream()
                                .filter(k -> k.getSTCD().equals(quPojo.getSTCD()))
                                .sorted(Comparator.comparing(ST_PPTN_RPojo::getDRP).reversed()).collect(toList());
                        if (null != newList && newList.size() > 0) {
                            if (newList.get(0).getDRP() > drp) {
                                drp = newList.get(0).getDRP();
                                stnm = quPojo.getSTNM();
                                tm = newList.get(0).getTM();
                            }
                        }
                    }

                    map.put("hourstnm", stnm);
                    map.put("hourtm", tm + ":00:00");
                    map.put("hourdrp", Double.parseDouble(String.format("%.1f", drp)));
                }

                type = "DAY";
                // 查询多站日 降雨过程
                // if("DAY".equals(type)){
                // sprlistDay = pptnServer.selectListByDay(stcds,stime,etime);
                // }
                pptnList = sprlistDay;
                if (null != pptnList && pptnList.size() > 0) {
                    String stnm = "";
                    Double drp = Double.valueOf("0");
                    String tm = "";
                    for (ST_STBPRP_B_QUPojo quPojo : quPojos) {
                        // 对象根据降雨属性降序排序
                        List<ST_PPTN_RPojo> newList = pptnList.stream()
                                .filter(k -> k.getSTCD().equals(quPojo.getSTCD()))
                                .sorted(Comparator.comparing(ST_PPTN_RPojo::getDRP).reversed()).collect(toList());
                        if (null != newList && newList.size() > 0) {
                            if (newList.get(0).getDRP() > drp) {
                                drp = newList.get(0).getDRP();
                                stnm = quPojo.getSTNM();
                                tm = newList.get(0).getTM();
                            }
                        }
                    }

                    map.put("daystnm", stnm);
                    map.put("daytm", tm + " 08:00:00");
                    map.put("daydrp", Double.parseDouble(String.format("%.1f", drp)));
                }

                mListRain.add(map);
            }
        }
        watch.stop();
        if (mListRain.size() > 0) {
            return new ResultUtils<>(mListRain, "操作成功", true, mListRain.size(), watch.getTime());
        } else {
            return new ResultUtils<>(mListRain, "操作成功", false, mListRain.size(), watch.getTime());
        }
    }

    @RequestMapping("/queryDRPList")
    public ResultUtils queryDRPList(@RequestBody ColumnName param) {
        StopWatch watch = new StopWatch();
        watch.start();
        Date date = new Date(new Date().getTime() - 24 * 60 * 60 * 1000);
        String stcd = "", stime = DateUtil.dateFormat(date, "yyyy-MM-dd HH:mm:ss"), etime = "", PID = "", ADMAUTH = "",
                STNM = "", pathname = "";
        if (null != param.getPid()) {
            PID = param.getPid();
        }
        if (null != param.getStcd()) {
            stcd = param.getStcd();
        }
        if (null != param.getStime()) {
            stime = param.getStime();
        }
        if (null != param.getEtime()) {
            etime = param.getEtime();
        }
        if (null != param.getKey()) {
            STNM = param.getKey();
        }
        if (null != param.getDatasource()) {
            ADMAUTH = param.getDatasource();
        }
        if (!CommonUtills.isEmpty(param.getPathname())) {
            pathname = param.getPathname();
        }
        List<String> stcdList = new ArrayList<>();

        List<ST_STBPRP_B_QUPojo> quList = new ArrayList<>();
        if (!CommonUtills.isEmpty(PID)) {
            List<String> pList = Arrays.asList(PID.split(","));
            // 查询配置的站码
            quList = quData.queryList(null, null, null, pList);
            if (null != quList && quList.size() > 0) {
                for (ST_STBPRP_B_QUPojo quPojo : quList) {
                    if (null != quPojo.getSTCD()) {
                        stcdList.add(quPojo.getSTCD());
                    }
                }
            }
        } else {
            stcdList = Arrays.asList(stcd.split(","));
        }

        // 查询基础站信息（所有配置的站，含站名/经纬度/河名/流域等）
        List<ST_STBPRP_BPojo> stStbprpBPojosList = stbprpBData.selectStbprpBList(stcdList, "", ADMAUTH);

        List<ST_PPTN_RPojo> mList = new ArrayList<>();
        if (pathname.equals("DAY")) {
            mList = data.queryDAYDRPList(stime, etime, ADMAUTH, stcdList);
        } else if (pathname.equals("HOUR")) {
            mList = data.queryHOURDRPList(stime, etime, ADMAUTH, stcdList);
        } else if (pathname.equals("SUM")) {
            mList = data.querySUMDRPList(stime, etime, ADMAUTH, stcdList);
        } else {
            mList = data.queryDRPList(stime, etime, ADMAUTH, stcdList);
        }

        // 修复：确保断数据（无降雨记录）的站也出现在结果中
        // 用 HashSet/HashMap 做 O(1) 查找，避免 stream 嵌套循环影响性能
        java.util.Set<String> existStcdSet = new java.util.HashSet<>();
        for (ST_PPTN_RPojo item : mList) {
            if (item.getSTCD() != null) {
                existStcdSet.add(item.getSTCD());
            }
        }
        java.util.Map<String, ST_STBPRP_BPojo> baseInfoMap = new java.util.HashMap<>();
        for (ST_STBPRP_BPojo b : stStbprpBPojosList) {
            if (b.getSTCD() != null) {
                baseInfoMap.putIfAbsent(b.getSTCD(), b);
            }
        }
        // 站码 -> 配置信息（DIR/MAPSIZE/ROTATE），用 Map 做 O(1) 查找
        java.util.Map<String, ST_STBPRP_B_QUPojo> quMap = new java.util.HashMap<>();
        if (null != quList) {
            for (ST_STBPRP_B_QUPojo q : quList) {
                if (q.getSTCD() != null) {
                    quMap.putIfAbsent(q.getSTCD(), q);
                }
            }
        }

        for (String stcdItem : stcdList) {
            if (stcdItem == null || stcdItem.isEmpty()) {
                continue;
            }
            if (!existStcdSet.contains(stcdItem)) {
                ST_STBPRP_BPojo baseInfo = baseInfoMap.get(stcdItem);
                if (baseInfo != null) {
                    ST_PPTN_RPojo emptyEntry = new ST_PPTN_RPojo();
                    emptyEntry.setSTCD(stcdItem);
                    emptyEntry.setSTNM(baseInfo.getSTNM());
                    emptyEntry.setMTYPE(baseInfo.getMTYPE());
                    emptyEntry.setLGTD(baseInfo.getLGTD());
                    emptyEntry.setLTTD(baseInfo.getLTTD());
                    emptyEntry.setADMAUTH(baseInfo.getADMAUTH());
                    emptyEntry.setADDVNM(baseInfo.getADDVNM());
                    emptyEntry.setRVNM(baseInfo.getRVNM());
                    emptyEntry.setBSNM(baseInfo.getBSNM());
                    emptyEntry.setHNNM(baseInfo.getHNNM());
                    emptyEntry.setSTLC(baseInfo.getSTLC());
                    emptyEntry.setATCUNIT(baseInfo.getATCUNIT());
                    emptyEntry.setSLP(baseInfo.getSLP());
                    // emptyEntry.setDRP(0.0);
                    // emptyEntry.setTM(stime);
                    mList.add(emptyEntry);
                }
            }
        }

        // 补充 RVNM/HNNM/BSNM/ATCUNIT/DIR/MAPSIZE/ROTATE（用 HashMap 替代原来的 stream 嵌套循环）
        if (mList.size() > 0) {
            mList.forEach(u -> {
                ST_STBPRP_BPojo matched = baseInfoMap.get(u.getSTCD());
                if (matched != null) {
                    u.setRVNM(matched.getRVNM());
                    u.setHNNM(matched.getHNNM());
                    u.setBSNM(matched.getBSNM());
                    u.setATCUNIT(matched.getATCUNIT());
                    u.setSLP(matched.getSLP());
                    u.setADDVNM(matched.getADDVNM());
                }
                ST_STBPRP_B_QUPojo matchedQu = quMap.get(u.getSTCD());
                if (matchedQu != null) {
                    u.setDIR(matchedQu.getDIR());
                    u.setMAPSIZE(String.valueOf(matchedQu.getMAPSIZE()));
                    u.setROTATE(matchedQu.getROTATE());
                }
            });
        }
        // SQL 已改为全站聚合，这里按请求的站码过滤
        java.util.Set<String> requestStcdSet = new java.util.HashSet<>(stcdList);
        mList = mList.stream().filter(x -> requestStcdSet.contains(x.getSTCD())).collect(toList());
        watch.stop();
        if (mList.size() > 0) {
            return new ResultUtils<>(mList, "操作成功", true, mList.size(), watch.getTime());
        } else {
            return new ResultUtils<>(mList, "操作成功", false, mList.size(), watch.getTime());
        }
    }

    @RequestMapping("/queryDRPDANZHANList")
    public ResultUtils queryDRPDANZHANList(@RequestBody ColumnName param) {
        StopWatch watch = new StopWatch();
        watch.start();
        Date date = new Date(new Date().getTime() - 24 * 60 * 60 * 1000);
        String stcd = "", stime = DateUtil.dateFormat(date, "yyyy-MM-dd HH:mm:ss"), etime = "", PID = "", ADMAUTH = "",
                STNM = "", pathname = "";

        if (null != param.getStime()) {
            stime = param.getStime();
        }
        if (null != param.getEtime()) {
            etime = param.getEtime();
        }
        if (null != param.getDatasource()) {
            ADMAUTH = param.getDatasource();
        }
        if (!CommonUtills.isEmpty(param.getPathname())) {
            pathname = param.getPathname();
        }
        List<String> stcdList = new ArrayList<>();
        if (null != param.getStcd()) {
            stcdList = Arrays.asList(param.getStcd().split(","));
        }
        List<ST_PPTN_RPojo> mList = new ArrayList<>();
        if (pathname.equals("DAY")) {
            mList = data.queryDAYDRPList(stime, etime, ADMAUTH, stcdList);
        } else if (pathname.equals("HOUR")) {
            mList = data.queryHOURDRPList(stime, etime, ADMAUTH, stcdList);
        } else if (pathname.equals("SUM")) {
            mList = data.querySUMDRPList(stime, etime, ADMAUTH, stcdList);
            if (stcdList != null && stcdList.size() > 0) {
                java.util.Set<String> stcdSet = new java.util.HashSet<>(stcdList);
                mList = mList.stream().filter(x -> stcdSet.contains(x.getSTCD())).collect(toList());
            }
        } else {
            mList = data.queryDRPList(stime, etime, ADMAUTH, stcdList);
        }
        watch.stop();
        if (mList.size() > 0) {
            return new ResultUtils<>(mList, "操作成功", true, mList.size(), watch.getTime());
        } else {
            return new ResultUtils<>(mList, "操作成功", false, mList.size(), watch.getTime());
        }
    }

    @RequestMapping("/queryTREEDRPList")
    public ResultUtils queryTREEDRPList(@RequestBody ColumnName param) {
        StopWatch watch = new StopWatch();
        watch.start();
        Date date = new Date(new Date().getTime() - 24 * 60 * 60 * 1000);
        String stcd = "", stime = DateUtil.dateFormat(date, "yyyy-MM-dd HH:mm:ss"), etime = "", PID = "", ADMAUTH = "",
                STNM = "", pathname = "";
        if (null != param.getPid()) {
            PID = param.getPid();
        }
        if (null != param.getStcd()) {
            stcd = param.getStcd();
        }
        if (null != param.getStime()) {
            stime = param.getStime();
        }
        if (null != param.getEtime()) {
            etime = param.getEtime();
        }
        if (null != param.getKey()) {
            STNM = param.getKey();
        }
        if (null != param.getDatasource()) {
            ADMAUTH = param.getDatasource();
        }
        if (!CommonUtills.isEmpty(param.getPathname())) {
            pathname = param.getPathname();
        }

        List<ST_PPTN_RPojo> userList = new ArrayList<>();
        if (!CommonUtills.isEmpty(PID)) {
            ST_STBPRP_B_TREEPojo treePojo = new ST_STBPRP_B_TREEPojo();
            treePojo.setPID(PID);
            List<ST_STBPRP_B_TREEPojo> treePojoList = treeData.selectList(treePojo);

            if (treePojoList.size() > 0) {
                List<String> idList = treePojoList.stream().map(x -> x.getID()).collect(Collectors.toList());
                List<ST_STBPRP_B_QUPojo> stBprpBquList = quData.queryList("", null, null, idList);

                String finalStime = stime;
                String finalEtime = etime;
                String finalADMAUTH = ADMAUTH;
                List<ST_PPTN_RPojo> stPptnRPojoList = data.querySUMDRPList(finalStime, finalEtime, finalADMAUTH, null);
                new javalog().writelog("queryTREEDRPList雨量累计接口数据量：" + stPptnRPojoList.size(), templatefilepath);
                treePojoList.forEach(u -> {
                    try {
                        // 查询配置的站码
                        List<ST_STBPRP_B_QUPojo> quList = stBprpBquList.stream()
                                .filter(o -> o.getPID().equals(u.getID())).collect(toList());
                        if (null != quList && quList.size() > 0) {
                            List<String> stcdList = quList.stream().map(item -> item.getSTCD())
                                    .collect(Collectors.toList());

                            List<ST_PPTN_RPojo> mList = stPptnRPojoList.stream().filter(o -> {
                                boolean _flag = quList.stream().anyMatch(item -> {
                                    if (!CommonUtills.isEmpty(item.getSTTP())) {
                                        if (item.getSTCD().equals(o.getSTCD()) && item.getSTTP().equals(o.getMTYPE())) {
                                            return true;
                                        }
                                    } else {
                                        if (item.getSTCD().equals(o.getSTCD())) {
                                            return true;
                                        }
                                    }

                                    return false;
                                });
                                return _flag;
                            }).collect(toList());
                            ST_PPTN_RPojo pojo = new ST_PPTN_RPojo();
                            pojo.setSTNM(u.getTITLE());
                            pojo.setDYP(mList.stream().mapToDouble(ST_PPTN_RPojo::getDRP).sum());
                            pojo.setDRP(mList.stream().mapToDouble(ST_PPTN_RPojo::getDRP).average().getAsDouble());
                            userList.add(pojo);
                        }
                    } catch (Exception e) {
                        new javalog().writelog("queryTREEDRPList雨量累计接口报错：" + e.getMessage(), templatefilepath);
                    }
                });
            }

        }

        watch.stop();
        if (userList.size() > 0) {
            return new ResultUtils<>(userList, "操作成功", true, userList.size(), watch.getTime());
        } else {
            return new ResultUtils<>(userList, "操作成功", false, userList.size(), watch.getTime());
        }
    }

    @RequestMapping("/queryTREEDRPMaxList")
    public ResultUtils queryTREEDRPMaxList(@RequestBody ColumnName param) {
        StopWatch watch = new StopWatch();
        watch.start();
        Date date = new Date(new Date().getTime() - 24 * 60 * 60 * 1000);
        String stcd = "", stime = DateUtil.dateFormat(date, "yyyy-MM-dd HH:mm:ss"), etime = "", PID = "", ADMAUTH = "",
                STNM = "", pathname = "";
        if (null != param.getPid()) {
            PID = param.getPid();
        }
        if (null != param.getStcd()) {
            stcd = param.getStcd();
        }
        if (null != param.getStime()) {
            stime = param.getStime();
        }
        if (null != param.getEtime()) {
            etime = param.getEtime();
        }
        if (null != param.getKey()) {
            STNM = param.getKey();
        }
        if (null != param.getDatasource()) {
            ADMAUTH = param.getDatasource();
        }
        if (!CommonUtills.isEmpty(param.getPathname())) {
            pathname = param.getPathname();
        }

        List<ST_PPTN_RPojo> userList = new ArrayList<>();
        if (!CommonUtills.isEmpty(PID)) {
            ST_STBPRP_B_TREEPojo treePojo = new ST_STBPRP_B_TREEPojo();
            treePojo.setPID(PID);
            List<ST_STBPRP_B_TREEPojo> treePojoList = treeData.selectList(treePojo);

            if (treePojoList.size() > 0) {
                List<String> idList = treePojoList.stream().map(x -> x.getID()).collect(Collectors.toList());
                List<ST_STBPRP_B_QUPojo> stBprpBquList = quData.queryList("", null, null, idList);

                String finalStime = stime;
                String finalEtime = etime;
                String finalADMAUTH = ADMAUTH;
                List<ST_PPTN_RPojo> stPptnRPojoList = data.querySUMDRPList(finalStime, finalEtime, finalADMAUTH, null);

                // 统计所有片区站码
                List<String> allStcdList = stBprpBquList.stream()
                        .map(ST_STBPRP_B_QUPojo::getSTCD)
                        .filter(Objects::nonNull)
                        .distinct()
                        .collect(Collectors.toList());

                // 分批并行查询5分钟雨量数据（用于60min滑动窗口 + totalDrp）
                int batchSize = 50;
                List<List<String>> batches = new ArrayList<>();
                for (int i = 0; i < allStcdList.size(); i += batchSize) {
                    batches.add(allStcdList.subList(i, Math.min(i + batchSize, allStcdList.size())));
                }
                List<ST_PPTN_RPojo> rainData5min = batches.parallelStream()
                        .flatMap(batch -> data.selectListByTimeNull(batch, finalStime, finalEtime, null).stream())
                        .collect(Collectors.toList());

                List<ST_STBPRP_BPojo> stationInfoList = stbprpBData.selectList(allStcdList, null);
                MaxRainResultPojo maxRainResult = pptnServer.calculateMaxSlidingRain(rainData5min,
                        stationInfoList, finalStime, finalEtime);
                // 构建 STCD → StationItem 快速查找 Map
                Map<String, MaxRainResultPojo.StationItem> stationItemMap = new HashMap<>();
                if (maxRainResult.getStations() != null) {
                    for (MaxRainResultPojo.StationItem item : maxRainResult.getStations()) {
                        stationItemMap.put(item.getStcd(), item);
                    }
                }

                // 构建片区 → 站点列表映射（用于面平均滑动窗口计算）
                Map<String, List<String>> areaStationsMap = new HashMap<>();
                for (ST_STBPRP_B_TREEPojo treeNode : treePojoList) {
                    List<String> nodeStcdList = stBprpBquList.stream()
                            .filter(o -> o.getPID().equals(treeNode.getID()))
                            .map(ST_STBPRP_B_QUPojo::getSTCD)
                            .filter(Objects::nonNull)
                            .collect(Collectors.toList());
                    areaStationsMap.put(treeNode.getID(), nodeStcdList);
                }

                // 计算各片区面平均滑动窗口最大雨量
                Map<String, List<MaxRainResultPojo.WindowRainInfo>> areaMaxMap = pptnServer
                        .calculateAreaMaxSlidingRain(rainData5min, areaStationsMap, finalStime, finalEtime);

                treePojoList.forEach(u -> {
                    // 查询配置的站码
                    List<ST_STBPRP_B_QUPojo> quList = stBprpBquList.stream().filter(o -> o.getPID().equals(u.getID()))
                            .collect(Collectors.toList());
                    if (null != quList && quList.size() > 0) {
                        List<String> stcdList = quList.stream().map(item -> item.getSTCD())
                                .collect(Collectors.toList());

                        // 构建片区结果（无论有无降雨都返回）
                        ST_PPTN_RPojo pojo = new ST_PPTN_RPojo();
                        pojo.setADDVNM(u.getTITLE());
                        pojo.setSTATIONCOUNT(stcdList.size());
                        List<MaxRainResultPojo.StationItem> stationDetails = new ArrayList<>();
                        for (String gStcd : stcdList) {
                            MaxRainResultPojo.StationItem item = stationItemMap.get(gStcd);
                            if (item != null) {
                                stationDetails.add(item);
                            }
                        }
                        pojo.setSTATIONLIST(stationDetails);

                        List<ST_PPTN_RPojo> mList = stPptnRPojoList.stream().filter(o -> {
                            boolean _flag = quList.stream().anyMatch(item -> {
                                if (!CommonUtills.isEmpty(item.getSTTP())) {
                                    if (item.getSTCD().equals(o.getSTCD()) && item.getSTTP().equals(o.getMTYPE())) {
                                        return true;
                                    }
                                } else {
                                    if (item.getSTCD().equals(o.getSTCD())) {
                                        return true;
                                    }
                                }
                                return false;
                            });
                            return _flag;
                        }).collect(Collectors.toList());
                        if (mList != null && mList.size() > 0) {
                            // 找出累计雨量最大的站
                            ST_PPTN_RPojo maxDrpPojo = mList.stream()
                                    .filter(p -> p.getDRP() != null)
                                    .max(Comparator.comparing(ST_PPTN_RPojo::getDRP))
                                    .orElse(null);
                            if (maxDrpPojo != null) {
                                // 找出最大累计雨量站的站点名称
                                String maxStnm = quList.stream()
                                        .filter(q -> q.getSTCD().equals(maxDrpPojo.getSTCD()))
                                        .findFirst()
                                        .map(ST_STBPRP_B_QUPojo::getSTNM)
                                        .orElse("");
                                pojo.setSTNM(maxStnm);
                                pojo.setDRP(maxDrpPojo.getDRP());
                                // 分组平均雨量（面平均：全部站点累计雨量 / 站点总数，无雨按0）
                                double sumDrp = 0.0;
                                for (String gStcd : stcdList) {
                                    MaxRainResultPojo.StationItem item = stationItemMap.get(gStcd);
                                    if (item != null && item.getTotalDrp() != null) {
                                        sumDrp += item.getTotalDrp();
                                    }
                                }
                                Double avgDrp = stcdList.isEmpty() ? 0.0 : sumDrp / stcdList.size();
                                pojo.setDYP(Double.parseDouble(String.format("%.1f", avgDrp)));

                                // 统计片区内各时段最大滑动雨量站点
                                Double max1hDrp = 0.0, max3hDrp = 0.0, max6hDrp = 0.0, max12hDrp = 0.0, max24hDrp = 0.0;
                                String max1hStnm = "", max3hStnm = "", max6hStnm = "", max12hStnm = "", max24hStnm = "";
                                Double hourMax1hDrp = 0.0;
                                String hourMax1hStnm = "";
                                for (String gStcd : stcdList) {
                                    MaxRainResultPojo.StationItem item = stationItemMap.get(gStcd);
                                    if (item != null) {
                                        if (item.getMax60min() != null && item.getMax60min().getDrp() != null
                                                && item.getMax60min().getDrp() > max1hDrp) {
                                            max1hDrp = item.getMax60min().getDrp();
                                            max1hStnm = item.getMax60min().getStnm();
                                        }
                                        if (item.getMax1h() != null && item.getMax1h().getDrp() != null
                                                && item.getMax1h().getDrp() > hourMax1hDrp) {
                                            hourMax1hDrp = item.getMax1h().getDrp();
                                            hourMax1hStnm = item.getMax1h().getStnm();
                                        }
                                        if (item.getMax3h() != null && item.getMax3h().getDrp() != null
                                                && item.getMax3h().getDrp() > max3hDrp) {
                                            max3hDrp = item.getMax3h().getDrp();
                                            max3hStnm = item.getMax3h().getStnm();
                                        }
                                        if (item.getMax6h() != null && item.getMax6h().getDrp() != null
                                                && item.getMax6h().getDrp() > max6hDrp) {
                                            max6hDrp = item.getMax6h().getDrp();
                                            max6hStnm = item.getMax6h().getStnm();
                                        }
                                        if (item.getMax12h() != null && item.getMax12h().getDrp() != null
                                                && item.getMax12h().getDrp() > max12hDrp) {
                                            max12hDrp = item.getMax12h().getDrp();
                                            max12hStnm = item.getMax12h().getStnm();
                                        }
                                        if (item.getMax24h() != null && item.getMax24h().getDrp() != null
                                                && item.getMax24h().getDrp() > max24hDrp) {
                                            max24hDrp = item.getMax24h().getDrp();
                                            max24hStnm = item.getMax24h().getStnm();
                                        }
                                    }
                                }
                                pojo.setH1DRP(
                                        max1hDrp > 0 ? Double.parseDouble(String.format("%.1f", max1hDrp)) : null);
                                pojo.setH1STNM(StringUtils.isNotEmpty(max1hStnm) ? max1hStnm : null);
                                pojo.setHOURMAX1HDRP(hourMax1hDrp > 0
                                        ? Double.parseDouble(String.format("%.1f", hourMax1hDrp)) : null);
                                pojo.setHOURMAX1HSTNM(StringUtils.isNotEmpty(hourMax1hStnm) ? hourMax1hStnm : null);
                                pojo.setH3DRP(
                                        max3hDrp > 0 ? Double.parseDouble(String.format("%.1f", max3hDrp)) : null);
                                pojo.setH3STNM(StringUtils.isNotEmpty(max3hStnm) ? max3hStnm : null);
                                pojo.setH6DRP(
                                        max6hDrp > 0 ? Double.parseDouble(String.format("%.1f", max6hDrp)) : null);
                                pojo.setH6STNM(StringUtils.isNotEmpty(max6hStnm) ? max6hStnm : null);
                                pojo.setH12DRP(
                                        max12hDrp > 0 ? Double.parseDouble(String.format("%.1f", max12hDrp)) : null);
                                pojo.setH12STNM(StringUtils.isNotEmpty(max12hStnm) ? max12hStnm : null);
                                pojo.setDRP24(
                                        max24hDrp > 0 ? Double.parseDouble(String.format("%.1f", max24hDrp)) : null);
                                pojo.setH24STNM(StringUtils.isNotEmpty(max24hStnm) ? max24hStnm : null);

                                // 片区面平均滑动窗口最大雨量
                                List<MaxRainResultPojo.WindowRainInfo> areaWindows = areaMaxMap.get(u.getID());
                                if (areaWindows != null && areaWindows.size() == 6) {
                                    pojo.setAREAMAX60MIN(areaWindows.get(0).getDrp() > 0
                                            ? Double.parseDouble(String.format("%.1f", areaWindows.get(0).getDrp()))
                                            : null);
                                    pojo.setAREAMAX60MINSTIME(areaWindows.get(0).getStime());
                                    pojo.setAREAMAX60MINETIME(areaWindows.get(0).getEtime());
                                    pojo.setAREAMAX1H(areaWindows.get(1).getDrp() > 0
                                            ? Double.parseDouble(String.format("%.1f", areaWindows.get(1).getDrp()))
                                            : null);
                                    pojo.setAREAMAX1HSTIME(areaWindows.get(1).getStime());
                                    pojo.setAREAMAX1HETIME(areaWindows.get(1).getEtime());
                                    pojo.setAREAMAX3H(areaWindows.get(2).getDrp() > 0
                                            ? Double.parseDouble(String.format("%.1f", areaWindows.get(2).getDrp()))
                                            : null);
                                    pojo.setAREAMAX3HSTIME(areaWindows.get(2).getStime());
                                    pojo.setAREAMAX3HETIME(areaWindows.get(2).getEtime());
                                    pojo.setAREAMAX6H(areaWindows.get(3).getDrp() > 0
                                            ? Double.parseDouble(String.format("%.1f", areaWindows.get(3).getDrp()))
                                            : null);
                                    pojo.setAREAMAX6HSTIME(areaWindows.get(3).getStime());
                                    pojo.setAREAMAX6HETIME(areaWindows.get(3).getEtime());
                                    pojo.setAREAMAX12H(areaWindows.get(4).getDrp() > 0
                                            ? Double.parseDouble(String.format("%.1f", areaWindows.get(4).getDrp()))
                                            : null);
                                    pojo.setAREAMAX12HSTIME(areaWindows.get(4).getStime());
                                    pojo.setAREAMAX12HETIME(areaWindows.get(4).getEtime());
                                    pojo.setAREAMAX24H(areaWindows.get(5).getDrp() > 0
                                            ? Double.parseDouble(String.format("%.1f", areaWindows.get(5).getDrp()))
                                            : null);
                                    pojo.setAREAMAX24HSTIME(areaWindows.get(5).getStime());
                                    pojo.setAREAMAX24HETIME(areaWindows.get(5).getEtime());
                                }

                            }
                        }

                        userList.add(pojo);
                    } else {
                        // 没有配置站点的片区，也返回（仅名称 + 站点数 0）
                        ST_PPTN_RPojo pojo = new ST_PPTN_RPojo();
                        pojo.setADDVNM(u.getTITLE());
                        pojo.setSTATIONCOUNT(0);
                        pojo.setSTATIONLIST(new ArrayList<>());
                        userList.add(pojo);
                    }

                });
            }

        }

        watch.stop();
        if (userList.size() > 0) {
            return new ResultUtils<>(userList, "操作成功", true, userList.size(), watch.getTime());
        } else {
            return new ResultUtils<>(userList, "操作成功", false, userList.size(), watch.getTime());
        }
    }

    /**
     * 按树形分组查询各时段（1h/3h/6h/12h/24h）最大滑动雨量站点及雨量（5分钟精度）
     * 返回片区汇总 + 片区内各站点明细
     * 与 queryMaxSlidingRainfall 使用相同的数据源和算法，统计结果一致
     */
    @RequestMapping("/queryTREEDRP5MinMaxList")
    public ResultUtils queryTREEDRP5MinMaxList(@RequestBody ColumnName param) {
        StopWatch watch = new StopWatch();
        watch.start();
        Date date = new Date(new Date().getTime() - 24 * 60 * 60 * 1000);
        String stime = DateUtil.dateFormat(date, "yyyy-MM-dd HH:mm:ss"), etime = "", PID = "", ADMAUTH = "";
        if (null != param.getPid()) {
            PID = param.getPid();
        }
        if (null != param.getStime()) {
            stime = param.getStime();
        }
        if (null != param.getEtime()) {
            etime = param.getEtime();
        }
        if (null != param.getDatasource()) {
            ADMAUTH = param.getDatasource();
        }

        List<TreeGroupRainMaxPojo> userList = new ArrayList<>();
        if (!CommonUtills.isEmpty(PID)) {
            // 1. 查询树形子节点
            ST_STBPRP_B_TREEPojo treePojo = new ST_STBPRP_B_TREEPojo();
            treePojo.setPID(PID);
            List<ST_STBPRP_B_TREEPojo> treePojoList = treeData.selectList(treePojo);

            if (treePojoList.size() > 0) {
                List<String> idList = treePojoList.stream().map(x -> x.getID()).collect(Collectors.toList());
                List<ST_STBPRP_B_QUPojo> stBprpBquList = quData.queryList("", null, null, idList);

                // 2. 汇总所有片区站码
                List<String> allStcdList = stBprpBquList.stream()
                        .map(ST_STBPRP_B_QUPojo::getSTCD)
                        .filter(Objects::nonNull)
                        .distinct()
                        .collect(Collectors.toList());

                if (!allStcdList.isEmpty()) {
                    // 3. 分批并行查询5分钟级雨量数据（与 queryMaxSlidingRainfall 一致）
                    final String finalStime = stime;
                    final String finalEtime = etime;
                    int batchSize = 50;
                    List<List<String>> batches = new ArrayList<>();
                    for (int i = 0; i < allStcdList.size(); i += batchSize) {
                        batches.add(allStcdList.subList(i, Math.min(i + batchSize, allStcdList.size())));
                    }
                    List<ST_PPTN_RPojo> rainData = batches.parallelStream()
                            .flatMap(batch -> data.selectListByTimeNull(batch, finalStime, finalEtime, null).stream())
                            .collect(Collectors.toList());

                    // 4. 查询站点基础信息
                    List<ST_STBPRP_BPojo> stationInfoList = stbprpBData.selectList(allStcdList, null);

                    // 5. 执行滑动窗口计算（60min用5分钟数据，3h/6h/12h/24h用5分钟内存聚合的小时数据）
                    MaxRainResultPojo maxRainResult = pptnServer.calculateMaxSlidingRain(rainData,
                            stationInfoList, finalStime, finalEtime);

                    // 6. 构建 STCD → StationItem 快速查找 Map
                    Map<String, MaxRainResultPojo.StationItem> stationItemMap = new HashMap<>();
                    if (maxRainResult.getStations() != null) {
                        for (MaxRainResultPojo.StationItem item : maxRainResult.getStations()) {
                            stationItemMap.put(item.getStcd(), item);
                        }
                    }

                    // 6.1 构建片区 → 站点列表映射（用于面平均滑动窗口计算）
                    Map<String, List<String>> areaStationsMap = new HashMap<>();
                    for (ST_STBPRP_B_TREEPojo treeNode : treePojoList) {
                        List<String> nodeStcdList = stBprpBquList.stream()
                                .filter(o -> o.getPID().equals(treeNode.getID()))
                                .map(ST_STBPRP_B_QUPojo::getSTCD)
                                .filter(Objects::nonNull)
                                .collect(Collectors.toList());
                        areaStationsMap.put(treeNode.getID(), nodeStcdList);
                    }

                    // 6.2 计算各片区面平均滑动窗口最大雨量
                    Map<String, List<MaxRainResultPojo.WindowRainInfo>> areaMaxMap = pptnServer
                            .calculateAreaMaxSlidingRain(rainData, areaStationsMap, finalStime, finalEtime);

                    // 7. 按片区分组统计
                    treePojoList.forEach(u -> {
                        List<ST_STBPRP_B_QUPojo> quList = stBprpBquList.stream()
                                .filter(o -> o.getPID().equals(u.getID()))
                                .collect(Collectors.toList());
                        if (null != quList && quList.size() > 0) {
                            List<String> stcdList = quList.stream().map(item -> item.getSTCD())
                                    .collect(Collectors.toList());

                            // 构建片区结果（无论有无降雨都返回）
                            TreeGroupRainMaxPojo pojo = new TreeGroupRainMaxPojo();
                            pojo.setAddvnm(u.getTITLE());
                            pojo.setStationCount(stcdList.size());

                            // 片区内各站点明细（含无雨站点）
                            List<MaxRainResultPojo.StationItem> stationDetails = new ArrayList<>();
                            for (String gStcd : stcdList) {
                                MaxRainResultPojo.StationItem item = stationItemMap.get(gStcd);
                                if (item != null) {
                                    stationDetails.add(item);
                                }
                            }
                            pojo.setStations(stationDetails);

                            // 收集片区内有雨量数据的站点（用于汇总统计）
                            List<MaxRainResultPojo.StationItem> groupItems = stationDetails.stream()
                                    .filter(item -> item.getTotalDrp() != null && item.getTotalDrp() > 0)
                                    .collect(Collectors.toList());

                            if (!groupItems.isEmpty()) {

                                // --- 累计雨量最大站 ---
                                MaxRainResultPojo.StationItem maxTotalItem = groupItems.stream()
                                        .max(Comparator.comparing(MaxRainResultPojo.StationItem::getTotalDrp))
                                        .orElse(null);
                                if (maxTotalItem != null) {
                                    pojo.setMaxStnm(maxTotalItem.getStnm());
                                    pojo.setMaxDrp(
                                            Double.parseDouble(String.format("%.1f", maxTotalItem.getTotalDrp())));
                                }

                                // --- 分组平均雨量（面平均：全部站点累计雨量 / 站点总数，无雨按0） ---
                                double sumDrp = 0.0;
                                for (String gStcd : stcdList) {
                                    MaxRainResultPojo.StationItem item = stationItemMap.get(gStcd);
                                    if (item != null && item.getTotalDrp() != null) {
                                        sumDrp += item.getTotalDrp();
                                    }
                                }
                                Double avgDrp = stcdList.isEmpty() ? 0.0 : sumDrp / stcdList.size();
                                pojo.setAvgDrp(Double.parseDouble(String.format("%.1f", avgDrp)));

                                // --- 片区内各时段最大滑动雨量站点 ---
                                Double max1hDrp = 0.0, max3hDrp = 0.0, max6hDrp = 0.0, max12hDrp = 0.0, max24hDrp = 0.0;
                                String max1hStnm = "", max3hStnm = "", max6hStnm = "", max12hStnm = "", max24hStnm = "";
                                Double hourMax1hDrp = 0.0;
                                String hourMax1hStnm = "";
                                for (MaxRainResultPojo.StationItem item : groupItems) {
                                    if (item.getMax60min() != null && item.getMax60min().getDrp() != null
                                            && item.getMax60min().getDrp() > max1hDrp) {
                                        max1hDrp = item.getMax60min().getDrp();
                                        max1hStnm = item.getMax60min().getStnm();
                                    }
                                    if (item.getMax1h() != null && item.getMax1h().getDrp() != null
                                            && item.getMax1h().getDrp() > hourMax1hDrp) {
                                        hourMax1hDrp = item.getMax1h().getDrp();
                                        hourMax1hStnm = item.getMax1h().getStnm();
                                    }
                                    if (item.getMax3h() != null && item.getMax3h().getDrp() != null
                                            && item.getMax3h().getDrp() > max3hDrp) {
                                        max3hDrp = item.getMax3h().getDrp();
                                        max3hStnm = item.getMax3h().getStnm();
                                    }
                                    if (item.getMax6h() != null && item.getMax6h().getDrp() != null
                                            && item.getMax6h().getDrp() > max6hDrp) {
                                        max6hDrp = item.getMax6h().getDrp();
                                        max6hStnm = item.getMax6h().getStnm();
                                    }
                                    if (item.getMax12h() != null && item.getMax12h().getDrp() != null
                                            && item.getMax12h().getDrp() > max12hDrp) {
                                        max12hDrp = item.getMax12h().getDrp();
                                        max12hStnm = item.getMax12h().getStnm();
                                    }
                                    if (item.getMax24h() != null && item.getMax24h().getDrp() != null
                                            && item.getMax24h().getDrp() > max24hDrp) {
                                        max24hDrp = item.getMax24h().getDrp();
                                        max24hStnm = item.getMax24h().getStnm();
                                    }
                                }
                                pojo.setMax1hDrp(
                                        max1hDrp > 0 ? Double.parseDouble(String.format("%.1f", max1hDrp)) : null);
                                pojo.setMax1hStnm(StringUtils.isNotEmpty(max1hStnm) ? max1hStnm : null);
                                pojo.setHourMax1hDrp(hourMax1hDrp > 0
                                        ? Double.parseDouble(String.format("%.1f", hourMax1hDrp)) : null);
                                pojo.setHourMax1hStnm(StringUtils.isNotEmpty(hourMax1hStnm) ? hourMax1hStnm : null);
                                pojo.setMax3hDrp(
                                        max3hDrp > 0 ? Double.parseDouble(String.format("%.1f", max3hDrp)) : null);
                                pojo.setMax3hStnm(StringUtils.isNotEmpty(max3hStnm) ? max3hStnm : null);
                                pojo.setMax6hDrp(
                                        max6hDrp > 0 ? Double.parseDouble(String.format("%.1f", max6hDrp)) : null);
                                pojo.setMax6hStnm(StringUtils.isNotEmpty(max6hStnm) ? max6hStnm : null);
                                pojo.setMax12hDrp(
                                        max12hDrp > 0 ? Double.parseDouble(String.format("%.1f", max12hDrp)) : null);
                                pojo.setMax12hStnm(StringUtils.isNotEmpty(max12hStnm) ? max12hStnm : null);
                                pojo.setMax24hDrp(
                                        max24hDrp > 0 ? Double.parseDouble(String.format("%.1f", max24hDrp)) : null);
                                pojo.setMax24hStnm(StringUtils.isNotEmpty(max24hStnm) ? max24hStnm : null);

                                // --- 片区面平均滑动窗口最大雨量 ---
                                List<MaxRainResultPojo.WindowRainInfo> areaWindows = areaMaxMap.get(u.getID());
                                if (areaWindows != null && areaWindows.size() == 6) {
                                    pojo.setAreaMax60min(areaWindows.get(0).getDrp() > 0
                                            ? Double.parseDouble(String.format("%.1f", areaWindows.get(0).getDrp()))
                                            : null);
                                    pojo.setAreaMax60minStime(areaWindows.get(0).getStime());
                                    pojo.setAreaMax60minEtime(areaWindows.get(0).getEtime());
                                    pojo.setAreaMax1h(areaWindows.get(1).getDrp() > 0
                                            ? Double.parseDouble(String.format("%.1f", areaWindows.get(1).getDrp()))
                                            : null);
                                    pojo.setAreaMax1hStime(areaWindows.get(1).getStime());
                                    pojo.setAreaMax1hEtime(areaWindows.get(1).getEtime());
                                    pojo.setAreaMax3h(areaWindows.get(2).getDrp() > 0
                                            ? Double.parseDouble(String.format("%.1f", areaWindows.get(2).getDrp()))
                                            : null);
                                    pojo.setAreaMax3hStime(areaWindows.get(2).getStime());
                                    pojo.setAreaMax3hEtime(areaWindows.get(2).getEtime());
                                    pojo.setAreaMax6h(areaWindows.get(3).getDrp() > 0
                                            ? Double.parseDouble(String.format("%.1f", areaWindows.get(3).getDrp()))
                                            : null);
                                    pojo.setAreaMax6hStime(areaWindows.get(3).getStime());
                                    pojo.setAreaMax6hEtime(areaWindows.get(3).getEtime());
                                    pojo.setAreaMax12h(areaWindows.get(4).getDrp() > 0
                                            ? Double.parseDouble(String.format("%.1f", areaWindows.get(4).getDrp()))
                                            : null);
                                    pojo.setAreaMax12hStime(areaWindows.get(4).getStime());
                                    pojo.setAreaMax12hEtime(areaWindows.get(4).getEtime());
                                    pojo.setAreaMax24h(areaWindows.get(5).getDrp() > 0
                                            ? Double.parseDouble(String.format("%.1f", areaWindows.get(5).getDrp()))
                                            : null);
                                    pojo.setAreaMax24hStime(areaWindows.get(5).getStime());
                                    pojo.setAreaMax24hEtime(areaWindows.get(5).getEtime());
                                }

                            }

                            userList.add(pojo);
                        } else {
                            // 没有配置站点的片区，也返回（仅名称 + 站点数 0）
                            TreeGroupRainMaxPojo pojo = new TreeGroupRainMaxPojo();
                            pojo.setAddvnm(u.getTITLE());
                            pojo.setStationCount(0);
                            pojo.setStations(new ArrayList<>());
                            userList.add(pojo);
                        }
                    });
                }
            }
        }

        watch.stop();
        if (userList.size() > 0) {
            return new ResultUtils<>(userList, "操作成功", true, userList.size(), watch.getTime());
        } else {
            return new ResultUtils<>(userList, "操作成功", false, userList.size(), watch.getTime());
        }
    }

    @RequestMapping("/queryMAXHOURDRPList")
    public ResultUtils queryMAXHOURDRPList(@RequestBody ColumnName param) {
        StopWatch watch = new StopWatch();
        watch.start();
        Date date = new Date(new Date().getTime() - 24 * 60 * 60 * 1000);
        String stcd = "", stime = DateUtil.dateFormat(date, "yyyy-MM-dd HH:mm:ss"), etime = "", PID = "", ADMAUTH = "",
                STNM = "", pathname = "";
        if (null != param.getPid()) {
            PID = param.getPid();
        }
        if (null != param.getStcd()) {
            stcd = param.getStcd();
        }
        if (null != param.getStime()) {
            stime = param.getStime();
        }
        if (null != param.getEtime()) {
            etime = param.getEtime();
        }
        if (null != param.getKey()) {
            STNM = param.getKey();
        }
        if (null != param.getDatasource()) {
            ADMAUTH = param.getDatasource();
        }
        if (!CommonUtills.isEmpty(param.getPathname())) {
            pathname = param.getPathname();
        }

        List<ST_PPTN_RPojo> userList = new ArrayList<>();
        if (!CommonUtills.isEmpty(PID)) {
            List<String> stcdList = new ArrayList<>();
            if (!CommonUtills.isEmpty(PID)) {
                // 查询配置的站码
                List<ST_STBPRP_B_QUPojo> quList = quData.selectList("", STNM, null, PID, ADMAUTH);
                if (null != quList && quList.size() > 0) {
                    for (ST_STBPRP_B_QUPojo quPojo : quList) {
                        if (null != quPojo.getSTCD()) {
                            stcdList.add(quPojo.getSTCD());
                        }
                    }
                }
            } else {
                stcdList = Arrays.asList(stcd.split(","));
            }
            List<ST_PPTN_RPojo> oneuserList = data.queryMAXHOURDRPList(stime, etime, ADMAUTH, stcdList);
            Map<String, List<ST_PPTN_RPojo>> mapDRP = oneuserList.stream()
                    .collect(Collectors.groupingBy(ST_PPTN_RPojo::getSTCD));
            mapDRP.forEach((key, value) -> {
                List<ST_PPTN_RPojo> itemList = value.stream()
                        .sorted(Comparator.comparing(ST_PPTN_RPojo::getDRP).reversed()).collect(Collectors.toList());
                if (itemList.size() > 0) {
                    ST_PPTN_RPojo pojo = new ST_PPTN_RPojo();
                    pojo.setSTCD(itemList.get(0).getSTCD());
                    pojo.setSTNM(itemList.get(0).getSTNM());
                    pojo.setMTYPE(itemList.get(0).getMTYPE());
                    pojo.setTM(itemList.get(0).getTM());
                    pojo.setDRP(itemList.get(0).getDRP());
                    userList.add(pojo);
                }

            });
        }
        watch.stop();
        if (userList.size() > 0) {
            return new ResultUtils<>(userList, "操作成功", true, userList.size(), watch.getTime());
        } else {
            return new ResultUtils<>(userList, "操作成功", false, userList.size(), watch.getTime());
        }
    }

    @RequestMapping("/querySingleStationRainAnalysis")
    public ResultUtils querySingleStationRainAnalysis(@RequestBody ColumnName param) {
        StopWatch watch = new StopWatch();
        watch.start();
        Date date = new Date(new Date().getTime() - 24 * 60 * 60 * 1000);
        String stcd = "", stime = DateUtil.dateFormat(date, "yyyy-MM-dd HH:mm:ss"), etime = "", PID = "", ADMAUTH = "",
                STNM = "", pathname = "";
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        if (null != param.getStime()) {
            stime = param.getStime();
        }
        if (null != param.getEtime()) {
            etime = param.getEtime();
            long etimeTM = 0;
            try {
                etimeTM = dateFormat.parse(etime).getTime();
            } catch (ParseException e) {
                e.printStackTrace();
            }
            long finaletimeTM = etimeTM;
            Date etimeNew = DateUtil.addTimeToDate(new Date(finaletimeTM), "d", 1);
            etime = DateUtil.dateFormat(etimeNew, "yyyy-MM-dd HH:mm:ss");// 加一天
        }
        if (null != param.getDatasource()) {
            ADMAUTH = param.getDatasource();
        }
        if (!CommonUtills.isEmpty(param.getPathname())) {
            pathname = param.getPathname();
        }
        List<String> stcdList = new ArrayList<>();
        if (null != param.getStcd()) {
            stcdList = Arrays.asList(param.getStcd().split(","));
        }
        List<ST_PPTN_RPojo> mList = new ArrayList<>();
        mList = data.queryHOURDRPList(stime, etime, ADMAUTH, stcdList);
        long timedif = DateUtil.dateDiff(stime, etime, "yyyy-MM-dd HH:mm:ss", "d");// +1;
        long sTime = 0, eTime = 0;
        try {
            sTime = dateFormat.parse(stime).getTime();
            eTime = dateFormat.parse(etime).getTime();
        } catch (ParseException e) {
            e.printStackTrace();
        }
        List<SingleStationRainAnalysisPojo> dataList = new ArrayList<>();
        for (int i = 0; i < timedif; i++) {
            int finalI = i;
            long finalSTime = sTime;
            Date _stm = DateUtil.addTimeToDate(new Date(finalSTime), "d", finalI);
            Date _etm = DateUtil.addTimeToDate(new Date(finalSTime), "d", finalI + 1);
            try {
                _stm = dateFormat.parse(DateUtil.dateFormat(_stm, "yyyy-MM-dd 08:00:00"));
                _etm = dateFormat.parse(DateUtil.dateFormat(_etm, "yyyy-MM-dd 08:00:00"));
            } catch (ParseException e) {
                e.printStackTrace();
            }
            Date final_stm = _stm;
            Date final_etm = _etm;
            String ymdhm = DateUtil.dateFormat(_stm, "yyyy-MM-dd");
            List<ST_PPTN_RPojo> mListTemp = mList.stream().filter(j -> {
                if (null != j.getTM()) {
                    try {
                        return dateFormat.parse(j.getTM()).after(final_stm)
                                && dateFormat.parse(j.getTM()).before(final_etm);
                    } catch (ParseException e) {
                        e.printStackTrace();
                    }
                }
                return false;
            }).collect(Collectors.toList());
            mListTemp.sort((a, b) -> {
                if (a.getDRP() != null && b.getDRP() != null) {
                    return (int) (Double.valueOf(b.getDRP()) * 1000 - Double.valueOf(a.getDRP()) * 1000);
                }
                return -1;
            });
            // 累计雨量
            // 日累计降雨
            Double DRPSum = mListTemp.stream().mapToDouble(ST_PPTN_RPojo::getDRP).sum();
            // 最高雨量
            Double maxZ = (new BigDecimal(mListTemp.get(0).getDRP()).setScale(1, BigDecimal.ROUND_HALF_UP))
                    .doubleValue();
            String maxZ_TM = mListTemp.get(0).getTM();
            SingleStationRainAnalysisPojo pojo = new SingleStationRainAnalysisPojo();
            pojo.setSTCD(mListTemp.get(0).getSTCD());
            pojo.setSTNM(mListTemp.get(0).getSTNM());
            pojo.setYMDHM(ymdhm);
            pojo.setMAX_DRP(maxZ);
            pojo.setTM(maxZ_TM);
            pojo.setDYRN(DRPSum);
            dataList.add(pojo);
        }
        watch.stop();
        if (dataList.size() > 0) {
            return new ResultUtils<>(dataList, "操作成功", true, dataList.size(), watch.getTime());
        } else {
            return new ResultUtils<>(dataList, "操作成功", false, dataList.size(), watch.getTime());
        }
    }

    // 多站雨情
    @RequestMapping("/queryDRPDUOZHANList")
    public ResultUtils queryDRPDUOZHANList(@RequestBody ColumnName param) {
        StopWatch watch = new StopWatch();
        watch.start();
        Date date = new Date(new Date().getTime() - 24 * 60 * 60 * 1000);
        String stime = DateUtil.dateFormat(date, "yyyy-MM-dd HH:mm:ss"), etime = "", ADMAUTH = "", pathname = "";

        if (null != param.getStime()) {
            stime = param.getStime();
        }
        if (null != param.getEtime()) {
            etime = param.getEtime();
        }
        if (null != param.getDatasource()) {
            ADMAUTH = param.getDatasource();
        }
        if (!CommonUtills.isEmpty(param.getPathname())) {
            pathname = param.getPathname();
        }
        List<String> stcdList = new ArrayList<>();
        if (null != param.getStcd() && !param.getStcd().isEmpty()) {
            stcdList = Arrays.asList(param.getStcd().split(","));
        }

        // 查询基础站信息（列头：站码:站名）
        List<ST_STBPRP_BPojo> stStbprpBList = stbprpBData.selectList(stcdList, null);
        Map<String, String> stnmMap = new HashMap<>();
        if (null != stStbprpBList) {
            for (ST_STBPRP_BPojo b : stStbprpBList) {
                if (b.getSTCD() != null) {
                    stnmMap.put(b.getSTCD(), b.getSTNM());
                }
            }
        }

        // 查询多站雨量（按 pathname 分 日/小时/累计/实时）
        List<ST_PPTN_RPojo> mList = new ArrayList<>();
        if ("DAY".equals(pathname)) {
            mList = data.queryDAYDRPList(stime, etime, ADMAUTH, stcdList);
        } else if ("HOUR".equals(pathname)) {
            mList = data.queryHOURDRPList(stime, etime, ADMAUTH, stcdList);
        } else if ("SUM".equals(pathname)) {
            mList = data.querySUMDRPList(stime, etime, ADMAUTH, stcdList);
        } else {
            mList = data.queryDRPList(stime, etime, ADMAUTH, stcdList);
        }

        Map<String, Object> map = new HashMap<>();
        List<String> stcdListnm = new ArrayList<>();
        List<Map<String, Object>> mapList = new ArrayList<>();
        // 列头：站码:站名（按传入站码顺序）
        for (String stcd : stcdList) {
            stcdListnm.add(stcd + ":" + stnmMap.getOrDefault(stcd, stcd));
        }

        if (null != mList && mList.size() > 0) {
            // 按时间分组，铺成「时间 × 站点」透视表（SUM 模式只有一行）
            List<String> finalStcdList = stcdList;
            LinkedHashMap<String, List<ST_PPTN_RPojo>> groupedByTm = mList.stream()
                    .filter(p -> p.getTM() != null)
                    .sorted(Comparator.comparing(ST_PPTN_RPojo::getTM))
                    .collect(Collectors.groupingBy(ST_PPTN_RPojo::getTM, LinkedHashMap::new, Collectors.toList()));
            groupedByTm.forEach((finaTime, listByTm) -> {
                Map<String, Object> row = new HashMap<>();
                row.put("tm", finaTime);
                Map<String, Double> stcdDrpMap = new HashMap<>();
                for (ST_PPTN_RPojo pojo : listByTm) {
                    if (pojo.getSTCD() != null && pojo.getDRP() != null) {
                        stcdDrpMap.put(pojo.getSTCD(), pojo.getDRP());
                    }
                }
                for (String stcd : finalStcdList) {
                    row.put(stcd + "drp", stcdDrpMap.getOrDefault(stcd, 0.0));
                }
                mapList.add(row);
            });
        }
        map.put("listSTCD", stcdListnm);
        map.put("list", mapList);
        JSONObject json = new JSONObject(map);
        watch.stop();
        if (mapList.size() > 0) {
            return new ResultUtils<>(json, "操作成功", true, mapList.size(), watch.getTime());
        } else {
            return new ResultUtils<>(json, "操作成功", false, mapList.size(), watch.getTime());
        }
    }

    // 水雨情关系
    @RequestMapping("/queryStationWaterRainAnalysis")
    public ResultUtils queryStationWaterRainAnalysis(@RequestBody ColumnName param) {
        StopWatch watch = new StopWatch();
        watch.start();
        Date date = new Date(new Date().getTime() - 24 * 60 * 60 * 1000);
        String stime = DateUtil.dateFormat(date, "yyyy-MM-dd HH:mm:ss"), etime = "", ADMAUTH = "", PID = "";
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        if (null != param.getPid()) {
            PID = param.getPid();
        }
        if (null != param.getStime()) {
            stime = param.getStime();
            long etimeTM = 0;
            try {
                etimeTM = dateFormat.parse(stime).getTime();
            } catch (ParseException e) {
                e.printStackTrace();
            }
            long finaletimeTM = etimeTM;
            Date etimeNew = DateUtil.addTimeToDate(new Date(finaletimeTM), "h", 24);
            etime = DateUtil.dateFormat(etimeNew, "yyyy-MM-dd HH:mm:ss");// 加一天
        }
        if (null != param.getDatasource()) {
            ADMAUTH = param.getDatasource();
        }
        String STZZ = "1", STPP = "1", STDP = "", STDD = "", STMM = "";
        List<ST_STBPRP_B_STTPPojo> sttpList = sttpData.selectList(STZZ, STPP, STDP, STDD, STMM);
        // 查询配置的站码
        List<String> stcdList = new ArrayList<>();
        if (!CommonUtills.isEmpty(PID)) {
            // 查询配置的站码
            List<ST_STBPRP_B_QUPojo> quList = quData.selectList("", "", null, PID, ADMAUTH);
            if (null != quList && quList.size() > 0) {
                for (ST_STBPRP_B_QUPojo quPojo : quList) {
                    if (null != quPojo.getSTCD()) {
                        stcdList.add(quPojo.getSTCD());
                    }
                }
            }
        } else {
            if (null != sttpList && sttpList.size() > 0) {
                for (ST_STBPRP_B_STTPPojo sttpPojo : sttpList) {
                    if (null != sttpPojo.getSTCD()) {
                        stcdList.add(sttpPojo.getSTCD());
                    }
                }
            }
        }
        // 查询基础站码信息
        List<ST_STBPRP_BPojo> stStbprpBPList = stbprpBData.selectList(stcdList, null);
        List<ST_PPTN_RPojo> mList = data.queryHOURDRPList(stime, etime, ADMAUTH, stcdList);
        List<GETRAINANDWATERPojo> dataList = new ArrayList<>();
        List<GetWaterViewNewPojo> list = viewNewServer.selectListByHisIsHouse(stcdList, stime, etime, ADMAUTH);

        long sTime = 0;
        try {
            sTime = dateFormat.parse(stime).getTime();
        } catch (ParseException e) {
            e.printStackTrace();
        }
        long finalSTime = sTime;
        Date ED3 = DateUtil.addTimeToDate(new Date(finalSTime), "h", 3);
        Date ED6 = DateUtil.addTimeToDate(new Date(finalSTime), "h", 6);
        Date ED9 = DateUtil.addTimeToDate(new Date(finalSTime), "h", 9);
        Date ED12 = DateUtil.addTimeToDate(new Date(finalSTime), "h", 12);
        Date ED24 = DateUtil.addTimeToDate(new Date(finalSTime), "h", 24);
        String ED3Str = DateUtil.dateFormat(ED3, "yyyy-MM-dd HH:mm:ss");
        String ED6Str = DateUtil.dateFormat(ED6, "yyyy-MM-dd HH:mm:ss");
        String ED9Str = DateUtil.dateFormat(ED9, "yyyy-MM-dd HH:mm:ss");
        String ED12Str = DateUtil.dateFormat(ED12, "yyyy-MM-dd HH:mm:ss");
        String ED24Str = DateUtil.dateFormat(ED24, "yyyy-MM-dd HH:mm:ss");

        if (stStbprpBPList.size() > 0) {
            for (ST_STBPRP_BPojo item : stStbprpBPList) {
                GETRAINANDWATERPojo pojo = new GETRAINANDWATERPojo();
                pojo.setSTCD(item.getSTCD());
                pojo.setSTNM(item.getSTNM());
                pojo.setLGTD(item.getLGTD());
                pojo.setLTTD(item.getLTTD());
                pojo.setTM1(stime);
                Double Z1 = 0.0;
                Double Z3 = 0.0;
                Double Z6 = 0.0;
                Double Z9 = 0.0;
                Double Z12 = 0.0;
                Double Z24 = 0.0;
                String _stcd = item.getSTCD();
                String finalStime = stime;
                // 水位
                List<GetWaterViewNewPojo> listTemp = list.stream()
                        .filter(p -> DateUtil.strToDate(p.getTM(), DateUtil.YMDHMS).getTime() == DateUtil
                                .strToDate(finalStime, DateUtil.YMDHMS).getTime() && p.getSTCD().equals(_stcd))
                        .collect(Collectors.toList());
                if (listTemp.size() > 0) {
                    Double strVal = Double.valueOf(listTemp.get(0).getUPZ());
                    pojo.setZ1(strVal);
                }
                listTemp = list.stream()
                        .filter(p -> DateUtil.strToDate(p.getTM(), DateUtil.YMDHMS).getTime() == DateUtil
                                .strToDate(ED3Str, DateUtil.YMDHMS).getTime() && p.getSTCD().equals(_stcd))
                        .collect(Collectors.toList());
                if (listTemp.size() > 0) {
                    Double strVal = Double.valueOf(listTemp.get(0).getUPZ());
                    pojo.setZ3(strVal);
                }
                listTemp = list.stream()
                        .filter(p -> DateUtil.strToDate(p.getTM(), DateUtil.YMDHMS).getTime() == DateUtil
                                .strToDate(ED6Str, DateUtil.YMDHMS).getTime() && p.getSTCD().equals(_stcd))
                        .collect(Collectors.toList());
                if (listTemp.size() > 0) {
                    Double strVal = Double.valueOf(listTemp.get(0).getUPZ());
                    pojo.setZ6(strVal);
                }
                listTemp = list.stream()
                        .filter(p -> DateUtil.strToDate(p.getTM(), DateUtil.YMDHMS).getTime() == DateUtil
                                .strToDate(ED9Str, DateUtil.YMDHMS).getTime() && p.getSTCD().equals(_stcd))
                        .collect(Collectors.toList());
                if (listTemp.size() > 0) {
                    Double strVal = Double.valueOf(listTemp.get(0).getUPZ());
                    pojo.setZ9(strVal);
                }
                listTemp = list.stream()
                        .filter(p -> DateUtil.strToDate(p.getTM(), DateUtil.YMDHMS).getTime() == DateUtil
                                .strToDate(ED12Str, DateUtil.YMDHMS).getTime() && p.getSTCD().equals(_stcd))
                        .collect(Collectors.toList());
                if (listTemp.size() > 0) {
                    Double strVal = Double.valueOf(listTemp.get(0).getUPZ());
                    pojo.setZ12(strVal);
                }
                listTemp = list.stream()
                        .filter(p -> DateUtil.strToDate(p.getTM(), DateUtil.YMDHMS).getTime() == DateUtil
                                .strToDate(ED24Str, DateUtil.YMDHMS).getTime() && p.getSTCD().equals(_stcd))
                        .collect(Collectors.toList());
                if (listTemp.size() > 0) {
                    Double strVal = Double.valueOf(listTemp.get(0).getUPZ());
                    pojo.setZ24(strVal);
                }

                // 雨量
                long finalSTime1 = sTime;
                List<ST_PPTN_RPojo> mListTemp = mList.stream().filter(j -> {
                    if (null != j.getTM()) {
                        try {
                            return dateFormat.parse(j.getTM()).after(new Date(finalSTime1))
                                    && dateFormat.parse(j.getTM()).before(ED3) && j.getSTCD().equals(_stcd);
                        } catch (ParseException e) {
                            e.printStackTrace();
                        }
                    }
                    return false;
                }).collect(Collectors.toList());
                Double DRPSum = mListTemp.stream().mapToDouble(ST_PPTN_RPojo::getDRP).sum();
                pojo.setDRP3(DRPSum);

                mListTemp = mList.stream().filter(j -> {
                    if (null != j.getTM()) {
                        try {
                            return dateFormat.parse(j.getTM()).after(new Date(finalSTime1))
                                    && dateFormat.parse(j.getTM()).before(ED6) && j.getSTCD().equals(_stcd);
                        } catch (ParseException e) {
                            e.printStackTrace();
                        }
                    }
                    return false;
                }).collect(Collectors.toList());
                DRPSum = mListTemp.stream().mapToDouble(ST_PPTN_RPojo::getDRP).sum();
                pojo.setDRP6(DRPSum);

                mListTemp = mList.stream().filter(j -> {
                    if (null != j.getTM()) {
                        try {
                            return dateFormat.parse(j.getTM()).after(new Date(finalSTime1))
                                    && dateFormat.parse(j.getTM()).before(ED9) && j.getSTCD().equals(_stcd);
                        } catch (ParseException e) {
                            e.printStackTrace();
                        }
                    }
                    return false;
                }).collect(Collectors.toList());
                DRPSum = mListTemp.stream().mapToDouble(ST_PPTN_RPojo::getDRP).sum();
                pojo.setDRP9(DRPSum);

                mListTemp = mList.stream().filter(j -> {
                    if (null != j.getTM()) {
                        try {
                            return dateFormat.parse(j.getTM()).after(new Date(finalSTime1))
                                    && dateFormat.parse(j.getTM()).before(ED12) && j.getSTCD().equals(_stcd);
                        } catch (ParseException e) {
                            e.printStackTrace();
                        }
                    }
                    return false;
                }).collect(Collectors.toList());
                DRPSum = mListTemp.stream().mapToDouble(ST_PPTN_RPojo::getDRP).sum();
                pojo.setDRP12(DRPSum);

                mListTemp = mList.stream().filter(j -> {
                    if (null != j.getTM()) {
                        try {
                            return dateFormat.parse(j.getTM()).after(new Date(finalSTime1))
                                    && dateFormat.parse(j.getTM()).before(ED24) && j.getSTCD().equals(_stcd);
                        } catch (ParseException e) {
                            e.printStackTrace();
                        }
                    }
                    return false;
                }).collect(Collectors.toList());
                DRPSum = mListTemp.stream().mapToDouble(ST_PPTN_RPojo::getDRP).sum();
                pojo.setDRP24(DRPSum);

                dataList.add(pojo);
            }
        }
        watch.stop();
        if (dataList.size() > 0) {
            return new ResultUtils<>(dataList, "操作成功", true, dataList.size(), watch.getTime());
        } else {
            return new ResultUtils<>(dataList, "操作成功", false, dataList.size(), watch.getTime());
        }
    }

    // 汛情报文
    @RequestMapping("/queryFloodSituationMessage")
    public ResultUtils queryFloodSituationMessage(@RequestBody ColumnName param) {
        StopWatch watch = new StopWatch();
        watch.start();
        Date date = new Date(new Date().getTime() - 24 * 60 * 60 * 1000);
        String stime = DateUtil.dateFormat(date, "yyyy-MM-dd HH:mm:ss"), etime = "", ADMAUTH = "", PID = "";
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        if (null != param.getPid()) {
            PID = param.getPid();
        }
        if (null != param.getStime()) {
            stime = param.getStime();
        }
        if (null != param.getEtime()) {
            etime = param.getEtime();
        }
        if (null != param.getDatasource()) {
            ADMAUTH = param.getDatasource();
        }
        String STZZ = "1", STPP = "1", STDP = "", STDD = "", STMM = "";
        List<ST_STBPRP_B_STTPPojo> sttpList = sttpData.selectList(STZZ, STPP, STDP, STDD, STMM);
        // 查询配置的站码
        List<String> stcdList = new ArrayList<>();
        if (!CommonUtills.isEmpty(PID)) {
            // 查询配置的站码
            List<ST_STBPRP_B_QUPojo> quList = quData.selectList("", "", null, PID, ADMAUTH);
            if (null != quList && quList.size() > 0) {
                for (ST_STBPRP_B_QUPojo quPojo : quList) {
                    if (null != quPojo.getSTCD()) {
                        stcdList.add(quPojo.getSTCD());
                    }
                }
            }
        } else {
            if (null != sttpList && sttpList.size() > 0) {
                for (ST_STBPRP_B_STTPPojo sttpPojo : sttpList) {
                    if (null != sttpPojo.getSTCD()) {
                        stcdList.add(sttpPojo.getSTCD());
                    }
                }
            }
        }
        // 查询基础站码信息
        List<ST_STBPRP_BPojo> stStbprpBPList = stbprpBData.selectList(stcdList, null);
        List<ST_PPTN_RPojo> mList = data.queryHOURDRPList(stime, etime, ADMAUTH, stcdList);
        List<GETMAXWATERRAINPojo> dataList = new ArrayList<>();
        List<GetWaterViewNewPojo> list = viewNewServer.selectListByHisIsTime(stcdList, stime, etime, ADMAUTH);
        long sTime = 0, eTime = 0;
        try {
            sTime = dateFormat.parse(stime).getTime();
            eTime = dateFormat.parse(etime).getTime();
        } catch (ParseException e) {
            e.printStackTrace();
        }
        long timedif = DateUtil.dateDiff(stime, etime, "yyyy-MM-dd HH:mm:ss", "d") + 1;
        if (stStbprpBPList.size() > 0) {
            for (ST_STBPRP_BPojo item : stStbprpBPList) {
                String _stcd = item.getSTCD();
                List<GetWaterViewNewPojo> listTemp = list.stream().filter(p -> p.getSTCD().equals(_stcd))
                        .collect(Collectors.toList());
                List<ST_PPTN_RPojo> mListTemp = mList.stream().filter(p -> p.getSTCD().equals(_stcd))
                        .collect(Collectors.toList());

                GETMAXWATERRAINPojo pojo = new GETMAXWATERRAINPojo();
                pojo.setSTCD(_stcd);
                pojo.setSTNM(item.getSTNM());
                if (listTemp.size() > 0) {
                    listTemp.sort((a, b) -> {
                        if (a.getUPZ() != null && b.getUPZ() != null) {
                            return (int) (Double.valueOf(b.getUPZ()) * 1000 - Double.valueOf(a.getUPZ()) * 1000);
                        }
                        return -1;
                    });
                    Double maxZ = (new BigDecimal(listTemp.get(0).getUPZ()).setScale(2, BigDecimal.ROUND_HALF_UP))
                            .doubleValue();
                    String maxZ_TM = listTemp.get(0).getTM();
                    pojo.setZ(maxZ.toString());
                    pojo.setTM(maxZ_TM);
                }

                if (mListTemp.size() > 0) {
                    mListTemp.sort((a, b) -> {
                        if (a.getDRP() != null && b.getDRP() != null) {
                            return (int) (Double.valueOf(b.getDRP()) * 1000 - Double.valueOf(a.getDRP()) * 1000);
                        }
                        return -1;
                    });
                    Double maxDrp = (new BigDecimal(mListTemp.get(0).getDRP()).setScale(1, BigDecimal.ROUND_HALF_UP))
                            .doubleValue();
                    String maxDrp_TM = mListTemp.get(0).getTM();
                    // 累计降雨
                    Double DRPSum = mListTemp.stream().mapToDouble(ST_PPTN_RPojo::getDRP).sum();
                    pojo.setDRP(DRPSum);// 累计降雨
                    pojo.setMAX_HDRP(maxDrp);// 小时最大降雨量
                    pojo.setMAX_HTM(maxDrp_TM);// 小时最大降雨量时段

                    double maxDdrp = 0;
                    String maxDDrp_TM = "";
                    for (int i = 0; i < timedif; i++) {
                        int finalI = i;
                        long finalSTime = sTime;
                        Date _stm = DateUtil.addTimeToDate(new Date(finalSTime), "d", finalI);
                        Date _etm = DateUtil.addTimeToDate(new Date(finalSTime), "d", finalI + 1);
                        try {
                            _stm = dateFormat.parse(DateUtil.dateFormat(_stm, "yyyy-MM-dd 08:00:00"));
                            _etm = dateFormat.parse(DateUtil.dateFormat(_etm, "yyyy-MM-dd 08:00:00"));
                        } catch (ParseException e) {
                            e.printStackTrace();
                        }
                        Date final_stm = _stm;
                        Date final_etm = _etm;
                        List<ST_PPTN_RPojo> mListTempDan = mList.stream().filter(j -> {
                            if (null != j.getTM()) {
                                try {
                                    return dateFormat.parse(j.getTM()).after(final_stm)
                                            && dateFormat.parse(j.getTM()).before(final_etm);
                                } catch (ParseException e) {
                                    e.printStackTrace();
                                }
                            }
                            return false;
                        }).collect(Collectors.toList());
                        Double DDRPSum = mListTempDan.stream().mapToDouble(ST_PPTN_RPojo::getDRP).sum();
                        if (maxDdrp < DDRPSum) {
                            maxDdrp = DDRPSum;
                            maxDDrp_TM = DateUtil.dateFormat(final_stm, "yyyy-MM-dd");
                        }
                    }
                    pojo.setMAX_DDRP(maxDdrp);// 日最大降雨量
                    pojo.setMAX_DTM(maxDDrp_TM);// 日最大降雨量时间
                }
                dataList.add(pojo);
            }
        }
        watch.stop();
        if (dataList.size() > 0) {
            return new ResultUtils<>(dataList, "操作成功", true, dataList.size(), watch.getTime());
        } else {
            return new ResultUtils<>(dataList, "操作成功", false, dataList.size(), watch.getTime());
        }
    }

    @RequestMapping("/selectListHourly")
    public ResultUtils selectListHourly(@RequestBody ColumnName param) {
        StopWatch watch = new StopWatch();
        watch.start();
        List<ST_PSTAT_RPojo> listData = new ArrayList<>();
        String stimes = "", etimes = "", pathname = "1";
        List<String> stcdList = new ArrayList<>();
        if (null != param.getStcd() && !param.getStcd().equals("")) {
            stcdList = Arrays.asList(param.getStcd().split(","));
        }
        if (null != param.getStime()) {
            stimes = param.getStime();
        }
        if (null != param.getEtime()) {
            etimes = param.getEtime();
        }
        if (null != param.getPathname()) {
            pathname = param.getPathname();
        }
        List<ST_PPTN_RPojo> userData = data.selectListHourly(stcdList, stimes, etimes);
        watch.stop();
        if (userData.size() > 0) {
            return new ResultUtils<>(userData, "操作成功", true, userData.size(), watch.getTime());
        } else {
            return new ResultUtils<>(userData, "操作成功", false, userData.size(), watch.getTime());
        }
    }

    @RequestMapping("/selectListHourlyArea")
    public ResultUtils selectListHourlyArea(@RequestBody ColumnName param) {
        StopWatch watch = new StopWatch();
        watch.start();
        List<ST_PSTAT_RPojo> listData = new ArrayList<>();
        String stimes = "", etimes = "", pathname = "1";
        List<String> stcdList = new ArrayList<>();
        if (!CommonUtills.isEmpty(param.getPid())) {
            // 查询配置的站码
            List<ST_STBPRP_B_QUPojo> quList = quData.selectList("", null, null, param.getPid(), null);
            quList.stream()
                    .map(ST_STBPRP_B_QUPojo::getSTCD) // 提取 STCD
                    .filter(Objects::nonNull) // 过滤掉 null 值
                    .forEach(stcdList::add); // 添加到列表
        } else {
            stcdList = Arrays.asList(param.getStcd().split(","));
        }
        if (null != param.getStime()) {
            stimes = param.getStime();
        }
        if (null != param.getEtime()) {
            etimes = param.getEtime();
        }
        List<ST_PPTN_RPojo> userData = data.selectListHourlyArea(stcdList, stimes, etimes);
        watch.stop();
        if (userData.size() > 0) {
            return new ResultUtils<>(userData, "操作成功", true, userData.size(), watch.getTime());
        } else {
            return new ResultUtils<>(userData, "操作成功", false, userData.size(), watch.getTime());
        }
    }

    @RequestMapping("/selectListHourlyAreaYB")
    public ResultUtils selectListHourlyAreaYB(@RequestBody ColumnName param) {
        StopWatch watch = new StopWatch();
        watch.start();
        List<ST_PSTAT_RPojo> listData = new ArrayList<>();
        String stimes = "", etimes = "", pathname = "1";
        List<String> stcdList = new ArrayList<>();
        if (!CommonUtills.isEmpty(param.getPid())) {
            // 查询配置的站码
            List<ST_STBPRP_B_QUPojo> quList = quData.selectList("", null, null, param.getPid(), null);
            quList.stream()
                    .map(ST_STBPRP_B_QUPojo::getSTCD) // 提取 STCD
                    .filter(Objects::nonNull) // 过滤掉 null 值
                    .forEach(stcdList::add); // 添加到列表
        } else {
            stcdList = Arrays.asList(param.getStcd().split(","));
        }
        if (null != param.getStime()) {
            stimes = param.getStime();
        }
        if (null != param.getEtime()) {
            etimes = param.getEtime();
        }
        int hours = 6;
        if (param.getPathname() != null) {
            hours = Integer.parseInt(param.getPathname());
        }
        List<ST_PPTN_RPojo> userData = data.selectListHourlyArea(stcdList, stimes, etimes);

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        LocalDateTime ldt = LocalDateTime.parse(etimes, formatter);
        ZonedDateTime zdt = ldt.atZone(ZoneId.systemDefault());
        ZonedDateTime resultZdt = zdt.plusHours(hours);
        String resultStrE = resultZdt.format(formatter);
        String rlstime = zdt.minusHours(48).format(formatter);

        List<Tz_watersheddataPojo> listYB = tzWatersheddataData.selectListLast(etimes, resultStrE, Arrays.asList("48"),
                "上海气象台");
        Map<String, Double> averageMap = listYB.stream()
                .collect(Collectors.groupingBy(
                        Tz_watersheddataPojo::getFTM, // 1. 分组键
                        LinkedHashMap::new, // 2. 【关键修改】指定使用 LinkedHashMap
                        Collectors.averagingDouble(Tz_watersheddataPojo::getDRP) // 3. 下游收集器
                ));
        for (Map.Entry<String, Double> entry : averageMap.entrySet()) {
            String ftm = entry.getKey(); // 获取时间
            Double avgDrp = entry.getValue(); // 获取平均雨量
            avgDrp = Math.round(avgDrp * 10) / 10.0;
            ST_PPTN_RPojo pojo = new ST_PPTN_RPojo();
            pojo.setTM(ftm);
            pojo.setDYP(avgDrp);
            userData.add(pojo);
        }
        watch.stop();
        if (userData.size() > 0) {
            return new ResultUtils<>(userData, "操作成功", true, userData.size(), watch.getTime());
        } else {
            return new ResultUtils<>(userData, "操作成功", false, userData.size(), watch.getTime());
        }
    }

    // 5分钟，小时，日水雨情
    @RequestMapping("/querySWDRPDANZHANList")
    public ResultUtils querySWDRPDANZHANList(@RequestBody ColumnName param) {
        StopWatch watch = new StopWatch();
        watch.start();
        Date date = new Date(new Date().getTime() - 24 * 60 * 60 * 1000);
        String stcd = "", stime = DateUtil.dateFormat(date, "yyyy-MM-dd HH:mm:ss"), etime = "", PID = "", ADMAUTH = "",
                STNM = "", pathname = "";

        if (null != param.getStime()) {
            stime = param.getStime();
        }
        if (null != param.getEtime()) {
            etime = param.getEtime();
        }
        if (null != param.getDatasource()) {
            ADMAUTH = param.getDatasource();
        }
        if (!CommonUtills.isEmpty(param.getPathname())) {
            pathname = param.getPathname();
        }
        List<String> stcdList = new ArrayList<>();
        if (null != param.getStcd()) {
            stcdList = Arrays.asList(param.getStcd().split(","));
        }
        List<ST_PPTN_RPojo> mList = new ArrayList<>();
        List<GetWaterViewNewPojo> list = new ArrayList<>();
        if (pathname.equals("DAY")) {
            list = server.selectListByHisIsDay(stcdList, stime, etime, ADMAUTH);
            mList = data.queryDAYDRPList(stime, etime, ADMAUTH, stcdList);
        } else if (pathname.equals("HOUR")) {
            list = server.selectListByHisIsHouse(stcdList, stime, etime, ADMAUTH);
            mList = data.queryHOURDRPList(stime, etime, ADMAUTH, stcdList);
        } else if (pathname.equals("SUM")) {
            mList = data.querySUMDRPList(stime, etime, ADMAUTH, stcdList);
        } else {
            mList = data.queryDRPList(stime, etime, ADMAUTH, stcdList);
            list = server.selectListByHisIsTime(stcdList, stime, etime, ADMAUTH);
        }
        List<ST_PPTN_RPojo> finalMList = mList;
        List<GetWaterViewNewPojo> listNew = new ArrayList<>();
        list.forEach(u -> {
            GetWaterViewNewPojo pojo = u;
            List<ST_PPTN_RPojo> mListT = finalMList.stream()
                    .filter(p -> p.getSTCD().equals(u.getSTCD()) && p.getTM().equals(u.getTM())).collect(toList());
            if (mListT.size() > 0) {
                pojo.setDRP(mListT.get(0).getDRP());
            }
            listNew.add(pojo);
        });
        watch.stop();
        if (listNew.size() > 0) {
            return new ResultUtils<>(listNew, "操作成功", true, listNew.size(), watch.getTime());
        } else {
            return new ResultUtils<>(listNew, "操作成功", false, listNew.size(), watch.getTime());
        }
    }

    // 一个水位站，一个雨量站
    @RequestMapping("/querySWDRPDANZHANListSYL")
    public ResultUtils querySWDRPDANZHANListSYL(@RequestBody ColumnName param) {
        StopWatch watch = new StopWatch();
        watch.start();
        Date date = new Date(new Date().getTime() - 24 * 60 * 60 * 1000);
        String stcd = "", stime = DateUtil.dateFormat(date, "yyyy-MM-dd HH:mm:ss"), etime = "", PID = "", ADMAUTH = "",
                STNM = "", pathname = "";

        if (null != param.getStime()) {
            stime = param.getStime();
        }
        if (null != param.getEtime()) {
            etime = param.getEtime();
        }
        if (null != param.getDatasource()) {
            ADMAUTH = param.getDatasource();
        }
        if (!CommonUtills.isEmpty(param.getPathname())) {
            pathname = param.getPathname();
        }
        List<String> stcdListSW = new ArrayList<>();
        List<String> stcdList = new ArrayList<>();
        if (null != param.getStcd()) {
            stcdListSW = Arrays.asList(param.getStcd().split(",")[0]);
            stcdList = param.getStcd().split(",").length >= 2 ? Arrays.asList(param.getStcd().split(",")[1])
                    : Arrays.asList("aaaaaaaaaaaaaa");
        }
        List<ST_PPTN_RPojo> mList = new ArrayList<>();
        List<GetWaterViewNewPojo> list = new ArrayList<>();
        if (pathname.equals("DAY")) {
            list = server.selectListByHisIsDay(stcdListSW, stime, etime, ADMAUTH);// 水位
            mList = data.queryDAYDRPList(stime, etime, ADMAUTH, stcdList);
        } else if (pathname.equals("HOUR")) {
            list = server.selectListByHisIsHouse(stcdListSW, stime, etime, ADMAUTH);// 水位
            mList = data.queryHOURDRPList(stime, etime, ADMAUTH, stcdList);
        } else if (pathname.equals("SUM")) {
            mList = data.querySUMDRPList(stime, etime, ADMAUTH, stcdList);
        } else {
            list = server.selectListByHisIsTime(stcdListSW, stime, etime, ADMAUTH);// 水位
            mList = data.queryDRPList(stime, etime, ADMAUTH, stcdList);
        }
        List<ST_PPTN_RPojo> finalMList = mList;
        List<GetWaterViewNewPojo> listNew = new ArrayList<>();
        list.forEach(u -> {
            GetWaterViewNewPojo pojo = u;
            List<ST_PPTN_RPojo> mListT = finalMList.stream()
                    .filter(p -> p.getTM().equals(u.getTM())).collect(toList());
            if (mListT.size() > 0) {
                pojo.setDRP(mListT.get(0).getDRP());
            }
            listNew.add(pojo);
        });
        watch.stop();
        if (listNew.size() > 0) {
            return new ResultUtils<>(listNew, "操作成功", true, listNew.size(), watch.getTime());
        } else {
            return new ResultUtils<>(listNew, "操作成功", false, listNew.size(), watch.getTime());
        }
    }

    @RequestMapping("/getRainDashboard")
    public ResultUtils getRainDashboard(@RequestBody ColumnName param) {
        StopWatch watch = new StopWatch();
        watch.start();
        Map<String, Object> result = new HashMap<>();

        String stime = "", etime = "";
        if (param.getStime() != null) {
            stime = param.getStime();
        }
        if (param.getEtime() != null) {
            etime = param.getEtime();
        }
        List<ST_PPTN_RPojo> mList = data.selectListMinuArea(null, stime, etime);

        // 1. 计算滑动时段雨量 (1h, 3h, 6h, 12h, 24h)
        result.put("rain_1h", calculateEventRainMinute(60, mList, param.getEtime()));
        result.put("rain_3h", calculateEventRainMinute(180, mList, param.getEtime()));
        result.put("rain_6h", calculateEventRainMinute(360, mList, param.getEtime()));
        result.put("rain_12h", calculateEventRainMinute(720, mList, param.getEtime()));
        result.put("rain_24h", calculateEventRainMinute(1440, mList, param.getEtime()));

        // 2. 计算场次雨量 (通过 Java 逻辑分析最近的数据)
        // BigDecimal eventRain = calculateEventRain(stcd,param.getEtime());
        // result.put("rain_event", format(eventRain));

        // return result;
        watch.stop();
        if (result.size() > 0) {
            return new ResultUtils<>(result, "操作成功", true, result.size(), watch.getTime());
        } else {
            return new ResultUtils<>(result, "操作成功", false, result.size(), watch.getTime());
        }
    }

    private double calculateEventRainMinute(int minute, List<ST_PPTN_RPojo> mList, String etime) {
        // 1. 定义日期时间格式
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        // 2. 将字符串解析为 LocalDateTime 对象，处理日期和日期时间两种格式
        LocalDateTime dateTime;
        if (etime.length() <= 10) {
            dateTime = LocalDateTime.parse(etime + " 00:00:00", formatter);
        } else {
            dateTime = LocalDateTime.parse(etime, formatter);
        }

        // 3. 减去 60 分钟
        LocalDateTime newDateTime = dateTime.minusMinutes(minute);

        // 4. 格式化回字符串
        String newEtime = newDateTime.format(formatter);

        // 将边界时间字符串解析为 LocalDateTime 对象
        LocalDateTime startTime = LocalDateTime.parse(newEtime, formatter);
        LocalDateTime endTime;
        if (etime.length() <= 10) {
            endTime = LocalDateTime.parse(etime + " 00:00:00", formatter);
        } else {
            endTime = LocalDateTime.parse(etime, formatter);
        }

        // 使用 Stream API 进行过滤
        List<ST_PPTN_RPojo> filteredList = mList.stream()
                // 1. 过滤掉 TM 为空的数据，防止空指针异常
                .filter(pojo -> pojo.getTM() != null && !pojo.getTM().isEmpty())
                // 2. 解析 TM 并判断是否在 [newEtime, etime] 范围内
                .filter(pojo -> {
                    LocalDateTime tmTime = LocalDateTime.parse(pojo.getTM(), formatter);
                    // 大于等于 startTime 且 小于等于 endTime
                    return !tmTime.isBefore(startTime) && !tmTime.isAfter(endTime);
                })
                // 3. 收集为新的 List
                .collect(Collectors.toList());

        // 计算 filteredList 中 DRP 的总和
        double totalDrp = filteredList.stream()
                // 过滤掉 DRP 为 null 的数据，避免空指针异常
                .filter(pojo -> pojo.getDRP() != null)
                // 将对象流映射为 Double 类型的流
                .mapToDouble(ST_PPTN_RPojo::getDRP)
                // 求和
                .sum();
        // 使用 HALF_UP 模式四舍五入保留1位小数
        totalDrp = new BigDecimal(totalDrp)
                .setScale(1, RoundingMode.HALF_UP)
                .doubleValue();
        return totalDrp;
    }

    // 32个代表站当前场次雨量
    @RequestMapping("/getEventRain32")
    public ResultUtils getEventRain32(@RequestBody ColumnName param) {
        StopWatch watch = new StopWatch();
        watch.start();
        List<ST_PPTN_RPojo> result = new ArrayList<>();

        String stime = "", etime = "", PID = "";
        if (param.getStime() != null) {
            stime = param.getStime();
        }
        if (param.getEtime() != null) {
            etime = param.getEtime();
        }
        if (param.getPid() != null) {
            PID = param.getPid();
        } else {
            return new ResultUtils<>(result, "操作失败:必传参数不能为空", false, 0, watch.getTime());
        }
        List<ST_STBPRP_B_QUPojo> quList = quData.selectList("", "", null, PID, null);
        List<String> stcdList = quList.stream().map(ST_STBPRP_B_QUPojo::getSTCD).collect(Collectors.toList());
        List<ST_PPTN_RPojo> mList = data.queryHOURDRPList(stime, etime, null, stcdList);
        List<ST_RAINSTORMFREQUENCY_RPojo> historyList = stormData.selectList(null, null, null);
        quList.forEach(item -> {
            List<ST_PPTN_RPojo> mListT = mList.stream().filter(o -> o.getSTCD().equals(item.getSTCD()))
                    .collect(Collectors.toList());
            EventRainResult reRainResult = RainfallAnalyzer.analyzeEventRain(mListT);
            ST_PPTN_RPojo pojo = new ST_PPTN_RPojo();
            pojo.setSTCD(item.getSTCD());
            pojo.setSTNM(item.getSTNM());
            pojo.setDYP(reRainResult == null ? 0 : reRainResult.eventRain.doubleValue());
            pojo.setDRP(reRainResult == null ? 0 : reRainResult.max24hRain.doubleValue());

            // 查询历史场次数据，计算每个站的场次排名
            List<ST_RAINSTORMFREQUENCY_RPojo> historyListT = historyList.stream()
                    .filter(o -> o.getSTCD().equals(item.getSTCD())).collect(Collectors.toList());
            if (historyListT != null && !historyListT.isEmpty()) {
                int rank = 1;
                for (ST_RAINSTORMFREQUENCY_RPojo history : historyList) {
                    if (history.getDRP() != null && pojo.getDRP() != null && history.getDRP() > pojo.getDRP()) {
                        rank++;
                    }
                }
                pojo.setRANK(rank);
                pojo.setSTORMTOTAL(historyListT.size());
            } else {
                pojo.setRANK(1); // 无历史记录，默认为第1
                pojo.setSTORMTOTAL(0);
            }
            result.add(pojo);
        });
        watch.stop();
        if (result.size() > 0) {
            // 按雨量倒序排序
            result.sort(
                    Comparator.comparing(ST_PPTN_RPojo::getDRP, Comparator.nullsLast(Double::compareTo)).reversed());

            return new ResultUtils<>(result, "操作成功", true, result.size(), watch.getTime());
        } else {
            return new ResultUtils<>(result, "操作成功", false, result.size(), watch.getTime());
        }
    }

    /**
     * 历史雨量数据补录接口
     * 传入开始和结束时间，对 st_pptn_r 表中缺失的数据插入，已存在的数据更新雨量值
     *
     * 请求参数：
     * stime: 开始时间 yyyy-MM-dd HH:mm:ss (必填)
     * etime: 结束时间 yyyy-MM-dd HH:mm:ss (必填)
     * stcd: 站点列表，逗号分隔 (选填，不传则补全部雨量站)
     *
     * 返回：
     * fetchedCount: 从源系统拉取的总记录数
     * affectedCount: 实际写入的记录数
     * stationCount: 处理的站点数
     * errors: 错误列表
     * elapsedMs: 耗时毫秒
     */
    @RequestMapping("/repairHistoryPptn")
    public Map<String, Object> repairHistoryPptn(@RequestBody ColumnName param) {
        StopWatch watch = new StopWatch();
        watch.start();

        String stime = param.getStime();
        String etime = param.getEtime();
        List<String> stcdList = new ArrayList<>();
        if (param.getStcd() != null && !param.getStcd().isEmpty()) {
            stcdList = Arrays.asList(param.getStcd().split(","));
        }

        // 参数校验
        if (stime == null || stime.isEmpty() || etime == null || etime.isEmpty()) {
            return commonUtills.returnJson("repair", -1, "开始时间和结束时间不能为空");
        }

        Map<String, Object> result = tongbuServer.repairHistoryPptnData(stime, etime, stcdList);

        watch.stop();
        result.put("elapsedMs", watch.getTime());
        return commonUtills.returnJson("repair",
                (Integer) result.get("affectedCount"), result);
    }

    @RequestMapping("/selectListSL323NoLimit")
    public ResultUtils selectListSL323NoLimit(@RequestBody ColumnName param) {
        StopWatch watch = new StopWatch();
        watch.start();

        String stime = param.getStime();
        String etime = param.getEtime();
        List<String> stcdList = new ArrayList<>();
        if (param.getStcd() != null && !param.getStcd().isEmpty()) {
            stcdList = Arrays.asList(param.getStcd().split(","));
        }
        List<ST_PPTN_RPojo> result = data.selectListSL323NoLimit(stcdList, stime, etime);
        watch.stop();
        if (result.size() > 0) {
            return new ResultUtils<>(result, "操作成功", true, result.size(), watch.getTime());
        } else {
            return new ResultUtils<>(result, "操作成功", false, result.size(), watch.getTime());
        }
    }

    /**
     * 多时段最大滑动雨量统计
     * 统计各站点 60min/3h/6h/12h/24h 滑动窗口最大累计雨量
     */
    @RequestMapping("/queryMaxSlidingRainfall")
    public ResultUtils queryMaxSlidingRainfall(@RequestBody ColumnName param) {
        StopWatch watch = new StopWatch();
        watch.start();

        String stime = "", etime = "", PID = "";
        List<String> pidList = new ArrayList<>();

        if (null != param.getStime()) {
            stime = param.getStime();
        }
        if (null != param.getEtime()) {
            etime = param.getEtime();
        }
        if (null != param.getPid()) {
            PID = param.getPid();
            pidList = Arrays.asList(PID.split(","));
        }

        if (CommonUtills.isEmpty(stime) || CommonUtills.isEmpty(etime)) {
            watch.stop();
            return new ResultUtils<>(null, "时间范围无效", false, 0, watch.getTime());
        }
        if (stime.compareTo(etime) >= 0) {
            watch.stop();
            return new ResultUtils<>(null, "时间范围无效", false, 0, watch.getTime());
        }

        if (CommonUtills.isEmpty(PID)) {
            watch.stop();
            return new ResultUtils<>(null, "PID不能为空", false, 0, watch.getTime());
        }

        // 1. PID → STCD 列表
        List<ST_STBPRP_B_QUPojo> quList = quData.queryList(null, null, null, pidList);
        if (quList == null || quList.isEmpty()) {
            watch.stop();
            return new ResultUtils<>(null, "未找到对应站点", false, 0, watch.getTime());
        }

        List<String> stcdList = new ArrayList<>();
        for (ST_STBPRP_B_QUPojo quPojo : quList) {
            if (null != quPojo.getSTCD()) {
                stcdList.add(quPojo.getSTCD());
            }
        }

        if (stcdList.isEmpty()) {
            watch.stop();
            return new ResultUtils<>(null, "未找到对应站点", false, 0, watch.getTime());
        }

        System.out.println("=== queryMaxSlidingRainfall 开始 ===");
        System.out.println("stime=" + stime + ", etime=" + etime + ", pid=" + PID);
        System.out.println("解析到站点数: " + stcdList.size());

        // 2. 分批并行查询 5 分钟级雨量数据
        // 大量站码的 IN 子句在 DM 数据库中索引 seek 合并开销大，
        // 拆成每批 50 个站并行查询，总耗时 = 单批耗时（约 1/N）
        long dbStart = System.currentTimeMillis();
        int batchSize = 50;
        List<List<String>> batches = new ArrayList<>();
        for (int i = 0; i < stcdList.size(); i += batchSize) {
            batches.add(stcdList.subList(i, Math.min(i + batchSize, stcdList.size())));
        }
        System.out.println("分批数: " + batches.size() + " (每批" + batchSize + "站)");

        // lambda 要求 effectively final，提前捕获
        final String finalStime = stime;
        final String finalEtime = etime;
        List<ST_PPTN_RPojo> rainData = batches.parallelStream()
                .flatMap(batch -> data.selectListByTimeNull(batch, finalStime, finalEtime, null).stream())
                .collect(Collectors.toList());
        long dbEnd = System.currentTimeMillis();
        System.out.println("分批并行查询 耗时: " + (dbEnd - dbStart) + "ms, 返回记录数: "
                + (rainData != null ? rainData.size() : 0));

        // 3. 查询站点基础信息
        List<ST_STBPRP_BPojo> stationInfoList = stbprpBData.selectList(stcdList, null);

        // 4. 执行滑动窗口计算（60min用5分钟数据，3h/6h/12h/24h用5分钟内存聚合的小时数据）
        long calcStart = System.currentTimeMillis();
        MaxRainResultPojo result = pptnServer.calculateMaxSlidingRain(rainData, stationInfoList, stime, etime);
        long calcEnd = System.currentTimeMillis();
        System.out.println("滑动窗口计算 耗时: " + (calcEnd - calcStart) + "ms");

        System.out.println("=== queryMaxSlidingRainfall 结束, 总耗时: " + watch.getTime() + "ms ===");

        watch.stop();
        if (result != null) {
            return new ResultUtils<>(result, "操作成功", true, 0, watch.getTime());
        } else {
            return new ResultUtils<>(null, "操作成功", false, 0, watch.getTime());
        }
    }
}
