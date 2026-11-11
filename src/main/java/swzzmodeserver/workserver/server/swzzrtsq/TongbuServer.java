package swzzmodeserver.workserver.server.swzzrtsq;

import io.swagger.models.auth.In;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import swzzmodeserver.tools.CommonUtills;
import swzzmodeserver.tools.DataTransformUtil;
import swzzmodeserver.tools.DateUtil;
import swzzmodeserver.tools.WindUtil;
import swzzmodeserver.tools.javalog;
import swzzmodeserver.workserver.data.swzzdata.EmergencyResponseInfoData;
import swzzmodeserver.workserver.data.swzzflood.RTSQData;
import swzzmodeserver.workserver.data.swzzqxsj.St_areatide_rybData;
import swzzmodeserver.workserver.data.share.ShareST_WAS_RData;
import swzzmodeserver.workserver.data.zongzhan.ZongzhanYjxyData;
import swzzmodeserver.workserver.data.swzzrtsq.*;
import swzzmodeserver.workserver.data.swzzwater.ST_GATE_RData;
import swzzmodeserver.workserver.data.wds.RTEVData;
import swzzmodeserver.workserver.data.wds.TSDBData;
import swzzmodeserver.workserver.pojo.swzzmode.ES_ZHANDIANDATAPojo;
import swzzmodeserver.workserver.pojo.share.ShareST_WAS_RPojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.*;
import swzzmodeserver.workserver.pojo.swzzrtsq.ChuLaoBengZhaResponse.GateWasData;
import swzzmodeserver.workserver.pojo.swzzrtsq.ChuLaoBengZhaResponse.ResultItem;
import swzzmodeserver.workserver.pojo.swzzdata.EmergencyResponseInfoPojo;
import swzzmodeserver.workserver.pojo.swzzflood.ST_WAS_RPojo;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;

import com.google.common.util.concurrent.ThreadFactoryBuilder;
import lombok.Data;

@Service
public class TongbuServer {
    @Autowired
    private RTSQST_PPTN_RData data;
    @Autowired
    private RTSQST_STBPRP_BData rtsqstStbprpBData;

    @Autowired
    private RTSQData rtsqData;

    @Autowired
    private ST_RIVER_RData stRiverRData;

    @Autowired
    private RTSQST_TIDE_RData stTideRData;

    @Autowired
    private RTSQST_STBPRP_B_STCDData rtsqstStbprpBStcdData;

    @Autowired
    private RTSQST_PPTN_RData rtsqstPptnRData;

    @Autowired
    private ST_FLOW_RData stFlowRData;

    @Autowired
    private ST_VEL_RData stVelRData;

    @Autowired
    private ST_WDWV_RData stWdwvRData;

    @Autowired
    private RTEVData rtevData;

    @Autowired
    private TSDBData tsdbData;

    @Autowired
    private St_areatide_rybData stAreatideRybData;

    @Autowired
    private CommonUtills commonUtills;

    @Autowired
    private DataTransformUtil transformUtil;

    @Value("${spring.server.tongbutm}")
    private String tongbutm;

    @Autowired
    private shuiwupingServer shuiwupingServer;

    @Autowired
    private shuizhaServer shuizhaServer;

    @Autowired
    private RTSQST_GATE_RNEWData rtsqstGateRnewData;
    @Autowired
    private RTSQST_GATE_RData rtsqstGateRData;

    @Autowired
    private RTSQST_WAS_RData rtsqstWasRData;

    @Autowired
    private ShareST_WAS_RData shareST_WAS_RData;

    @Autowired
    private ZongzhanYjxyData zongzhanYjxyData;

    @Autowired
    private Executor syncTaskExecutor;

    @Autowired
    private EmergencyResponseInfoData emergencyResponseInfoData;

    @Value("${file.path.templatefilepath}")
    private String filePathName;

    // 按 mtype+type 细粒度并发防护：同一数据源+同一数据类型不重复执行
    private final ConcurrentHashMap<String, AtomicBoolean> syncRunningMap = new ConcurrentHashMap<>();

    // 同步总接口
    public Integer SyncData(String mtype, String type, List<String> listStcd) {
        // 组合键：数据源 + 数据类型，确保同一种同步任务不会重复执行
        String lockKey = mtype + ":" + type;
        AtomicBoolean running = syncRunningMap.computeIfAbsent(lockKey, k -> new AtomicBoolean(false));
        if (!running.compareAndSet(false, true)) {
            new javalog().writelog("SyncData 正在执行中，跳过本次调用: " + lockKey, filePathName);
            System.out.println("SyncData 正在执行中，跳过本次调用: " + lockKey);
            return 0;
        }
        int rows = 0;
        try {
            List<V_ST_STBPRP_BTZDto> listItemData = new ArrayList<>();
            List<String> typeList = Arrays.asList(type.split(","));
            switch (mtype) {
                case "上海水文总站":
                case "市气象局":
                    listItemData = rtsqstStbprpBData.GetSyncSTCD(listStcd, typeList, "1", Arrays.asList(mtype));
                    rows = SyncRealData(listItemData);
                    break;
                case "水利部太湖局":
                case "水利部报汛":
                case "水利部":
                case "自然资源部东海局":
                case "上海海事局":
                    List<String> sourceList = Arrays.asList("水利部太湖局,水利部报汛,水利部,上海海事局,自然资源部东海局".split(","));
                    listItemData = rtsqstStbprpBData.GetSyncSTCD(listStcd, typeList, "1", sourceList);
                    rows = SyncRealDataSWPT(listItemData);// 水务平台接数据
                    break;
                case "水利中心":
                    new javalog().writelog("进入主服务SynchronizeData接口：" + mtype, filePathName, "SWZZServiceGate");
                    listItemData = rtsqstStbprpBData.GetSyncSTCD(listStcd, typeList, "1", Arrays.asList(mtype));
                    new javalog().writelog("【水闸】listItemData的长度是：" + listItemData.size(), filePathName,
                            "SWZZServiceGate");
                    System.out.println("【水闸】listItemData的长度是：" + listItemData.size());
                    rows = SyncRealDataGate(listItemData);
                    new javalog().writelog("SyncRealDataGate的返回值是：" + rows, filePathName, "SWZZServiceGate");
                    // updateSt_gate_rNewAll();// 更新最新表
                    break;
                case "市排水中心":
                    new javalog().writelog("进入主服务SyncRealDataGateBeng接口：" + mtype, filePathName, "SWZZServiceGate");
                    listItemData = rtsqstStbprpBData.GetSyncSTCD(listStcd, typeList, "1", Arrays.asList(mtype));
                    new javalog().writelog("【市政泵站】listItemData的长度是：" + listItemData.size(), filePathName,
                            "SWZZServiceGate");
                    rows = SyncRealDataGateBeng(listItemData);
                    new javalog().writelog("SyncRealDataGateBeng的返回值是：" + rows, filePathName, "SWZZServiceGate");
                    // updateSt_gate_rNewAll();// 更新最新表
                default:
                    break;
            }
        } finally {
            running.set(false);
        }
        return rows;
    }

    // 上海水文总站（南瑞遥测库）：水位、雨量
    private Integer SyncRealData(List<V_ST_STBPRP_BTZDto> listItem) {
        Integer rows = 0;
        String stcd = "", tm = "", stnm = "", tab = "";
        for (V_ST_STBPRP_BTZDto model : listItem) {
            stcd = model.getAdmauth();
            tm = model.getTm();
            stnm = model.getStnm();
            tab = model.getTab();
            if (tm == null || tm.isEmpty()) {
                tm = tongbutm;
            }
            List<String> stcdList = Arrays.asList(stcd.split(","));
            if (model.getType().equals("1"))// 水位
            {
                new javalog().writelog("进入主服务SyncRealData接口，开始同步水位数据：" + stcd, filePathName);
                // 查询
                // List<ST_WAS_RPojo> st_was_r = rtsqData.GetWaterData(tm, null, stcdList,
                // null);//达梦库
                List<ST_WAS_RPojo> st_was_r = rtevData.GetWaterData(stcdList, tm);// wds 老水情库
                st_was_r = st_was_r.stream().filter(item -> {
                    try {
                        double upzValue = Double.parseDouble(item.getUPZ());
                        return upzValue < 15 && upzValue > -15;
                    } catch (Exception e) {
                        // 如果 getUPZ() 为空或非数字，则过滤掉该条数据
                        return false;
                    }
                }).collect(Collectors.toList());

                new javalog().writelog("st_was_r数据长度：" + st_was_r.size(), filePathName);
                if (tab.equals("st_river_r")) {// 河道水位
                    List<ST_RIVER_RPojo> listR = SyncWaterDataToListRiver(st_was_r, model);
                    if (listR.size() > 0) {
                        // 插入操作
                        try {
                            rows += stRiverRData.insertAll(listR);
                        } catch (Exception e) {
                            // TODO: handle exception
                            new javalog().writelog("同步水位报错：" + e.getMessage() + ",listR内容：" + listR, filePathName);
                        }

                        // if (rows > 0) {
                        // 更新最新时间
                        UpdateWaterData(tab, model.getType(), model.getStcd());
                        new javalog().writelog("更新" + model.getStnm() + "站最新时间", filePathName);
                        // }
                    }
                } else if (tab.equals("st_tide_r")) {// 潮位站
                    List<ST_TIDE_RPojo> listR = SyncWaterDataToListTide(st_was_r, model);
                    if (listR.size() > 0) {
                        // 插入操作
                        rows += stTideRData.insertAll(listR);
                        // if (rows > 0) {
                        // 更新最新时间
                        UpdateWaterData(tab, model.getType(), model.getStcd());
                        new javalog().writelog("更新" + model.getStnm() + "站【水位】最新时间", filePathName);
                        // }
                    }
                } else if (tab.equals("st_was_r")) {// 堰闸水文站
                } else if (tab.equals("st_pump_r")) {// 泵站
                } else if (tab.equals("st_rsvr_r")) {// 水库
                }

                new javalog().writelog(model.getStnm() + "站入库水位数据长度：" + rows, filePathName);
            } else if (model.getType().equals("2"))// 雨量
            {
                new javalog().writelog("进入主服务SyncRealData接口，开始同步雨量数据：" + stcd, filePathName, "SWZZServiceYL");
                List<ST_PPTN_RPojo> listPptn = new ArrayList<>();
                if (model.getSource().equals("上海水文总站")) {
                    listPptn = getRTSQ_5MINXZYL(stcdList, tm, null, model.getStcd());
                } else if (model.getSource().equals("市气象局")) {
                    DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
                    String etime = LocalDateTime.parse(tm, formatter).plusDays(3).format(formatter);// 加三天

                    new javalog().writelog(model.getStnm() + "站【市气象局雨量】开始查询：" + tm + "至" + etime, filePathName,
                            "SWZZServiceYL");

                    listPptn = rtsqstPptnRData.selectListSL323(stcdList, tm, etime);
                }
                new javalog().writelog(model.getStnm() + "站【" + model.getStcd() + "】雨量数据长度：" + listPptn.size(),
                        filePathName, "SWZZServiceYL");
                if (listPptn.size() > 0) {
                    // 插入操作
                    try {
                        rows += rtsqstPptnRData.insertAll(listPptn);
                        new javalog().writelog(model.getStnm() + "站入库雨量数据长度：" + rows, filePathName, "SWZZServiceYL");
                    } catch (Exception e) {
                        new javalog().writelog(model.getStnm() + "入库报错：" + e.getMessage(), filePathName,
                                "SWZZServiceYL");
                        UpdateWaterData(tab, model.getType(), model.getStcd());
                        // TODO: handle exception
                    }
                    // if (rows > 0) {
                    // 更新最新时间
                    UpdateWaterData(tab, model.getType(), model.getStcd());
                    new javalog().writelog("更新" + model.getStnm() + "站【雨量】最新时间", filePathName, "SWZZServiceYL");
                    // }

                }
            } else if (model.getType().equals("3"))// 工情
            {

            } else if (model.getType().equals("5"))// 流量
            {
                new javalog().writelog("进入主服务SyncRealData接口，开始同步流量数据：" + stcd, filePathName, "SWZZServiceLL");
                // 查询
                // List<ST_WAS_RPojo> st_was_rLL = rtsqData.GetWaterDataLL(tm, null, stcdList,
                // null);//达梦数据库
                List<ST_WAS_RPojo> st_was_rLL = rtevData.GetWaterDataLL(stcdList, tm);// wds 老水情库
                new javalog().writelog("流量数据长度：" + st_was_rLL.size(), filePathName, "SWZZServiceLL");
                List<ST_FLOW_RPojo> listLL = SyncWaterDataToListFlow(st_was_rLL, model);
                if (listLL.size() > 0) {
                    // 插入操作
                    new javalog().writelog("流量数据长度：" + listLL.size(), filePathName, "SWZZServiceLL");
                    try {
                        rows += stFlowRData.insertAll(listLL);
                    } catch (Exception e) {
                        new javalog().writelog(model.getStnm() + "站入库流量报错：" + e.getMessage(), filePathName,
                                "SWZZServiceLLError");
                    }
                    new javalog().writelog(model.getStnm() + "站入库流量数据长度：" + rows, filePathName, "SWZZServiceLL");
                    // if (rows > 0) {
                    // 更新最新时间
                    UpdateWaterData(tab, model.getType(), model.getStcd());
                    new javalog().writelog("更新" + model.getStnm() + "站【流量】最新时间", filePathName, "SWZZServiceLL");
                    // }
                }
            } else if (model.getType().equals("8")) {// 风速风向
                new javalog().writelog("进入主服务SyncRealData接口，开始同步风速风向数据：" + stcd, filePathName, "SWZZServiceFX");
                // List<tb_wind_informationPojo> listFeng =
                // stWdwvRData.selecttb_wind_informationListtTop(stcdList, tm, null);

                // List<tb_wind_informationPojo> listFeng
                // =stAreatideRybData.selecttb_wind_informationListtTop(stcdList,
                // tm,null);//国产化改造的数据
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
                String etime = LocalDateTime.parse(tm, formatter).plusDays(3).format(formatter);// 加三天
                try {
                    List<ST_WAS_RPojo> st_was_rFX = rtevData.GetWaterDataFX(stcdList, tm, etime);// wds 老水情库

                    new javalog().writelog("风速风向数据长度：" + st_was_rFX.size(), filePathName, "SWZZServiceFX");
                    List<ST_WDWV_RPojo> listF = SyncWaterDataToListFengRtev(st_was_rFX, model);
                    if (listF.size() > 0) {
                        // 插入操作
                        try {
                            rows += stWdwvRData.insertAll(listF);
                            new javalog().writelog(model.getStnm() + "站入库风速风向数据长度：" + rows, filePathName,
                                    "SWZZServiceFX");
                        } catch (Exception e) {
                            new javalog().writelog(model.getStnm() + "站报错：" + e.getMessage(), filePathName,
                                    "SWZZServiceFXError");
                            new javalog().writelog(model.getStnm() + "站入库风速风向数据失败listF的值********" + listF, filePathName,
                                    "SWZZServiceFXError");
                        }
                        // if (rows > 0) {
                        // 更新最新时间
                        UpdateWaterData(tab, model.getType(), model.getStcd());
                        new javalog().writelog("更新" + model.getStnm() + "站【风速风向】最新时间", filePathName, "SWZZServiceFX");
                        // }
                    }
                } catch (Exception e) {
                    new javalog().writelog(model.getStnm() + "站报错：" + e.getMessage(), filePathName,
                            "SWZZServiceFXError");
                }
            } else if (model.getType().equals("9")) {// 断面流速
                new javalog().writelog("进入主服务SyncRealData接口，开始同步【流速】数据：" + stcd, filePathName, "SWZZServiceLS");
                // 查询
                // List<ST_WAS_RPojo> st_was_rLL = rtsqData.GetWaterDataLL(tm, null, stcdList,
                // null);//达梦数据库
                List<ST_WAS_RPojo> st_was_rLL = rtevData.GetWaterDataLL(stcdList, tm);// wds 老水情库
                new javalog().writelog("【流速】数据长度：" + st_was_rLL.size(), filePathName, "SWZZServiceLS");
                List<ST_VEL_RPojo> listLL = SyncWaterDataToListVel(st_was_rLL, model);
                if (listLL.size() > 0) {
                    // 插入操作
                    new javalog().writelog("【流速】数据长度：" + listLL.size(), filePathName, "SWZZServiceLS");
                    try {
                        rows += stVelRData.insertAll(listLL);
                    } catch (Exception e) {
                        new javalog().writelog(model.getStnm() + "站入库【流速】数据报错：" + e.getMessage(), filePathName,
                                "SWZZServiceLLError");
                    }
                    new javalog().writelog(model.getStnm() + "站入库【流速】数据长度：" + rows, filePathName, "SWZZServiceLS");
                    // if (rows > 0) {
                    // 更新最新时间
                    UpdateWaterData(tab, model.getType(), model.getStcd());
                    new javalog().writelog("更新" + model.getStnm() + "站【流速】最新时间", filePathName, "SWZZServiceLS");
                    // }
                }
            }
        }
        return rows;
    }

    private List<ST_RIVER_RPojo> SyncWaterDataToListRiver(List<ST_WAS_RPojo> st_was_r, V_ST_STBPRP_BTZDto model) {
        List<ST_RIVER_RPojo> list = new ArrayList<>();
        try {
            if (st_was_r.size() > 0) {
                String strLastTM = (model.getTm() != null && !model.getTm().trim().isEmpty()) ? model.getTm().trim()
                        : "";
                String strLastUPZ = model.getUpz() != null
                        ? String.format("%.2f", new java.math.BigDecimal(model.getUpz()))
                        : "";
                boolean flag = true;
                for (ST_WAS_RPojo pojo : st_was_r) {
                    flag = true;
                    String strTM = pojo.getTM();
                    if (!"".equals(strLastTM)) {
                        if (strLastTM.equals(strTM)) {
                            flag = false;
                        }
                    }
                    if (flag) {
                        ST_RIVER_RPojo wasInfo = new ST_RIVER_RPojo();
                        wasInfo.setSTCD(model.getStcd());
                        wasInfo.setTM(pojo.getTM());

                        String upzStr = pojo.getUPZ();
                        Double upzValue = 0.0;
                        if (upzStr != null && !upzStr.trim().isEmpty()) {
                            try {
                                double temp = Double.parseDouble(upzStr);
                                upzValue = Double.parseDouble(String.format("%.2f", temp));
                            } catch (NumberFormatException e) {
                                upzValue = 0.0;
                            }
                        }
                        if (!upzValue.equals(0)) {
                            wasInfo.setZ(upzValue);
                        }
                        list.add(wasInfo);

                        strLastUPZ = upzValue.toString();
                        strLastTM = strTM;
                    }
                }
            }
        } catch (Exception ex) {
            System.out.println("发生错误：" + ex.getMessage());
        }
        return list;
    }

    private List<ST_TIDE_RPojo> SyncWaterDataToListTide(List<ST_WAS_RPojo> st_was_r, V_ST_STBPRP_BTZDto model) {
        List<ST_TIDE_RPojo> list = new ArrayList<>();
        try {
            if (st_was_r.size() > 0) {
                // 如果不需要严格的类型转换校验，只是想把字符串传下去
                String strLastTM = (model.getTm() != null && !model.getTm().trim().isEmpty()) ? model.getTm().trim()
                        : "";
                String strLastUPZ = model.getUpz() != null
                        ? String.format("%.2f", new java.math.BigDecimal(model.getUpz()))
                        : "";
                boolean flag = true;
                for (ST_WAS_RPojo pojo : st_was_r) {
                    flag = true;
                    String strTM = pojo.getTM();
                    if (!"".equals(strLastTM)) {
                        if (strLastTM.equals(strTM)) {
                            flag = false;
                        }
                    }
                    if (flag) {
                        ST_TIDE_RPojo wasInfo = new ST_TIDE_RPojo();
                        wasInfo.setSTCD(model.getStcd());
                        wasInfo.setTM(pojo.getTM());

                        String upzStr = pojo.getUPZ();
                        Double upzValue = 0.0;
                        if (upzStr != null && !upzStr.trim().isEmpty()) {
                            try {
                                double temp = Double.parseDouble(upzStr);
                                upzValue = Double.parseDouble(String.format("%.2f", temp));
                            } catch (NumberFormatException e) {
                                upzValue = 0.0;
                            }
                        }
                        if (!upzValue.equals(0)) {
                            wasInfo.setTDZ(upzValue);
                        }
                        list.add(wasInfo);

                        strLastUPZ = upzValue.toString();
                        strLastTM = strTM;
                    }
                }
            }
        } catch (Exception ex) {
            System.out.println("发生错误：" + ex.getMessage());
        }
        return list;
    }

    // 流量数据
    private List<ST_FLOW_RPojo> SyncWaterDataToListFlow(List<ST_WAS_RPojo> st_was_r, V_ST_STBPRP_BTZDto model) {
        List<ST_FLOW_RPojo> list = new ArrayList<>();
        try {
            if (st_was_r.size() > 0) {
                // 如果不需要严格的类型转换校验，只是想把字符串传下去
                String strLastTM = (model.getTm() != null && !model.getTm().trim().isEmpty()) ? model.getTm().trim()
                        : "";
                String strLastUPZ = model.getUpz() != null
                        ? String.format("%.2f", new java.math.BigDecimal(model.getUpz()))
                        : "";
                boolean flag = true;
                for (ST_WAS_RPojo pojo : st_was_r) {
                    flag = true;
                    String strTM = pojo.getTM();
                    if (!"".equals(strLastTM)) {
                        if (strLastTM.equals(strTM)) {
                            flag = false;
                        }
                    }
                    if (flag) {
                        ST_FLOW_RPojo wasInfo = new ST_FLOW_RPojo();
                        wasInfo.setSTCD(model.getStcd());
                        wasInfo.setTM(pojo.getTM());

                        String upzStr = pojo.getUPZ();
                        Double upzValue = 0.0;
                        if (upzStr != null && !upzStr.trim().isEmpty()) {
                            try {
                                double temp = Double.parseDouble(upzStr);
                                upzValue = Double.parseDouble(String.format("%.2f", temp));
                            } catch (NumberFormatException e) {
                                upzValue = 0.0;
                            }
                        }
                        if (!upzValue.equals(0)) {
                            wasInfo.setQ(upzValue);
                        }
                        list.add(wasInfo);

                        strLastUPZ = upzValue.toString();
                        strLastTM = strTM;
                    }
                }
            }
        } catch (Exception ex) {
            System.out.println("发生错误：" + ex.getMessage());
        }
        return list;
    }

    // 流速数据
    private List<ST_VEL_RPojo> SyncWaterDataToListVel(List<ST_WAS_RPojo> st_was_r, V_ST_STBPRP_BTZDto model) {
        List<ST_VEL_RPojo> list = new ArrayList<>();
        try {
            if (st_was_r.size() > 0) {
                // 如果不需要严格的类型转换校验，只是想把字符串传下去
                String strLastTM = (model.getTm() != null && !model.getTm().trim().isEmpty()) ? model.getTm().trim()
                        : "";
                String strLastUPZ = model.getUpz() != null
                        ? String.format("%.2f", new java.math.BigDecimal(model.getUpz()))
                        : "";
                boolean flag = true;
                for (ST_WAS_RPojo pojo : st_was_r) {
                    flag = true;
                    String strTM = pojo.getTM();
                    if (!"".equals(strLastTM)) {
                        if (strLastTM.equals(strTM)) {
                            flag = false;
                        }
                    }
                    if (flag) {
                        ST_VEL_RPojo wasInfo = new ST_VEL_RPojo();
                        wasInfo.setSTCD(model.getStcd());
                        wasInfo.setTM(pojo.getTM());

                        String upzStr = pojo.getUPZ();
                        Double upzValue = 0.0;
                        if (upzStr != null && !upzStr.trim().isEmpty()) {
                            try {
                                double temp = Double.parseDouble(upzStr);
                                upzValue = Double.parseDouble(String.format("%.2f", temp));
                            } catch (NumberFormatException e) {
                                upzValue = 0.0;
                            }
                        }
                        if (!upzValue.equals(0)) {
                            wasInfo.setVEL(upzValue);
                        }
                        list.add(wasInfo);

                        strLastUPZ = upzValue.toString();
                        strLastTM = strTM;
                    }
                }
            }
        } catch (Exception ex) {
            System.out.println("发生错误：" + ex.getMessage());
        }
        return list;
    }

    // 风向风速
    private List<ST_WDWV_RPojo> SyncWaterDataToListFeng(List<tb_wind_informationPojo> st_was_r,
            V_ST_STBPRP_BTZDto model) {
        List<ST_WDWV_RPojo> list = new ArrayList<>();
        try {
            if (st_was_r.size() > 0) {
                // 如果不需要严格的类型转换校验，只是想把字符串传下去
                String strLastTM = (model.getTm() != null && !model.getTm().trim().isEmpty()) ? model.getTm().trim()
                        : "";
                boolean flag = true;
                for (tb_wind_informationPojo pojo : st_was_r) {
                    flag = true;
                    String strTM = pojo.getDt_time();
                    if (!"".equals(strLastTM)) {
                        if (strLastTM.equals(strTM)) {
                            flag = false;
                        }
                    }
                    if (flag) {
                        ST_WDWV_RPojo wasInfo = new ST_WDWV_RPojo();
                        wasInfo.setSTCD(model.getStcd());
                        wasInfo.setTM(pojo.getDt_time());
                        /*** 风速 */
                        wasInfo.setWNDV(pojo.getNm_speed());
                        int level = WindUtil.getWindLevel(pojo.getNm_speed());
                        /** * 风力 */
                        wasInfo.setWNDPWR(level);
                        /*** 风向 */
                        wasInfo.setWNDDIR(pojo.getSt_direction());
                        wasInfo.setWNANGLE(pojo.getNm_angle());
                        list.add(wasInfo);
                        strLastTM = strTM;
                    }
                }
            }
        } catch (Exception ex) {
            System.out.println("发生错误：" + ex.getMessage());
        }
        return list;
    }

    private List<ST_WDWV_RPojo> SyncWaterDataToListFengRtev(List<ST_WAS_RPojo> st_was_rAll,
            V_ST_STBPRP_BTZDto model) {
        List<ST_WDWV_RPojo> list = new ArrayList<>();
        try {
            List<String> stcdList = Arrays.asList(model.getAdmauth().split(","));// 风速（85结尾）、风向（86结尾）、气压（73结尾）设备码
            if (st_was_rAll.size() > 0) {
                // 如果不需要严格的类型转换校验，只是想把字符串传下去
                String strLastTM = (model.getTm() != null && !model.getTm().trim().isEmpty()) ? model.getTm().trim()
                        : "";
                boolean flag = true;

                // 假设 st_was_r 已经初始化并填充了数据
                Map<String, List<ST_WAS_RPojo>> groupedByTM = st_was_rAll.stream()
                        .collect(Collectors.groupingBy(ST_WAS_RPojo::getTM));
                // 使用传统增强 for 循环遍历
                for (Map.Entry<String, List<ST_WAS_RPojo>> entry : groupedByTM.entrySet()) {
                    String tm = entry.getKey(); // 获取分组的键（即 TM 时间）
                    List<ST_WAS_RPojo> st_was_r = entry.getValue(); // 获取该时间下的对象列表

                    flag = true;
                    // 继续对 st_was_r进行业务处理...
                    Double windSpeed = 0.0, pressure = 0.0, direction = 0.0;
                    int level = 0;
                    Boolean isWindSpeed = false, isPressure = false, isDirection = false;
                    for (String stcd : stcdList) {
                        boolean result = stcd.endsWith("85");// 风速设备码
                        if (result) {
                            List<ST_WAS_RPojo> st_was_rT = st_was_r.stream().filter(u -> u.getSTCD().equals(stcd))
                                    .collect(Collectors.toList());
                            if (st_was_rT.size() > 0) {
                                isWindSpeed = true;
                                windSpeed = Double.parseDouble(st_was_rT.get(0).getUPZ());
                                level = WindUtil.getWindLevel(windSpeed);
                            }
                        }
                        result = stcd.endsWith("86");// 风向设备码
                        if (result) {
                            List<ST_WAS_RPojo> st_was_rT = st_was_r.stream().filter(u -> u.getSTCD().equals(stcd))
                                    .collect(Collectors.toList());
                            if (st_was_rT.size() > 0) {
                                isDirection = true;
                                direction = Double.parseDouble(st_was_rT.get(0).getUPZ());
                            }
                        }
                        result = stcd.endsWith("73");// 气压设备码
                        if (result) {
                            List<ST_WAS_RPojo> st_was_rT = st_was_r.stream().filter(u -> u.getSTCD().equals(stcd))
                                    .collect(Collectors.toList());
                            if (st_was_rT.size() > 0) {
                                isPressure = true;
                                pressure = Double.parseDouble(st_was_rT.get(0).getUPZ());
                            }
                        }
                    }
                    ;

                    String strTM = tm;
                    if (!"".equals(strLastTM)) {
                        if (strLastTM.equals(strTM)) {
                            flag = false;
                        }
                    }
                    if (flag) {
                        ST_WDWV_RPojo wasInfo = new ST_WDWV_RPojo();
                        wasInfo.setSTCD(model.getStcd());
                        wasInfo.setTM(tm);

                        if (isWindSpeed) {
                            /*** 风速 */
                            wasInfo.setWNDV(windSpeed);
                            /** * 风力 */
                            wasInfo.setWNDPWR(level);
                        }
                        if (isPressure) {
                            /*** 气压 */
                            wasInfo.setPRESSURE(pressure);
                        }
                        if (isDirection) {
                            /*** 风向 */
                            String directionNM = WindUtil.getWindDirection(direction);
                            wasInfo.setWNDDIR(directionNM);
                            wasInfo.setWNANGLE(direction);
                        }
                        if (windSpeed > -1000 && isWindSpeed && isDirection) {// 存在-10000.0这种值，不存入数据库，是缺测
                            list.add(wasInfo);
                        }
                        strLastTM = strTM;
                    }

                }
            }
        } catch (Exception ex) {
            // System.out.println("发生错误：" + ex.getMessage());
            new javalog().writelog("SyncWaterDataToListFengRtev报错：" + ex.getMessage(), filePathName, "SWZZServiceFX");
        }
        return list;
    }

    private Integer UpdateWaterData(String tab, String type, String stcd) {
        Integer rows = 0;
        try {
            if (tab.equals("st_river_r")) {
                rows = rtsqstStbprpBStcdData.UpdateWaterDataRiver(type);
            } else if (tab.equals("st_tide_r")) {// 潮位站
                rows = rtsqstStbprpBStcdData.UpdateWaterDataTide(type);
            } else if (tab.equals("st_pptn_r")) {// 雨量站
                rows = rtsqstStbprpBStcdData.UpdateWaterDataPptn(type, stcd);
            }
            // else if(tab.equals("st_was_r")){//堰闸水文站
            // rows= rtsqstStbprpBStcdData. UpdateWaterDataWas(type);
            // }

            // else if(tab.equals("st_pump_r")){//泵站
            //
            // }
            // else if(tab.equals("st_rsvr_r")){//水库
            //
            // }
            else if (tab.equals("st_flow_r")) {// 流量站
                rows = rtsqstStbprpBStcdData.UpdateWaterDataFlow(type);
            } else if (tab.equals("st_vel_r")) {// 流速站
                rows = rtsqstStbprpBStcdData.UpdateWaterDataVel(type);
            } else if (tab.equals("st_wdwv_r")) {// 风速风向站
                rows = rtsqstStbprpBStcdData.UpdateWaterDataFeng(type);
            }
        } catch (Exception e) {
            new javalog().writelog(stcd + "【" + type + "】UpdateWaterData更新最新时间报错：" + e.getMessage(), filePathName);
            // TODO: handle exception
        }

        return rows;
    }

    private Integer UpdateWaterData(String tab, String type, String stcd, String tm) {
        Integer rows = 0;
        if (tab.equals("st_gate_r")) {// 水闸
            if (tm != null && !tm.trim().isEmpty()) {
                rows = rtsqstStbprpBStcdData.UpdateWaterDataGate(type, stcd, tm);
            } else {
                rows = rtsqstStbprpBStcdData.UpdateWaterDataGateAll(type, stcd);
            }
        }
        return rows;
    }

    // 遥测库5分钟雨量数据：修正后的
    // 雨量跳数阈值（mm）：5分钟雨量前后差值超过该值视为跳数异常
    private static final double PPTN_JUMP_THRESHOLD = 50.0;

    /**
     * 雨量跳数过滤：按 TM 排序后，相邻两点 DRP 差值超过阈值则过滤后一个点（视为跳数异常）。
     * 与负值缺测过滤（factv >= 0）并存：负数缺测已在上游过滤，这里只滤正数毛刺。
     */
    private List<ST_PPTN_RPojo> filterPptnJump(List<ST_PPTN_RPojo> list) {
        if (list == null || list.size() < 2) {
            return list;
        }
        List<ST_PPTN_RPojo> sorted = new ArrayList<>(list);
        sorted.sort(Comparator.comparing(ST_PPTN_RPojo::getTM));
        List<ST_PPTN_RPojo> result = new ArrayList<>();
        Double prev = null;
        for (ST_PPTN_RPojo item : sorted) {
            Double drp = item.getDRP();
            if (drp == null) {
                result.add(item);
                continue;
            }
            if (prev == null || Math.abs(drp - prev) <= PPTN_JUMP_THRESHOLD) {
                result.add(item);
                prev = drp;
            }
            // else 跳数：丢弃，且不更新 prev（下一个点仍与上一个保留点比较）
        }
        return result;
    }

    public List<ST_PPTN_RPojo> getRTSQ_5MINXZYL(List<String> stcdList, String stime, String etime, String stcd) {
        List<ST_PPTN_RPojo> list = new ArrayList<>();
        // 取时间的整点
        // 1. 定义输入输出的格式
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        String stimeH = "";
        try {
            // 2. 解析字符串为 LocalDateTime 对象
            LocalDateTime dateTime = LocalDateTime.parse(stime, formatter);
            // 3. 核心操作：截断到小时 (分钟和秒自动变为0)
            LocalDateTime truncatedDateTime = dateTime.truncatedTo(java.time.temporal.ChronoUnit.HOURS);
            // 4. 格式化回字符串
            stimeH = truncatedDateTime.format(formatter);
        } catch (Exception e) {
            e.printStackTrace();
        }
        // List<TSDBPojo> listTsdb = rtsqstPptnRData.selectTSDBListtTop(stcdList,
        // stimeH, etime);//达梦数据库
        List<TSDBPojo> listTsdb = tsdbData.selectTSDBListtTop(stcdList, stimeH, etime);// 老水情库
        try {
            for (TSDBPojo tsdb : listTsdb) {
                Date time = DateUtil.strToDate(tsdb.getTime(), DateUtil.YMDHMS);
                String senid = tsdb.getSenid().toString();
                for (int i = 0; i < 12; i++) {
                    Date tm = new Date(time.getTime() + i * 5 * 60 * 1000);
                    String tmStr = DateUtil.dateFormat(tm, "yyyy-MM-dd HH:mm:ss"); // 增加分钟数
                    ST_PPTN_RPojo dto = new ST_PPTN_RPojo();
                    dto.setSTCD(stcd);
                    dto.setTM(tmStr);
                    // 获取对应的 v0 到 v11 值
                    String fieldName = "v" + i;
                    Double factv = commonUtills.getFieldValue(tsdb, fieldName);
                    if (factv >= 0) {// 缺测的不记录，因为是一个小时一个记录，还没到的时间没有数据
                        dto.setDRP(factv);
                        list.add(dto);
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        // 执行过滤
        List<ST_PPTN_RPojo> filteredList = list.stream()
                .filter(item -> {
                    // 空值保护：如果 TM 为 null，则排除该数据
                    if (item.getTM() == null) {
                        return false;
                    }
                    // 字符串比较：compareTo > 0 表示 item.TM 晚于 stime
                    return item.getTM().compareTo(stime) > 0;
                })
                .collect(Collectors.toList());
        filteredList = filterPptnJump(filteredList);
        return filteredList;
    }

    public List<ST_PPTN_RPojo> getRTSQ_5MINXZYLNew(List<String> stcdList, String stime, String etime) {
        List<ST_PPTN_RPojo> list = new ArrayList<>();
        // 取时间的整点
        // 1. 定义输入输出的格式
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        String stimeH = "";
        try {
            // 2. 解析字符串为 LocalDateTime 对象
            LocalDateTime dateTime = LocalDateTime.parse(stime, formatter);
            // 3. 核心操作：截断到小时 (分钟和秒自动变为0)
            LocalDateTime truncatedDateTime = dateTime.truncatedTo(java.time.temporal.ChronoUnit.HOURS);
            // 4. 格式化回字符串
            stimeH = truncatedDateTime.format(formatter);
        } catch (Exception e) {
            e.printStackTrace();
        }
        // 与实时同步同源：老水情库 wds.TSDB（HPJSQ.TSDB 达梦旧库已弃用，补录会拉不到数据）
        List<TSDBPojo> listTsdb = tsdbData.selectList(stimeH, etime, stcdList);
        try {
            stcdList.forEach(stcd -> {
                List<TSDBPojo> listTsdbT = listTsdb.stream().filter(p -> p.getSenid().equals(stcd))
                        .collect(Collectors.toList());
                for (TSDBPojo tsdb : listTsdbT) {
                    Date time = DateUtil.strToDate(tsdb.getTime(), DateUtil.YMDHMS);
                    String senid = tsdb.getSenid().toString();
                    for (int i = 0; i < 12; i++) {
                        Date tm = new Date(time.getTime() + i * 5 * 60 * 1000);
                        String tmStr = DateUtil.dateFormat(tm, "yyyy-MM-dd HH:mm:ss"); // 增加分钟数
                        ST_PPTN_RPojo dto = new ST_PPTN_RPojo();
                        dto.setSTCD(stcd);
                        dto.setTM(tmStr);
                        // 获取对应的 v0 到 v11 值
                        String fieldName = "v" + i;
                        Double factv = commonUtills.getFieldValue(tsdb, fieldName);
                        if (factv >= 0) {// 缺测的不记录，因为是一个小时一个记录，还没到的时间没有数据
                            dto.setDRP(factv);
                            list.add(dto);
                        }
                    }
                }
            });
        } catch (Exception e) {
            e.printStackTrace();
        }
        // 执行过滤
        List<ST_PPTN_RPojo> filteredList = list.stream()
                .filter(item -> {
                    // 空值保护：如果 TM 为 null，则排除该数据
                    if (item.getTM() == null) {
                        return false;
                    }
                    // 字符串比较：compareTo > 0 表示 item.TM 晚于 stime
                    return item.getTM().compareTo(stime) > 0;
                })
                .collect(Collectors.toList());
        filteredList = filteredList.stream()
                .collect(Collectors.groupingBy(ST_PPTN_RPojo::getSTCD))
                .values().stream()
                .flatMap(v -> filterPptnJump(v).stream())
                .collect(Collectors.toList());
        return filteredList;
    }

    public List<ST_PPTN_RPojo> getRTSQ_5MINXZYLHourList(List<TSDBPojo> listTsdb) {
        List<ST_PPTN_RPojo> list = new ArrayList<>();
        try {
            for (TSDBPojo tsdb : listTsdb) {
                double sum = 0.0;
                sum += (tsdb.getV0() != null) ? tsdb.getV0() : 0.0;
                sum += (tsdb.getV1() != null) ? tsdb.getV1() : 0.0;
                sum += (tsdb.getV2() != null) ? tsdb.getV2() : 0.0;
                sum += (tsdb.getV3() != null) ? tsdb.getV3() : 0.0;
                sum += (tsdb.getV4() != null) ? tsdb.getV4() : 0.0;
                sum += (tsdb.getV5() != null) ? tsdb.getV5() : 0.0;
                sum += (tsdb.getV6() != null) ? tsdb.getV6() : 0.0;
                sum += (tsdb.getV7() != null) ? tsdb.getV7() : 0.0;
                sum += (tsdb.getV8() != null) ? tsdb.getV8() : 0.0;
                sum += (tsdb.getV9() != null) ? tsdb.getV9() : 0.0;
                sum += (tsdb.getV10() != null) ? tsdb.getV10() : 0.0;
                sum += (tsdb.getV11() != null) ? tsdb.getV11() : 0.0;
                ST_PPTN_RPojo pojo = new ST_PPTN_RPojo();
                pojo.setSTCD(tsdb.getSenid());
                pojo.setTM(tsdb.getTime());
                pojo.setDRP(sum);
                list.add(pojo);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    // 水务平台*****************************************************************************************************************
    private Integer SyncRealDataSWPT(List<V_ST_STBPRP_BTZDto> listItem) {
        Integer rows = 0;
        String stcd = "", tm = "", stnm = "", tab = "";
        for (V_ST_STBPRP_BTZDto model : listItem) {
            stcd = model.getAdmauth();
            tm = model.getTm();
            stnm = model.getStnm();
            tab = model.getTab();
            if (tm == null || tm.isEmpty()) {
                tm = tongbutm;
            }
            List<String> stcdList = Arrays.asList(stcd.split(","));
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
            DateTimeFormatter outputFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
            LocalDateTime dateTime = LocalDateTime.parse(tm, formatter);
            LocalDateTime newDateTime = dateTime.plusSeconds(30);// 加上30秒钟
            String stime = newDateTime.format(outputFormatter);
            // String etime = LocalDateTime.parse(stime,
            // formatter).plusDays(6).format(formatter);// 加上6天
            String etime = newDateTime.plusDays(6).format(outputFormatter);

            if (model.getType().equals("1"))// 水位
            {
                if (tab.equals("st_river_r")) {// 河道水位
                    // 查询：改读 SWZZ_MODE_SHARE.ST_WAS_R
                    List<ShareST_WAS_RPojo> st_was_r = shareST_WAS_RData.selectShare(stcdList, stime, etime);
                    List<ST_RIVER_RPojo> listR = SyncWaterDataToListRiverShare(st_was_r, model);
                    if (listR.size() > 0) {
                        // 插入操作
                        try {
                            rows += stRiverRData.insertAll(listR);
                        } catch (Exception e) {
                            // TODO: handle exception
                            new javalog().writelog("同步外省市【水位】报错：" + e, filePathName, "SyncRealDataSWPT");
                            // 更新最新时间
                            UpdateWaterData(tab, model.getType(), model.getStcd());
                        }
                        if (rows > 0) {
                            // 更新最新时间
                            UpdateWaterData(tab, model.getType(), model.getStcd());
                        }
                    }
                }
                if (tab.equals("st_tide_r")) {// 天文潮位
                    // 查询：改读 SWZZ_MODE_SHARE.ST_WAS_R
                    List<ShareST_WAS_RPojo> st_was_r = shareST_WAS_RData.selectShare(stcdList, stime, etime);
                    List<ST_TIDE_RPojo> listT = SyncWaterDataToListTideShare(st_was_r, model);
                    if (listT.size() > 0) {
                        // 插入操作
                        try {
                            rows += stTideRData.insertAll(listT);
                        } catch (Exception e) {
                            // TODO: handle exception
                            new javalog().writelog("同步【天文潮位】报错：" + e, filePathName, "SyncRealDataSWPT");
                            // 更新最新时间
                            UpdateWaterData(tab, model.getType(), model.getStcd());
                        }
                        if (rows > 0) {
                            // 更新最新时间
                            UpdateWaterData(tab, model.getType(), model.getStcd());
                        }
                    }
                }
            } else if (model.getType().equals("5"))// 流量
            {
                // 查询：改读 SWZZ_MODE_SHARE.ST_WAS_R
                List<ShareST_WAS_RPojo> st_was_rLL = shareST_WAS_RData.selectShare(stcdList, stime, etime);
                List<ST_FLOW_RPojo> listLL = SyncWaterDataToListFlowShare(st_was_rLL, model);
                if (listLL.size() > 0) {
                    // 插入操作
                    try {
                        rows += stFlowRData.insertAll(listLL);
                    } catch (Exception e) {
                        // TODO: handle exception
                        new javalog().writelog("同步外省市【流量】报错：" + e, filePathName, "SyncRealDataLLPT");
                        // 更新最新时间
                        UpdateWaterData(tab, model.getType(), model.getStcd());
                    }
                    if (rows > 0) {
                        // 更新最新时间
                        UpdateWaterData(tab, model.getType(), model.getStcd());
                    }
                }
            }
        }
        return rows;
    }

    private List<ST_RIVER_RPojo> SyncWaterDataToListRiverShare(List<ShareST_WAS_RPojo> st_was_r,
            V_ST_STBPRP_BTZDto model) {
        List<ST_RIVER_RPojo> list = new ArrayList<>();
        try {
            if (st_was_r.size() > 0) {
                String strLastTM = (model.getTm() != null && !model.getTm().trim().isEmpty()) ? model.getTm().trim()
                        : "";
                boolean flag = true;
                for (ShareST_WAS_RPojo pojo : st_was_r) {
                    flag = true;
                    String strTM = pojo.getTm();
                    if (!"".equals(strLastTM)) {
                        if (strLastTM.equals(strTM)) {
                            flag = false;
                        }
                    }
                    if (flag) {
                        ST_RIVER_RPojo wasInfo = new ST_RIVER_RPojo();
                        wasInfo.setSTCD(model.getStcd());
                        wasInfo.setTM(strTM);

                        String upzStr = pojo.getUpz() != null ? pojo.getUpz() : "";
                        Double upzValue = 0.0;
                        if (upzStr != null && !upzStr.trim().isEmpty()) {
                            try {
                                double temp = Double.parseDouble(upzStr);
                                if (model.getHIVZ() != null) {// 基面不一样
                                    temp = Double.parseDouble(upzStr) + model.getHIVZ();
                                }
                                upzValue = Double.parseDouble(String.format("%.2f", temp));
                            } catch (NumberFormatException e) {
                                upzValue = 0.0;
                            }
                        } else {
                            upzStr = pojo.getDwz() != null ? pojo.getDwz() : "";
                            try {
                                double temp = Double.parseDouble(upzStr);
                                if (model.getHIVZ() != null) {// 基面不一样
                                    temp = Double.parseDouble(upzStr) + model.getHIVZ();
                                }
                                upzValue = Double.parseDouble(String.format("%.2f", temp));
                            } catch (Exception e) {
                                // TODO: handle exception
                            }
                        }
                        if (!upzValue.equals(0)) {
                            wasInfo.setZ(upzValue);
                        }
                        list.add(wasInfo);
                        strLastTM = strTM;
                    }
                }
            }
        } catch (Exception ex) {
            System.out.println("发生错误：" + ex.getMessage());
        }
        return list;
    }

    private List<ST_TIDE_RPojo> SyncWaterDataToListTideShare(List<ShareST_WAS_RPojo> st_was_r,
            V_ST_STBPRP_BTZDto model) {
        List<ST_TIDE_RPojo> listT = new ArrayList<>();
        try {
            if (st_was_r != null && st_was_r.size() > 0) {
                for (ShareST_WAS_RPojo pojo : st_was_r) {
                    try {
                        ST_TIDE_RPojo tide_rPojo = new ST_TIDE_RPojo();
                        tide_rPojo.setSTCD(model.getStcd());
                        tide_rPojo.setTM(pojo.getTm());
                        tide_rPojo.setTDZ(Double.parseDouble(pojo.getUpz()));
                        listT.add(tide_rPojo);
                    } catch (Exception e) {
                        // TODO: handle exception
                    }
                }
            }
        } catch (Exception ex) {
            System.out.println("发生错误：" + ex.getMessage());
        }
        return listT;
    }

    private List<ST_FLOW_RPojo> SyncWaterDataToListFlowShare(List<ShareST_WAS_RPojo> st_was_r,
            V_ST_STBPRP_BTZDto model) {
        List<ST_FLOW_RPojo> list = new ArrayList<>();
        try {
            if (st_was_r.size() > 0) {
                // 如果不需要严格的类型转换校验，只是想把字符串传下去
                String strLastTM = (model.getTm() != null && !model.getTm().trim().isEmpty()) ? model.getTm().trim()
                        : "";
                boolean flag = true;
                for (ShareST_WAS_RPojo pojo : st_was_r) {
                    flag = true;
                    String strTM = pojo.getTm();
                    if (!"".equals(strLastTM)) {
                        if (strLastTM.equals(strTM)) {
                            flag = false;
                        }
                    }
                    if (flag) {
                        ST_FLOW_RPojo wasInfo = new ST_FLOW_RPojo();
                        wasInfo.setSTCD(model.getStcd());
                        wasInfo.setTM(strTM);

                        String qStr = pojo.getTgtq() != null ? pojo.getTgtq() : "";
                        String upzStr = pojo.getUpz() != null ? pojo.getUpz() : "";

                        Double qValue = 0.0, upzValue = 0.00;
                        if (qStr != null && !qStr.trim().isEmpty()) {
                            try {
                                double temp = Double.parseDouble(qStr);
                                qValue = Double.parseDouble(String.format("%.2f", temp));
                                wasInfo.setQ(qValue);
                            } catch (NumberFormatException e) {
                            }
                        }
                        if (upzStr != null && !upzStr.trim().isEmpty()) {
                            try {
                                double temp = Double.parseDouble(upzStr);
                                upzValue = Double.parseDouble(String.format("%.2f", temp));
                                wasInfo.setZ(upzValue);
                            } catch (NumberFormatException e) {
                            }
                        }
                        if (qStr != null && !qStr.trim().isEmpty()) {
                            list.add(wasInfo);
                        }
                        strLastTM = strTM;
                    }
                }
            }
        } catch (Exception ex) {
            System.out.println("发生错误：" + ex.getMessage());
        }
        return list;
    }

    // 应急响应：市级、区级都有
    public Integer SyncDataYJXY() {
        int count = 0;
        try {
            // 市级**************************************
            List<EmergencyResponseInfoPojo> list = new ArrayList<>();
            new javalog().writelog("【市级响应】开始并行同步**********", filePathName, "SWZZServiceResponse");
            List<Map<String, Object>> listMap = zongzhanYjxyData.selectSJYJXYCurrent();
            new javalog().writelog("【市级响应】listMap长度：" + listMap.size(), filePathName, "SWZZServiceResponse");
            if (listMap.size() > 0) {
                for (Map<String, Object> pojo : listMap) {
                    EmergencyResponseInfoPojo info = new EmergencyResponseInfoPojo();
                    info.setID(pojo.get("ID") == null ? null : pojo.get("ID").toString());
                    List<EmergencyResponseInfoPojo> listNew = emergencyResponseInfoData.selectList(info.getID(), null,
                            null, null, null, null, null);
                    if (listNew.size() == 0) { // 不存在才加入
                        info.setSTART_TIME(pojo.get("START_TIME") == null ? null : pojo.get("START_TIME").toString());
                        info.setYJD_NUMBER(pojo.get("YJD_NUMBER") == null ? null : pojo.get("YJD_NUMBER").toString());
                        info.setSIGNAL_STAGE(
                                pojo.get("SIGNAL_STAGE") == null ? null : pojo.get("SIGNAL_STAGE").toString());
                        info.setSIGNAL_LEVEL(
                                pojo.get("SIGNAL_LEVEL") == null ? null : pojo.get("SIGNAL_LEVEL").toString());
                        info.setSIGNAL_CATEGORY(
                                pojo.get("SIGNAL_CATEGORY") == null ? null : pojo.get("SIGNAL_CATEGORY").toString());
                        info.setEARLY_WARNING_NUM(pojo.get("EARLY_WARNING_NUM") == null ? null
                                : Integer.valueOf(pojo.get("EARLY_WARNING_NUM").toString()));
                        info.setTITLE(pojo.get("TITLE") == null ? null : pojo.get("TITLE").toString());
                        info.setCONTENT(pojo.get("CONTENT") == null ? null : pojo.get("CONTENT").toString());
                        info.setQXTYJ_DATE(pojo.get("QXTYJ_DATE") == null ? null : pojo.get("QXTYJ_DATE").toString());
                        info.setDEPTWX("市级");
                        info.setXY_DW("市防汛办");
                        list.add(info);
                    }
                }
                if (list.size() > 0) {
                    count = emergencyResponseInfoData.insertAll(list);
                    new javalog().writelog("【市级响应】入库长度：" + count, filePathName, "SWZZServiceResponse");
                }
            }
            // 市级**************************************
        } catch (Exception e) {
            new javalog().writelog("【市级响应】同步报错：" + e.getMessage(), filePathName, "SWZZServiceResponse");
        }
        try {
            // 区级**************************************
            List<EmergencyResponseInfoPojo> list = new ArrayList<>();
            new javalog().writelog("【区级响应】开始并行同步**********", filePathName, "SWZZServiceResponse");
            List<Map<String, Object>> listMapQU = zongzhanYjxyData.selectQJYJXYCurrent();
            new javalog().writelog("【区级响应】listMap长度：" + listMapQU.size(), filePathName, "SWZZServiceResponse");
            if (listMapQU.size() > 0) {
                for (Map<String, Object> pojo : listMapQU) {
                    EmergencyResponseInfoPojo info = new EmergencyResponseInfoPojo();
                    info.setID(pojo.get("ID") == null ? null : pojo.get("ID").toString());
                    List<EmergencyResponseInfoPojo> listNew = emergencyResponseInfoData.selectList(info.getID(), null,
                            null, null, null, null, null);
                    if (listNew.size() == 0) { // 不存在才加入
                        info.setSTART_TIME(
                                pojo.get("RESPONSETIME") == null ? null : pojo.get("RESPONSETIME").toString());
                        info.setYJD_NUMBER(pojo.get("SYJ_NUMBER") == null ? null : pojo.get("SYJ_NUMBER").toString());
                        info.setSIGNAL_STAGE(pojo.get("XY_TYPE") == null ? null : pojo.get("XY_TYPE").toString());
                        info.setSIGNAL_LEVEL(
                                pojo.get("SIGNAL_LEVEL") == null ? null : pojo.get("SIGNAL_LEVEL").toString());
                        info.setSIGNAL_CATEGORY(
                                pojo.get("SIGNAL_CATEGORY") == null ? null : pojo.get("SIGNAL_CATEGORY").toString());
                        info.setEARLY_WARNING_NUM(pojo.get("EARLY_WARNING_NUM") == null ? null
                                : Integer.valueOf(pojo.get("EARLY_WARNING_NUM").toString()));
                        info.setTITLE(pojo.get("QYJ_NUMBER") == null ? null : pojo.get("QYJ_NUMBER").toString());
                        info.setCONTENT(pojo.get("FB_DETAIL") == null ? null : pojo.get("FB_DETAIL").toString());
                        info.setQXTYJ_DATE(pojo.get("FBSJ") == null ? null : pojo.get("FBSJ").toString());
                        info.setDEPTWX(pojo.get("DEPTWX") == null ? null : pojo.get("DEPTWX").toString());
                        info.setXY_DW(pojo.get("XY_DW") == null ? null : pojo.get("XY_DW").toString());
                        list.add(info);
                    }
                }
                if (list.size() > 0) {
                    count = emergencyResponseInfoData.insertAll(list);
                    new javalog().writelog("【区级响应】入库长度：" + count, filePathName, "SWZZServiceResponse");
                }
            }
            // 区级**************************************
        } catch (Exception e) {
            new javalog().writelog("【区级响应】同步报错：" + e.getMessage(), filePathName, "SWZZServiceResponse");
        }
        return count;
    }

    // 水务平台*****************************************************************************************************************

    // 水闸平台 - 并行化改造
    private Integer SyncRealDataGate(List<V_ST_STBPRP_BTZDto> listItem) {
        if (listItem == null || listItem.isEmpty()) {
            return 0;
        }

        int stationCount = listItem.size();

        // Semaphore 控制同时并发数
        Semaphore semaphore = new Semaphore(MAX_CONCURRENT);

        new javalog().writelog(
                "【水闸】开始并行同步，共" + stationCount + "个站点，最大并发数：" + MAX_CONCURRENT,
                filePathName, "SWZZServiceGate");

        try {
            // 分批提交
            List<CompletableFuture<SyncStationGateResult>> allFutures = new ArrayList<>();

            for (int i = 0; i < stationCount; i += BATCH_SIZE) {
                int end = Math.min(i + BATCH_SIZE, stationCount);
                List<V_ST_STBPRP_BTZDto> batch = listItem.subList(i, end);

                List<CompletableFuture<SyncStationGateResult>> batchFutures = batch.stream()
                        .map(model -> CompletableFuture.supplyAsync(
                                () -> {
                                    try {
                                        semaphore.acquire();
                                        try {
                                            return syncSingleStationGate(model);
                                        } finally {
                                            semaphore.release();
                                        }
                                    } catch (InterruptedException e) {
                                        Thread.currentThread().interrupt();
                                        return SyncStationGateResult.failed(model.getAdmauth(), model.getStnm(),
                                                "线程被中断");
                                    }
                                },
                                syncTaskExecutor))
                        .collect(Collectors.toList());

                allFutures.addAll(batchFutures);
            }

            // 等待全部完成
            CompletableFuture.allOf(allFutures.toArray(new CompletableFuture[0])).join();

            // 汇总结果
            int totalRows = 0;
            int successCount = 0;
            int failCount = 0;
            List<String> errors = new ArrayList<>();

            for (CompletableFuture<SyncStationGateResult> future : allFutures) {
                SyncStationGateResult result = future.join();
                if (result.isSuccess()) {
                    totalRows += result.getRows();
                    successCount++;
                } else {
                    failCount++;
                    errors.add(result.getStnm() + "(" + result.getStcd() + "): " + result.getErrorMsg());
                }
            }

            // 记录汇总日志
            new javalog().writelog(
                    "【水闸】并行同步完成：总计" + stationCount + "个站点，" +
                            "成功" + successCount + "个，失败" + failCount + "个，总入库" + totalRows + "行",
                    filePathName, "SWZZServiceGate");

            if (!errors.isEmpty() && errors.size() <= 20) {
                new javalog().writelog("【水闸】失败站点：" + String.join("; ", errors), filePathName, "SWZZServiceGate");
            }

            return totalRows;
        } catch (Exception e) {
            new javalog().writelog("【水闸】并行同步异常：" + e.getMessage(), filePathName, "SWZZServiceGate");
            return 0;
        }
    }

    // 水闸单站点同步（并行执行单元）
    private SyncStationGateResult syncSingleStationGate(V_ST_STBPRP_BTZDto model) {
        String stcd = model.getStcd();
        String stnm = model.getStnm();
        String tab = model.getTab();
        String tm = model.getTm();

        if (tm == null || tm.isEmpty()) {
            tm = tongbutm;
        }

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

        // 起点 = 本地最新时间 + 30秒（避免重拉已入库的最后一条）
        LocalDateTime start;
        try {
            start = LocalDateTime.parse(tm, formatter).plusSeconds(30);
        } catch (Exception e) {
            start = LocalDateTime.parse(tongbutm, formatter).plusSeconds(30);
        }
        // 终点 = 当前时间（不再锚定“tm+2天”，源端中断超过2天也能自动补回来）
        LocalDateTime now = LocalDateTime.now();
        // 回看上限：最多回补 MAX_LOOKBACK_DAYS 天，防止新站/长停站一次拉太久
        LocalDateTime floor = now.minusDays(MAX_LOOKBACK_DAYS);
        if (start.isBefore(floor)) {
            start = floor;
        }

        new javalog().writelog("开始同步水闸数据，水闸编码：" + stcd + ",起始时间:" + start.format(formatter) + "至"
                + now.format(formatter), filePathName, "SWZZServiceGate");

        int rows = 0;
        try {
            if (!"3".equals(model.getType())) {
                return SyncStationGateResult.success(stcd, stnm, rows);
            }
            double sfq = model.getSfq() != null ? model.getSfq() : 0;

            WindowResult wr = fetchAndSaveGateWindow(stcd, stnm, sfq, start, now);
            rows = wr.getGateRows();

            // ZTM/最新表更新用站码（ST_GATE_R/ST_WAS_R/st_stbprp_b_stcd 都以站码为键），
            // 直接写回本窗口拉到的最新数据时间，不再查表；工情/水位都算，只有水位的站也能推进 ZTM。
            if (wr.getMaxTm() != null) {
                rtsqstStbprpBStcdData.UpdateWaterDataGate(model.getType(), stcd, wr.getMaxTm());
                rtsqstGateRnewData.upsertByStcdTm(stcd, start.format(formatter));
                new javalog().writelog("【水闸】" + stnm + "(" + stcd + ")更新成功：", filePathName,
                        "SWZZServiceGate");
            }
            return SyncStationGateResult.success(stcd, stnm, rows);

        } catch (Exception e) {
            new javalog().writelog("【水闸】" + stnm + "(" + stcd + ")同步异常：" + e.getMessage(), filePathName,
                    "SWZZServiceGate");
            return SyncStationGateResult.failed(stcd, stnm, e.getMessage());
        }
    }

    // 带超时的水闸接口翻页拉取（30秒超时，异常返回 null 由调用方跳过）
    private ChuLaoBengZhaResponse fetchGatePage(String stcd, String stnm, String stime, String etime, int page) {
        try {
            CompletableFuture<ChuLaoBengZhaResponse> future = CompletableFuture
                    .supplyAsync(() -> shuizhaServer.getChuLaoBengZha(1000, page, stcd, stime, etime));
            return future.get(30, TimeUnit.SECONDS);
        } catch (Exception e) {
            new javalog().writelog("【水闸】" + stnm + "(" + stcd + ")API超时或异常：" + e.getMessage(), filePathName,
                    "SWZZServiceGate");
            return null;
        }
    }

    // ST_GATE_R 幂等分批入库（MERGE upsert），水闸/泵站共用
    private int batchUpsertGate(String stcd, String stnm, List<ST_GATE_RPojo> list) {
        int total = 0;
        int batchSize = 500;
        for (int i = 0; i < list.size(); i += batchSize) {
            int end = Math.min(i + batchSize, list.size());
            try {
                total += rtsqstGateRData.upsertAll(list.subList(i, end));
            } catch (Exception e) {
                new javalog().writelog("【闸泵工情】" + stnm + "(" + stcd + ")ST_GATE_R upsert 报错：" + e.getMessage(),
                        filePathName, "SWZZServiceGate");
            }
        }
        return total;
    }

    // 窗口拉取结果：工情入库行数 + 本窗口拉到的最新数据时间（DATETIME 最大值，工情/水位都算）
    @Data
    public static class WindowResult {
        private int gateRows;
        private String maxTm;
    }

    // 水闸：拉取 [winStart, winEnd] 窗口并 upsert 入库（分段+翻页），返回工情入库行数 + 本窗口最新数据时间
    private WindowResult fetchAndSaveGateWindow(String stcd, String stnm, double sfq, LocalDateTime winStart,
            LocalDateTime winEnd) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        int gateRows = 0;
        String maxTm = null;
        LocalDateTime cursor = winStart;
        while (cursor.isBefore(winEnd)) {
            LocalDateTime segEnd = cursor.plusDays(GATE_STEP_DAYS);
            if (segEnd.isAfter(winEnd)) {
                segEnd = winEnd;
            }
            String stime = cursor.format(formatter);
            String etime = segEnd.format(formatter);

            int page = 1;
            while (true) {
                ChuLaoBengZhaResponse resp = fetchGatePage(stcd, stnm, stime, etime, page);
                if (resp == null || resp.getData() == null) {
                    break;
                }
                int totalPage = resp.getData().getTotalPage();
                List<ChuLaoBengZhaResponse.ResultItem> result = resp.getData().getResult();
                if (result == null || result.isEmpty()) {
                    break;
                }
                // 记下本窗口最新数据时间（工情/水位都算，用于直接写回 ZTM）
                for (ChuLaoBengZhaResponse.ResultItem r : result) {
                    String dt = r.getDATETIME();
                    if (dt != null && !dt.isEmpty() && (maxTm == null || dt.compareTo(maxTm) > 0)) {
                        maxTm = dt;
                    }
                }
                GateWasData gd = transformUtil.transformToGateR(result, sfq);
                if (gd == null) {
                    break;
                }
                List<ST_GATE_RPojo> gateList = gd.getGateDate();
                if (gateList != null && !gateList.isEmpty()) {
                    batchUpsertGate(stcd, stnm, gateList);
                    gateRows += gateList.size();
                }
                List<swzzmodeserver.workserver.pojo.swzzrtsq.ST_WAS_RPojo> wasList = gd.getWasDate();
                if (wasList != null && !wasList.isEmpty()) {
                    try {
                        rtsqstWasRData.insertAll(wasList);
                    } catch (Exception e) {
                        // 水位入库异常不影响主流程
                    }
                }
                if (totalPage <= page || page >= MAX_PAGE) {
                    break;
                }
                page++;
            }
            cursor = segEnd;
        }
        WindowResult wr = new WindowResult();
        wr.setGateRows(gateRows);
        wr.setMaxTm(maxTm);
        return wr;
    }

    // 水闸同步结果封装类
    @Data
    public static class SyncStationGateResult {
        private String stcd;
        private String stnm;
        private boolean success;
        private int rows;
        private String errorMsg;

        public static SyncStationGateResult failed(String stcd, String stnm, String errorMsg) {
            SyncStationGateResult result = new SyncStationGateResult();
            result.setStcd(stcd);
            result.setStnm(stnm);
            result.setSuccess(false);
            result.setErrorMsg(errorMsg);
            return result;
        }

        public static SyncStationGateResult success(String stcd, String stnm, int rows) {
            SyncStationGateResult result = new SyncStationGateResult();
            result.setStcd(stcd);
            result.setStnm(stnm);
            result.setSuccess(true);
            result.setRows(rows);
            return result;
        }
    }

    private Integer updateSt_gate_rNew(String stcd) {
        if (stcd == null || stcd.isEmpty()) {
            return 0;
        }
        new javalog().writelog("开始更新站点[" + stcd + "]最新表", filePathName, "SWZZServiceGate");
        int count = rtsqstGateRnewData.upsertByStcd(stcd);
        new javalog().writelog("站点[" + stcd + "]最新表更新完成：" + count + "条", filePathName, "SWZZServiceGate");
        return count;
    }

    private Integer updateSt_gate_rNewAll() {
        new javalog().writelog("开始更新所有站点最新表", filePathName, "SWZZServiceGate");
        int count = rtsqstGateRnewData.upsertAll();
        new javalog().writelog("所有站点最新表更新完成：" + count + "条", filePathName, "SWZZServiceGate");
        return count;
    }

    // ==================== 并行同步配置 ====================
    private static final int MAX_CONCURRENT = 10; // 最多10个站点同时跑
    private static final int BATCH_SIZE = 50; // 每批提交50个任务

    // ==================== 水闸/泵站增量补录配置 ====================
    private static final int GATE_STEP_DAYS = 2; // 水闸：每段拉取天数（分段滚动，避免单窗口超过接口一页）
    private static final int BENG_STEP_DAYS = 5; // 泵站：每段拉取天数
    private static final int MAX_LOOKBACK_DAYS = 30; // 最多回补天数，超过的更早历史跳过（防止新站/长停站一次拉爆）
    private static final int MAX_PAGE = 200; // 单段最多翻页数，防止 totalPage 异常导致死循环

    // 雨水泵 - 并行化改造
    private Integer SyncRealDataGateBeng(List<V_ST_STBPRP_BTZDto> listItem) {
        if (listItem == null || listItem.isEmpty()) {
            return 0;
        }

        int stationCount = listItem.size();

        // 2. Semaphore 控制同时并发数
        Semaphore semaphore = new Semaphore(MAX_CONCURRENT);

        new javalog().writelog(
                "【市政泵站】开始并行同步，共" + stationCount + "个站点，最大并发数：" + MAX_CONCURRENT,
                filePathName, "SWZZServiceBeng");

        try {
            // 3. 分批提交（避免一次性创建过多 Future）
            List<CompletableFuture<SyncStationResult>> allFutures = new ArrayList<>();

            for (int i = 0; i < stationCount; i += BATCH_SIZE) {
                int end = Math.min(i + BATCH_SIZE, stationCount);
                List<V_ST_STBPRP_BTZDto> batch = listItem.subList(i, end);

                List<CompletableFuture<SyncStationResult>> batchFutures = batch.stream()
                        .map(model -> CompletableFuture.supplyAsync(
                                () -> {
                                    try {
                                        semaphore.acquire(); // 获取许可证
                                        try {
                                            return syncSingleStationBeng(model);
                                        } finally {
                                            semaphore.release(); // 释放许可证
                                        }
                                    } catch (InterruptedException e) {
                                        Thread.currentThread().interrupt();
                                        return SyncStationResult.failed(model.getAdmauth(), model.getStnm(), "线程被中断");
                                    }
                                },
                                syncTaskExecutor))
                        .collect(Collectors.toList());

                allFutures.addAll(batchFutures);
            }

            // 4. 等待全部完成
            CompletableFuture.allOf(allFutures.toArray(new CompletableFuture[0])).join();

            // 5. 汇总结果
            int totalRows = 0;
            int successCount = 0;
            int failCount = 0;
            List<String> errors = new ArrayList<>();

            for (CompletableFuture<SyncStationResult> future : allFutures) {
                SyncStationResult result = future.join();
                if (result.isSuccess()) {
                    totalRows += result.getRows();
                    successCount++;
                } else {
                    failCount++;
                    errors.add(result.getStnm() + "(" + result.getStcd() + "): " + result.getErrorMsg());
                }
            }

            // 6. 记录汇总日志
            new javalog().writelog(
                    "【市政泵站】并行同步完成：总计" + stationCount + "个站点，" +
                            "成功" + successCount + "个，失败" + failCount + "个，总入库" + totalRows + "行",
                    filePathName, "SWZZServiceBeng");

            if (!errors.isEmpty() && errors.size() <= 20) { // 错误太多只打印前20个
                new javalog().writelog("【市政泵站】失败站点：" + String.join("; ", errors), filePathName, "SWZZServiceBeng");
            }

            return totalRows;
        } catch (Exception e) {
            Thread.currentThread().interrupt();
            new javalog().writelog("【市政泵站】并行同步异常：" + e.getMessage(), filePathName, "SWZZServiceBeng");
            return 0;
        }
    }

    // 市政泵站单站点同步（并行执行单元）
    private SyncStationResult syncSingleStationBeng(V_ST_STBPRP_BTZDto model) {
        String stcd = model.getStcd();
        String stnm = model.getStnm();
        String tab = model.getTab();
        String tm = model.getTm();

        if (tm == null || tm.isEmpty()) {
            tm = tongbutm;
        }

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

        // 起点 = 本地最新时间 + 30秒
        LocalDateTime start;
        try {
            start = LocalDateTime.parse(tm, formatter).plusSeconds(30);
        } catch (Exception e) {
            start = LocalDateTime.parse(tongbutm, formatter).plusSeconds(30);
        }
        // 终点 = 当前时间（不再锚定“tm+5天”，源端中断超过5天也能自动补回来）
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime floor = now.minusDays(MAX_LOOKBACK_DAYS);
        if (start.isBefore(floor)) {
            start = floor;
        }

        int rows = 0;
        try {
            WindowResult wr = fetchAndSaveBengWindow(stcd, stnm, start, now);
            rows = wr.getGateRows();

            // ZTM/最新表更新用站码，直接写回本窗口拉到的最新数据时间，不再查表；工情/水位都算
            if (wr.getMaxTm() != null) {
                rtsqstStbprpBStcdData.UpdateWaterDataGate(model.getType(), stcd, wr.getMaxTm());
                rtsqstGateRnewData.upsertByStcdTm(stcd, start.format(formatter));
                new javalog().writelog("【市政泵站】" + stnm + "(" + stcd + ")更新成功：", filePathName,
                        "SWZZServiceBeng");
            }
            return SyncStationResult.success(stcd, stnm, rows);

        } catch (Exception e) {
            new javalog().writelog("【市政泵站】" + stnm + "(" + stcd + ")同步异常：" + e.getMessage(), filePathName,
                    "SWZZServiceBeng");
            return SyncStationResult.failed(stcd, stnm, e.getMessage());
        }
    }

    // 带超时的泵站接口翻页拉取（30秒超时，异常返回 null 由调用方跳过）
    private SZBZGKResponse fetchBengPage(String stcd, String stnm, String stime, String etime, int page) {
        try {
            CompletableFuture<SZBZGKResponse> future = CompletableFuture
                    .supplyAsync(() -> shuizhaServer.getSZBZGK(1000, page, stcd, stime, etime));
            return future.get(30, TimeUnit.SECONDS);
        } catch (Exception e) {
            new javalog().writelog("【市政泵站】" + stnm + "(" + stcd + ")API超时或异常：" + e.getMessage(), filePathName,
                    "SWZZServiceBeng");
            return null;
        }
    }

    // 泵站：拉取 [winStart, winEnd] 窗口并 upsert 入库（分段+翻页），返回工情入库行数 + 本窗口最新数据时间
    private WindowResult fetchAndSaveBengWindow(String stcd, String stnm, LocalDateTime winStart, LocalDateTime winEnd) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        int gateRows = 0;
        String maxTm = null;
        LocalDateTime cursor = winStart;
        while (cursor.isBefore(winEnd)) {
            LocalDateTime segEnd = cursor.plusDays(BENG_STEP_DAYS);
            if (segEnd.isAfter(winEnd)) {
                segEnd = winEnd;
            }
            String stime = cursor.format(formatter);
            String etime = segEnd.format(formatter);

            int page = 1;
            while (true) {
                SZBZGKResponse item = fetchBengPage(stcd, stnm, stime, etime, page);
                if (item == null || item.getData() == null) {
                    break;
                }
                int totalPage = item.getData().getTotalPage();
                List<SZBZGKResponse.ResultItem> result = item.getData().getResult();
                if (result == null || result.isEmpty()) {
                    break;
                }
                // 记下本窗口最新数据时间（工情/水位都算，用于直接写回 ZTM）
                for (SZBZGKResponse.ResultItem r : result) {
                    String dt = r.getDATETIME();
                    if (dt != null && !dt.isEmpty() && (maxTm == null || dt.compareTo(maxTm) > 0)) {
                        maxTm = dt;
                    }
                }

                List<ST_GATE_RPojo> st_gate_r = new ArrayList<>();
                List<swzzmodeserver.workserver.pojo.swzzrtsq.ST_WAS_RPojo> st_was_r = new ArrayList<>();
                result.forEach(obj -> {
                    ST_GATE_RPojo pojoGate = new ST_GATE_RPojo();
                    pojoGate.setSTCD(obj.getSTATIONID());
                    pojoGate.setTM(obj.getDATETIME());
                    pojoGate.setEXKEY("1");// 不知道几台泵，先按1台
                    pojoGate.setEQPTP("泵站状态");
                    pojoGate.setEQPNO("2");
                    double GTOPNUM = obj.getRPUMP_R() != null ? Double.valueOf(obj.getRPUMP_R()) : 0;// 雨水泵运行数量
                    double danQ = obj.getRPUMP_F() != null ? Double.valueOf(obj.getRPUMP_F()) : 0; // 雨水泵流量
                    pojoGate.setGTQ(GTOPNUM * danQ);
                    pojoGate.setGTOPNUM(GTOPNUM);
                    st_gate_r.add(pojoGate);

                    swzzmodeserver.workserver.pojo.swzzrtsq.ST_WAS_RPojo pojoWas = new swzzmodeserver.workserver.pojo.swzzrtsq.ST_WAS_RPojo();
                    pojoWas.setStcd(obj.getSTATIONID());
                    pojoWas.setTm(obj.getDATETIME());
                    pojoWas.setUpz(String.valueOf(obj.getPUMPLEVEL()));
                    st_was_r.add(pojoWas);
                });

                if (!st_gate_r.isEmpty()) {
                    batchUpsertGate(stcd, stnm, st_gate_r);
                    gateRows += st_gate_r.size();
                }
                if (!st_was_r.isEmpty()) {
                    try {
                        rtsqstWasRData.insertAll(st_was_r);
                    } catch (Exception e) {
                        new javalog().writelog(
                                "【市政泵站】" + stnm + "(" + stcd + ")水位的入库发生错误：" + e.getMessage(),
                                filePathName, "SWZZServiceBeng");
                    }
                }

                if (totalPage <= page || page >= MAX_PAGE) {
                    break;
                }
                page++;
            }
            cursor = segEnd;
        }
        WindowResult wr = new WindowResult();
        wr.setGateRows(gateRows);
        wr.setMaxTm(maxTm);
        return wr;
    }

    // 市政泵站同步结果封装类
    @Data
    public static class SyncStationResult {
        private String stcd;
        private String stnm;
        private boolean success;
        private int rows;
        private String errorMsg;

        public static SyncStationResult failed(String stcd, String stnm, String errorMsg) {
            SyncStationResult result = new SyncStationResult();
            result.setStcd(stcd);
            result.setStnm(stnm);
            result.setSuccess(false);
            result.setErrorMsg(errorMsg);
            return result;
        }

        public static SyncStationResult success(String stcd, String stnm, int rows) {
            SyncStationResult result = new SyncStationResult();
            result.setStcd(stcd);
            result.setStnm(stnm);
            result.setSuccess(true);
            result.setRows(rows);
            return result;
        }
    }
    // 水闸平台*****************************************************************************************************************

    /**
     * 历史雨量数据补录
     * 从源系统拉取指定时间范围的数据，已存在的记录更新 DRP，不存在的记录插入
     *
     * @param stime    开始时间 yyyy-MM-dd HH:mm:ss
     * @param etime    结束时间 yyyy-MM-dd HH:mm:ss
     * @param stcdList 站点列表（null 或空则补全部 type=2 雨量站）
     * @return 补录统计结果 Map
     */
    public Map<String, Object> repairHistoryPptnData(String stime, String etime, List<String> stcdList) {
        Map<String, Object> result = new HashMap<>();
        int totalFetched = 0;
        int totalAffected = 0;
        List<String> errors = new ArrayList<>();

        // 1. 获取需要补录的雨量站配置（上海水文总站 + 市气象局）
        List<String> sourceList = Arrays.asList("上海水文总站", "市气象局");
        List<V_ST_STBPRP_BTZDto> stations = rtsqstStbprpBData.GetSyncSTCD(
                (stcdList != null && !stcdList.isEmpty()) ? stcdList : null,
                Arrays.asList("2"), "1", sourceList);

        if (stations == null || stations.isEmpty()) {
            result.put("fetchedCount", 0);
            result.put("affectedCount", 0);
            result.put("stationCount", 0);
            result.put("errors", errors);
            return result;
        }

        // 2. 按来源汇总设备码，一次性批量预取，避免逐站查库
        Set<String> swDev = new LinkedHashSet<>(); // 上海水文总站 设备码
        Set<String> qxDev = new LinkedHashSet<>(); // 市气象局 设备码(=入库站码)
        Map<String, String> swDeviceToStation = new HashMap<>(); // 上海水文总站：设备码 → 站码
        for (V_ST_STBPRP_BTZDto station : stations) {
            String source = station.getSource();
            String admauth = station.getAdmauth();
            if (admauth == null) {
                continue;
            }
            for (String code : admauth.split(",")) {
                String c = code.trim();
                if (c.isEmpty()) {
                    continue;
                }
                if ("上海水文总站".equals(source)) {
                    swDev.add(c);
                    swDeviceToStation.put(c, station.getStcd());
                } else if ("市气象局".equals(source)) {
                    qxDev.add(c);
                }
            }
        }

        // 上海水文总站：一次拉取所有设备码 5 分钟数据，设备码→站码，再按站码分组
        Map<String, List<ST_PPTN_RPojo>> swByStation = new HashMap<>();
        if (!swDev.isEmpty()) {
            List<ST_PPTN_RPojo> rows = getRTSQ_5MINXZYLNew(new ArrayList<>(swDev), stime, etime);
            for (ST_PPTN_RPojo d : rows) {
                String stcd = swDeviceToStation.get(d.getSTCD());
                if (stcd != null) {
                    d.setSTCD(stcd);
                }
            }
            swByStation = rows.stream().collect(Collectors.groupingBy(ST_PPTN_RPojo::getSTCD));
        }

        // 市气象局：一次拉取（无 top 限制，避免截断），STCD 即入库站码
        Map<String, List<ST_PPTN_RPojo>> qxByDev = new HashMap<>();
        if (!qxDev.isEmpty()) {
            qxByDev = rtsqstPptnRData.selectListSL323NoLimit(new ArrayList<>(qxDev), stime, etime).stream()
                    .collect(Collectors.groupingBy(ST_PPTN_RPojo::getSTCD));
        }

        // 3. 逐站从批量结果取数据，分批 upsert（不再逐站查库）
        List<Map<String, Object>> details = new ArrayList<>();
        for (V_ST_STBPRP_BTZDto station : stations) {
            String stcd = station.getStcd();
            String stnm = station.getStnm();
            String source = station.getSource();
            String admauth = station.getAdmauth();

            int fetched = 0;
            int affected = 0;
            try {
                List<ST_PPTN_RPojo> sourceData = new ArrayList<>();
                if ("上海水文总站".equals(source)) {
                    List<ST_PPTN_RPojo> rows = swByStation.get(stcd);
                    if (rows != null) {
                        sourceData.addAll(rows);
                    }
                } else if ("市气象局".equals(source)) {
                    if (admauth != null) {
                        for (String code : admauth.split(",")) {
                            List<ST_PPTN_RPojo> rows = qxByDev.get(code.trim());
                            if (rows != null) {
                                sourceData.addAll(rows);
                            }
                        }
                    }
                }

                fetched = sourceData.size();
                totalFetched += fetched;

                // 分批 upsert，每批500条
                if (!sourceData.isEmpty()) {
                    int batchSize = 500;
                    for (int i = 0; i < sourceData.size(); i += batchSize) {
                        int end = Math.min(i + batchSize, sourceData.size());
                        List<ST_PPTN_RPojo> batch = sourceData.subList(i, end);
                        affected += rtsqstPptnRData.upsertAll(batch);
                    }
                    totalAffected += affected;
                }
                new javalog().writelog(
                        "历史雨量补录：" + stnm + "(" + stcd + ")[来源:" + source + "] 拉取" + fetched + "条，入库" + affected + "条",
                        filePathName, "SWZZServiceYL");
            } catch (Exception e) {
                new javalog().writelog(
                        "历史雨量补录异常：" + stnm + "(" + stcd + ") - " + e.getMessage(),
                        filePathName, "SWZZServiceYL");
                errors.add(stnm + "(" + stcd + "): " + e.getMessage());
            }

            Map<String, Object> detail = new HashMap<>();
            detail.put("stcd", stcd);
            detail.put("stnm", stnm);
            detail.put("source", source);
            detail.put("fetched", fetched);
            detail.put("affected", affected);
            details.add(detail);
        }

        result.put("fetchedCount", totalFetched);
        result.put("affectedCount", totalAffected);
        result.put("stationCount", stations.size());
        result.put("details", details);
        result.put("errors", errors);
        return result;
    }

    /**
     * 历史实时水文要素补录（水位/流量/风速风向/流速）
     * 从南瑞遥测库 wds.rtsq 拉取指定时间范围的数据，对
     * ST_RIVER_R / ST_TIDE_R / ST_FLOW_R / ST_WDWV_R / ST_VEL_R 做 MERGE
     * upsert（存在覆盖，不存在插入）。
     *
     * @param stime    开始时间 yyyy-MM-dd HH:mm:ss
     * @param etime    结束时间 yyyy-MM-dd HH:mm:ss
     * @param stcdList 站点列表（null 或空则补全部）
     * @param typeList 数据类型列表（1水位/5流量/8风速风向/9流速，null 或空则默认全部）
     * @return 补录统计结果 Map
     */
    public Map<String, Object> repairHistoryRealData(String stime, String etime, List<String> stcdList,
            List<String> typeList) {
        Map<String, Object> result = new HashMap<>();
        int totalFetched = 0;
        int totalAffected = 0;
        List<String> errors = new ArrayList<>();

        // 1. 获取实时要素站配置（来源=上海水文总站）
        List<String> types = (typeList != null && !typeList.isEmpty()) ? typeList
                : Arrays.asList("1", "5", "8", "9");
        List<V_ST_STBPRP_BTZDto> stations = rtsqstStbprpBData.GetSyncSTCD(
                (stcdList != null && !stcdList.isEmpty()) ? stcdList : null,
                types, "1", Arrays.asList("上海水文总站"));

        if (stations == null || stations.isEmpty()) {
            result.put("fetchedCount", 0);
            result.put("affectedCount", 0);
            result.put("stationCount", 0);
            result.put("details", new ArrayList<>());
            result.put("errors", errors);
            return result;
        }

        // 2. 按查询类型汇总所有设备码，一次性批量预取，避免逐站查库
        Set<String> waterDev = new LinkedHashSet<>(); // 水位 type=1
        Set<String> flowVelDev = new LinkedHashSet<>(); // 流量/流速 type=5/9
        Set<String> windDev = new LinkedHashSet<>(); // 风速风向 type=8
        for (V_ST_STBPRP_BTZDto station : stations) {
            String type = station.getType();
            String admauth = station.getAdmauth();
            if (admauth == null) {
                continue;
            }
            for (String code : admauth.split(",")) {
                String c = code.trim();
                if (c.isEmpty()) {
                    continue;
                }
                if ("1".equals(type)) {
                    waterDev.add(c);
                } else if ("5".equals(type) || "9".equals(type)) {
                    flowVelDev.add(c);
                } else if ("8".equals(type)) {
                    windDev.add(c);
                }
            }
        }

        Map<String, List<ST_WAS_RPojo>> waterByDev = new HashMap<>();
        Map<String, List<ST_WAS_RPojo>> flowVelByDev = new HashMap<>();
        Map<String, List<ST_WAS_RPojo>> windByDev = new HashMap<>();
        if (!waterDev.isEmpty()) {
            List<ST_WAS_RPojo> rows = rtevData.GetWaterDataHis(new ArrayList<>(waterDev), stime, etime);
            // 水位过滤异常值（与实时同步一致：UPZ 在 -15 ~ 15 之间）
            rows = rows.stream().filter(item -> {
                try {
                    double upz = Double.parseDouble(item.getUPZ());
                    return upz < 15 && upz > -15;
                } catch (Exception e) {
                    return false;
                }
            }).collect(Collectors.toList());
            waterByDev = rows.stream().collect(Collectors.groupingBy(ST_WAS_RPojo::getSTCD));
        }
        if (!flowVelDev.isEmpty()) {
            flowVelByDev = rtevData.GetWaterDataLLHis(new ArrayList<>(flowVelDev), stime, etime).stream()
                    .collect(Collectors.groupingBy(ST_WAS_RPojo::getSTCD));
        }
        if (!windDev.isEmpty()) {
            windByDev = rtevData.GetWaterDataFX(new ArrayList<>(windDev), stime, etime).stream()
                    .collect(Collectors.groupingBy(ST_WAS_RPojo::getSTCD));
        }

        // 3. 逐站从批量结果取自己的设备数据，变换 + upsert（不再逐站查库）
        List<Map<String, Object>> details = new ArrayList<>();
        for (V_ST_STBPRP_BTZDto station : stations) {
            String stcd = station.getStcd();
            String stnm = station.getStnm();
            String type = station.getType();
            String tab = station.getTab();
            String admauth = station.getAdmauth();

            int fetched = 0;
            int affected = 0;
            try {
                Map<String, List<ST_WAS_RPojo>> byDev = "1".equals(type) ? waterByDev
                        : ("8".equals(type) ? windByDev : flowVelByDev);
                List<ST_WAS_RPojo> sourceData = new ArrayList<>();
                if (admauth != null) {
                    for (String code : admauth.split(",")) {
                        List<ST_WAS_RPojo> rows = byDev.get(code.trim());
                        if (rows != null) {
                            sourceData.addAll(rows);
                        }
                    }
                }
                fetched = sourceData.size();
                totalFetched += fetched;

                if (!sourceData.isEmpty()) {
                    if ("1".equals(type)) {
                        if ("st_tide_r".equals(tab)) {
                            affected = batchUpsertTide(SyncWaterDataToListTide(sourceData, station));
                        } else {
                            affected = batchUpsertRiver(SyncWaterDataToListRiver(sourceData, station));
                        }
                    } else if ("5".equals(type)) {
                        affected = batchUpsertFlow(SyncWaterDataToListFlow(sourceData, station));
                    } else if ("8".equals(type)) {
                        affected = batchUpsertWdwv(SyncWaterDataToListFengRtev(sourceData, station));
                    } else if ("9".equals(type)) {
                        affected = batchUpsertVel(SyncWaterDataToListVel(sourceData, station));
                    }
                    totalAffected += affected;
                }
                new javalog().writelog("历史实时要素补录：" + stnm + "(" + stcd + ")[类型:" + type + "] 拉取" + fetched
                        + "条，入库" + affected + "条", filePathName, "SWZZServiceBL");
            } catch (Exception e) {
                new javalog().writelog("历史实时要素补录异常：" + stnm + "(" + stcd + ")[类型:" + type + "] - " + e.getMessage(),
                        filePathName, "SWZZServiceBL");
                errors.add(stnm + "(" + stcd + ")[类型:" + type + "]: " + e.getMessage());
            }

            Map<String, Object> detail = new HashMap<>();
            detail.put("stcd", stcd);
            detail.put("stnm", stnm);
            detail.put("type", type);
            detail.put("fetched", fetched);
            detail.put("affected", affected);
            details.add(detail);
        }

        result.put("fetchedCount", totalFetched);
        result.put("affectedCount", totalAffected);
        result.put("stationCount", stations.size());
        result.put("details", details);
        result.put("errors", errors);
        return result;
    }

    private int batchUpsertRiver(List<ST_RIVER_RPojo> list) {
        int total = 0;
        int batchSize = 500;
        for (int i = 0; i < list.size(); i += batchSize) {
            int end = Math.min(i + batchSize, list.size());
            total += stRiverRData.upsertAll(list.subList(i, end));
        }
        return total;
    }

    private int batchUpsertTide(List<ST_TIDE_RPojo> list) {
        int total = 0;
        int batchSize = 500;
        for (int i = 0; i < list.size(); i += batchSize) {
            int end = Math.min(i + batchSize, list.size());
            total += stTideRData.upsertAll(list.subList(i, end));
        }
        return total;
    }

    private int batchUpsertFlow(List<ST_FLOW_RPojo> list) {
        int total = 0;
        int batchSize = 500;
        for (int i = 0; i < list.size(); i += batchSize) {
            int end = Math.min(i + batchSize, list.size());
            total += stFlowRData.upsertAll(list.subList(i, end));
        }
        return total;
    }

    private int batchUpsertWdwv(List<ST_WDWV_RPojo> list) {
        int total = 0;
        int batchSize = 500;
        for (int i = 0; i < list.size(); i += batchSize) {
            int end = Math.min(i + batchSize, list.size());
            total += stWdwvRData.upsertAll(list.subList(i, end));
        }
        return total;
    }

    private int batchUpsertVel(List<ST_VEL_RPojo> list) {
        int total = 0;
        int batchSize = 500;
        for (int i = 0; i < list.size(); i += batchSize) {
            int end = Math.min(i + batchSize, list.size());
            total += stVelRData.upsertAll(list.subList(i, end));
        }
        return total;
    }

    /**
     * 雨量补录修正同步（市气象局 + 上海水文总站，存在更新、不存在插入）
     * 对 ST_PPTN_R 做 MERGE upsert：已存在的 (STCD, TM) 覆盖更新，缺失的插入。
     *
     * 背景：源库的补录/修正数据无法通过增量方式发现，只能周期性回看已入库
     * 时间段的源数据来捕获（既补缺失数据，也覆盖被改过的值）。
     *
     * @param stimeParam 基准时间（窗口结束时间），null 或空则取当前时间，格式 yyyy-MM-dd HH:mm:ss
     * @param sourceParam 数据来源（单位），逗号分隔，如"市气象局"/"上海水文总站"，null 或空则两个都查
     * @param hours      往前回看小时数，默认 4
     * @param stcdList   站点列表，null 或空则全部雨量站
     * @return 统计结果 Map
     */
    public Map<String, Object> syncRecentPptnQixiang(String stimeParam, String sourceParam, int hours,
            List<String> stcdList) {
        Map<String, Object> result = new HashMap<>();
        int totalFetched = 0;
        int totalAffected = 0;
        int stationCount = 0;
        List<String> errors = new ArrayList<>();

        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        LocalDateTime baseTime;
        if (stimeParam != null && !stimeParam.isEmpty()) {
            baseTime = LocalDateTime.parse(stimeParam, fmt);
        } else {
            baseTime = LocalDateTime.now();
        }
        String etime = baseTime.format(fmt);
        String tm = baseTime.minusHours(hours).format(fmt);

        new javalog().writelog(
                "雨量补录修正开始：时间窗口 " + tm + " ~ " + etime,
                filePathName, "SWZZServiceYL_BL");

        try {
            // 1. 获取雨量站配置（TYPE=2，来源可由 sourceParam 指定，默认市气象局 + 上海水文总站）
            List<String> sourceList = (sourceParam != null && !sourceParam.isEmpty())
                    ? Arrays.asList(sourceParam.split(","))
                    : Arrays.asList("市气象局", "上海水文总站");
            List<V_ST_STBPRP_BTZDto> stations = rtsqstStbprpBData.GetSyncSTCD(
                    (stcdList != null && !stcdList.isEmpty()) ? stcdList : null,
                    Arrays.asList("2"), "1", sourceList);

            if (stations == null || stations.isEmpty()) {
                result.put("fetchedCount", 0);
                result.put("affectedCount", 0);
                result.put("stationCount", 0);
                result.put("timeWindow", tm + " ~ " + etime);
                result.put("errors", errors);
                new javalog().writelog("雨量补录修正：未找到站点配置", filePathName, "SWZZServiceYL_BL");
                return result;
            }
            stationCount = stations.size();

            // 2. 按来源拆设备码（上海水文总站设备码需映射回站码）
            Set<String> swDev = new LinkedHashSet<>();
            Set<String> qxDev = new LinkedHashSet<>();
            Map<String, String> swDevToStation = new HashMap<>();
            for (V_ST_STBPRP_BTZDto s : stations) {
                String source = s.getSource();
                String admauth = s.getAdmauth();
                if (admauth == null || admauth.isEmpty()) {
                    continue;
                }
                for (String code : admauth.split(",")) {
                    String c = code.trim();
                    if (c.isEmpty()) {
                        continue;
                    }
                    if ("上海水文总站".equals(source)) {
                        swDev.add(c);
                        swDevToStation.put(c, s.getStcd());
                    } else if ("市气象局".equals(source)) {
                        qxDev.add(c);
                    }
                }
            }

            // 3. 批量拉取两个来源
            List<ST_PPTN_RPojo> allPptn = new ArrayList<>();
            if (!swDev.isEmpty()) {
                // 上海水文总站：5 分钟数据（wds.TSDB），设备码 → 站码
                List<ST_PPTN_RPojo> swRows = getRTSQ_5MINXZYLNew(new ArrayList<>(swDev), tm, etime);
                for (ST_PPTN_RPojo d : swRows) {
                    String stcd = swDevToStation.get(d.getSTCD());
                    if (stcd != null) {
                        d.setSTCD(stcd);
                    }
                }
                allPptn.addAll(swRows);
            }
            if (!qxDev.isEmpty()) {
                // 市气象局：SL323 源，STCD 即站码
                allPptn.addAll(rtsqstPptnRData.selectListSL323NoLimit(new ArrayList<>(qxDev), tm, etime));
            }
            totalFetched = allPptn.size();

            new javalog().writelog(
                    "雨量补录修正：拉取源数据 " + totalFetched + " 条",
                    filePathName, "SWZZServiceYL_BL");

            // 4. 分批 MERGE upsert（存在更新、不存在插入）
            if (!allPptn.isEmpty()) {
                int batchSize = 500;
                int batches = (allPptn.size() + batchSize - 1) / batchSize;
                for (int i = 0; i < allPptn.size(); i += batchSize) {
                    int end = Math.min(i + batchSize, allPptn.size());
                    List<ST_PPTN_RPojo> batch = allPptn.subList(i, end);
                    try {
                        totalAffected += rtsqstPptnRData.upsertAll(batch);
                    } catch (Exception e) {
                        new javalog().writelog(
                                "雨量补录修正 upsert 第" + ((i / batchSize) + 1) + "/" + batches + "批报错：" + e.getMessage(),
                                filePathName, "SWZZServiceYL_BL");
                        errors.add("批量 upsert 第" + ((i / batchSize) + 1) + "批: " + e.getMessage());
                    }
                }
            }

        } catch (Exception e) {
            new javalog().writelog(
                    "雨量补录修正异常：" + e.getMessage(),
                    filePathName, "SWZZServiceYL_BL");
            errors.add("全局异常: " + e.getMessage());
        }

        new javalog().writelog(
                "雨量补录修正完成：站点数=" + stationCount + "，拉取=" + totalFetched
                        + "，更新/插入=" + totalAffected,
                filePathName, "SWZZServiceYL_BL");

        result.put("fetchedCount", totalFetched);
        result.put("affectedCount", totalAffected);
        result.put("stationCount", stationCount);
        result.put("timeWindow", tm + " ~ " + etime);
        result.put("errors", errors);
        return result;
    }

    /**
     * 闸泵工情（ST_GATE_R）历史补录：指定站点 + 时间范围强制回拉并 upsert（存在更新、不存在插入）。
     * 用于断点超过 MAX_LOOKBACK_DAYS 天的老缺口，或人工指定某段历史。
     *
     * @param mtype    数据来源："水利中心"(水闸) / "市排水中心"(泵站)，null 或空则两个都补
     * @param stime    开始时间 yyyy-MM-dd HH:mm:ss
     * @param etime    结束时间 yyyy-MM-dd HH:mm:ss
     * @param stcdList 站点列表，null 或空则补全部
     * @return 补录统计结果 Map（stationCount/affectedCount/details/errors）
     */
    public Map<String, Object> repairGateData(String mtype, String stime, String etime, List<String> stcdList) {
        Map<String, Object> result = new HashMap<>();
        int totalAffected = 0;
        List<String> errors = new ArrayList<>();
        List<Map<String, Object>> details = new ArrayList<>();

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        LocalDateTime winStart;
        LocalDateTime winEnd;
        try {
            winStart = LocalDateTime.parse(stime, formatter);
            winEnd = LocalDateTime.parse(etime, formatter);
        } catch (Exception e) {
            result.put("error", "时间格式错误，应为 yyyy-MM-dd HH:mm:ss");
            return result;
        }
        if (!winStart.isBefore(winEnd)) {
            result.put("error", "开始时间必须早于结束时间");
            return result;
        }

        List<String> sourceList = (mtype != null && !mtype.isEmpty())
                ? Arrays.asList(mtype)
                : Arrays.asList("水利中心", "市排水中心");

        // type=3 工情站点
        List<V_ST_STBPRP_BTZDto> stations = rtsqstStbprpBData.GetSyncSTCD(
                (stcdList != null && !stcdList.isEmpty()) ? stcdList : null,
                Arrays.asList("3"), "1", sourceList);

        if (stations == null || stations.isEmpty()) {
            result.put("stationCount", 0);
            result.put("affectedCount", 0);
            result.put("details", details);
            result.put("errors", errors);
            return result;
        }

        for (V_ST_STBPRP_BTZDto station : stations) {
            String stcd = station.getStcd();
            String stnm = station.getStnm();
            String source = station.getSource();
            String tab = station.getTab();
            int affected = 0;

            // 非工情表 或 站码缺失的站直接跳过
            if (!"st_gate_r".equals(tab) || stcd == null || stcd.trim().isEmpty()) {
                continue;
            }

            try {
                WindowResult wr = new WindowResult();
                if ("水利中心".equals(source)) {
                    double sfq = station.getSfq() != null ? station.getSfq() : 0;
                    wr = fetchAndSaveGateWindow(stcd, stnm, sfq, winStart, winEnd);
                } else if ("市排水中心".equals(source)) {
                    wr = fetchAndSaveBengWindow(stcd, stnm, winStart, winEnd);
                }
                affected = wr.getGateRows();
                totalAffected += affected;

                // 直接写回本窗口拉到的最新数据时间（工情/水位都算），不再查表
                if (wr.getMaxTm() != null) {
                    rtsqstStbprpBStcdData.UpdateWaterDataGate(station.getType(), stcd, wr.getMaxTm());
                }
                // 按站点增量刷新最新表（轻量，避免 upsertAll 全表扫描在达梦上触发“undo版本太旧”）
                rtsqstGateRnewData.upsertByStcdTm(stcd, stime);
                new javalog().writelog("闸泵工情补录：" + stnm + "(" + stcd + ")[来源:" + source + "] 入库" + affected + "条",
                        filePathName, "SWZZServiceGate_BL");
            } catch (Exception e) {
                new javalog().writelog("闸泵工情补录异常：" + stnm + "(" + stcd + ")[来源:" + source + "] - " + e.getMessage(),
                        filePathName, "SWZZServiceGate_BL");
                errors.add(stnm + "(" + stcd + "): " + e.getMessage());
            }

            Map<String, Object> detail = new HashMap<>();
            detail.put("stcd", stcd);
            detail.put("admauth", station.getAdmauth());
            detail.put("stnm", stnm);
            detail.put("source", source);
            detail.put("affected", affected);
            details.add(detail);
        }

        result.put("stationCount", stations.size());
        result.put("affectedCount", totalAffected);
        result.put("details", details);
        result.put("errors", errors);
        return result;
    }
}
