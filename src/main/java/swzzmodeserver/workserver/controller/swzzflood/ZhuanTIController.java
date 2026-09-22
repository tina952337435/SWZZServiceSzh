package swzzmodeserver.workserver.controller.swzzflood;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import org.apache.commons.lang3.time.StopWatch;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import swzzmodeserver.tools.CommonUtills;
import swzzmodeserver.tools.FieldIsValid;
import swzzmodeserver.tools.ParamField;
import swzzmodeserver.tools.ResultUtils;
import swzzmodeserver.workserver.data.swzzflood.Flood_ST_STBPRP_BData;
import swzzmodeserver.workserver.data.swzzflood.HY_DP_CData;
import swzzmodeserver.workserver.data.swzzflood.RTSQData;
import swzzmodeserver.workserver.data.swzzflood.ST_PPTNDAY_R_SQTZData;
import swzzmodeserver.workserver.data.swzzflood.ST_TIDEHL_RData;
import swzzmodeserver.workserver.data.swzzflood.ST_TIDE_RData;
import swzzmodeserver.workserver.data.swzzflood.XQKB_BPRP_BData;
import swzzmodeserver.workserver.data.swzzflood.ZhuantiData;
import swzzmodeserver.workserver.data.swzzflood.Zhuanti_tzData;
import swzzmodeserver.workserver.data.swzzrtsq.RTSQST_PPTN_RData;
import swzzmodeserver.workserver.data.zjtyphoon.ZJ_LANDData;
import swzzmodeserver.workserver.data.zjtyphoon.ZJ_TFLSLJData;
import swzzmodeserver.workserver.data.zjtyphoon.ZJ_TFFLData;
import swzzmodeserver.workserver.pojo.swzzflood.Flood_ST_STBPRP_BDto;
import swzzmodeserver.workserver.pojo.swzzflood.HY_DP_CPojo;
import swzzmodeserver.workserver.pojo.swzzflood.ST_PPTNDAY_R_SQTZPojo;
import swzzmodeserver.workserver.pojo.swzzflood.ST_TIDEHL_RPojo;
import swzzmodeserver.workserver.pojo.swzzflood.ST_TIDE_RPojo;
import swzzmodeserver.workserver.pojo.swzzflood.ST_WAS_RPojo;
import swzzmodeserver.workserver.pojo.swzzflood.SaveZhuantiTZParam;
import swzzmodeserver.workserver.pojo.swzzflood.UpdateZhuantiTZParam;
import swzzmodeserver.workserver.pojo.swzzflood.XQKB_BPRP_BPojo;
import swzzmodeserver.workserver.pojo.swzzflood.ZHUANTIReport;
import swzzmodeserver.workserver.pojo.swzzflood.ZHUANTIReportParam;
import swzzmodeserver.workserver.pojo.swzzflood.ZhuantiPojo;
import swzzmodeserver.workserver.pojo.swzzflood.Zhuanti_tzPojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.GetWaterViewNewPojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_PPTN_RPojo;
import swzzmodeserver.workserver.pojo.zjtyphoon.ZJ_LANDPojo;
import swzzmodeserver.workserver.pojo.zjtyphoon.ZJ_TFLSLJPojo;
import swzzmodeserver.workserver.server.swzzrtsq.GetWaterViewNewServer;
import swzzmodeserver.workserver.pojo.zjtyphoon.ZJ_TFFLPojo;
import swzzmodeserver.workserver.service.swzzwater.ST_PPTN_RService;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/SWZZ_FLOOD_ZhuanTi")
public class ZhuanTIController {
    @Autowired
    private ZhuantiData data;
    @Autowired
    private Zhuanti_tzData zhuantiTzData;
    @Autowired
    private XQKB_BPRP_BData xqkbBprpBData;
    @Autowired
    private Flood_ST_STBPRP_BData floodStStbprpBData;
    @Autowired
    private RTSQData rtsqData;
    @Autowired
    private RTSQST_PPTN_RData rtsqstPptnRData;
    @Autowired
    private ST_TIDE_RData stTideRData;
    @Autowired
    private ST_TIDEHL_RData stTidehlRData;
    @Autowired
    private ST_PPTNDAY_R_SQTZData stPptndayRSqtzData;
    @Autowired
    private ZJ_LANDData zjLandData;
    @Autowired
    private ZJ_TFLSLJData zjTflsljData;
    @Autowired
    private ZJ_TFFLData zjTfflData;
    @Autowired
    private HY_DP_CData hyDpCData;
    @Autowired
    private ST_PPTN_RService stPptnRService;

    @Autowired
    private GetWaterViewNewServer server;

    @RequestMapping("/selectZhuanTiList")
    public ResultUtils selectZhuanTiList(@RequestBody ParamField paramField) {
        StopWatch watch = new StopWatch();
        watch.start();
        String ddwj = "", key = "";
        Integer pageIndex = null, pageSize = null;
        List<String> idList = new ArrayList<>();
        ParamField params = FieldIsValid.getColumnName(paramField, ParamField.class);
        if (CommonUtills.isEmpty(params)) {
            watch.stop();
            return new ResultUtils<>(null, "存在非法字符", false, -1, watch.getTime());
        }
        if (null != paramField.getStcd()) {
            idList = Arrays.asList(paramField.getStcd().split(","));
        }
        if (null != paramField.getDdwj()) {
            ddwj = paramField.getDdwj();
        }
        if (null != paramField.getKwtxt()) {
            key = paramField.getKwtxt();
        }
        if (null != paramField.getPageindex() && null != paramField.getPagesize()) {
            pageIndex = Integer.parseInt(paramField.getPageindex());
            pageSize = Integer.parseInt(paramField.getPagesize());
            PageHelper.startPage(pageIndex, pageSize);
            List<ZhuantiPojo> zhuantiList = data.selectZhuanTiList(idList, ddwj, key);
            watch.stop();
            PageInfo<ZhuantiPojo> pageInfo = new PageInfo<>(zhuantiList);
            if (pageInfo.getList().size() > 0) {
                return new ResultUtils<List>(pageInfo.getList(), "操作成功", true, pageInfo.getSize(),
                        pageInfo.getPageNum(), pageInfo.getPages(), pageInfo.getTotal(), zhuantiList.size(),
                        watch.getTime());
            } else {
                return new ResultUtils<List>(null, "操作成功", false, pageInfo.getSize(), pageInfo.getPageNum(),
                        pageInfo.getPages(), pageInfo.getTotal(), zhuantiList.size(), watch.getTime());
            }
        }
        List<ZhuantiPojo> zhuantiList = data.selectZhuanTiList(idList, ddwj, key);
        watch.stop();
        if (zhuantiList.size() > 0) {
            return new ResultUtils<List>(zhuantiList, "操作成功", true, zhuantiList.size(), watch.getTime());
        } else {
            return new ResultUtils<List>(null, "操作成功", false, zhuantiList.size(), watch.getTime());
        }
    }

    @RequestMapping("/add")
    public ResultUtils add(@RequestBody ZhuantiPojo bpPojo) {
        StopWatch watch = new StopWatch();
        watch.start();
        if (CommonUtills.isEmpty(FieldIsValid.getColumnName(bpPojo, ZhuantiPojo.class))) {
            watch.stop();
            return new ResultUtils<>(null, "存在非法字符", false, -1, watch.getTime());
        }
        Integer num = data.insertOne(bpPojo);
        watch.stop();
        if (num > 0) {
            return new ResultUtils<>(num, "操作成功", true, num, watch.getTime());
        } else {
            return new ResultUtils<>(num, "操作成功", false, num, watch.getTime());
        }
    }

    @RequestMapping("/modify")
    public ResultUtils modify(@RequestBody ZhuantiPojo bpPojo) {
        StopWatch watch = new StopWatch();
        watch.start();
        if (CommonUtills.isEmpty(FieldIsValid.getColumnName(bpPojo, ZhuantiPojo.class))) {
            watch.stop();
            return new ResultUtils<>(null, "存在非法字符", false, -1, watch.getTime());
        }
        Integer num = data.upDateOne(bpPojo);
        watch.stop();
        if (num > 0) {
            return new ResultUtils<>(num, "操作成功", true, num, watch.getTime());
        } else {
            return new ResultUtils<>(num, "操作成功", false, num, watch.getTime());
        }
    }

    @RequestMapping("/remove")
    public ResultUtils remove(@RequestBody ParamField bpPojo) {
        StopWatch watch = new StopWatch();
        watch.start();
        String ID = "";
        if (CommonUtills.isEmpty(FieldIsValid.getColumnName(bpPojo, ParamField.class))) {
            watch.stop();
            return new ResultUtils<>(null, "存在非法字符", false, -1, watch.getTime());
        }
        if (null != bpPojo.getStcd()) {
            ID = bpPojo.getStcd();
        }
        Integer num = data.deleteOne(ID);
        watch.stop();
        if (num > 0) {
            return new ResultUtils<>(num, "操作成功", true, num, watch.getTime());
        } else {
            return new ResultUtils<>(num, "操作成功", false, num, watch.getTime());
        }
    }

    @RequestMapping("/batchResult/{pattem}")
    public ResultUtils batchResult(@PathVariable("pattem") String pattem, @RequestBody List<ZhuantiPojo> bpPojo) {
        StopWatch watch = new StopWatch();
        watch.start();
        String type = "";
        if (CommonUtills.isEmpty(FieldIsValid.getListColumnName(bpPojo, ZhuantiPojo.class))
                || !FieldIsValid.isValid(pattem)) {
            watch.stop();
            return new ResultUtils<>(null, "存在非法字符", false, -1, watch.getTime());
        }
        if (null != pattem) {
            type = pattem;
        }
        Integer num = 0;
        int count = 80;
        int number = bpPojo.size() / count;
        if (bpPojo.size() % count != 0) {
            number += 1;
        }
        List<ZhuantiPojo> list = new ArrayList<>();
        for (int i = 0; i < number; i++) {
            if (i == number - 1) {
                list = bpPojo.subList(count * i, bpPojo.size());
            } else {
                list = bpPojo.subList(count * i, count * (i + 1));
            }
            if (type.equals("true")) {
                num += data.upDateAll(list);
            } else {
                num += data.insertAll(list);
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
    public ResultUtils batchRemove(@RequestBody ParamField bpPojo) {
        StopWatch watch = new StopWatch();
        watch.start();
        if (CommonUtills.isEmpty(FieldIsValid.getColumnName(bpPojo, ParamField.class))) {
            watch.stop();
            return new ResultUtils<>(null, "存在非法字符", false, -1, watch.getTime());
        }
        List<String> stringList = new ArrayList<>();
        if (bpPojo.getStcd() != null) {
            stringList = Arrays.asList(bpPojo.getStcd().split(","));
        }
        Integer num = 0;
        int count = 80;
        int number = stringList.size() / count;
        if (stringList.size() % count != 0) {
            number += 1;
        }
        List<String> list = new ArrayList<>();
        for (int i = 0; i < number; i++) {
            if (i == number - 1) {
                list = stringList.subList(count * i, stringList.size());
            } else {
                list = stringList.subList(count * i, count * (i + 1));
            }
            num += data.deleteAll(list);
        }
        watch.stop();
        if (num > 0) {
            return new ResultUtils<>(num, "操作成功", true, num, watch.getTime());
        } else {
            return new ResultUtils<>(num, "操作成功", false, num, watch.getTime());
        }
    }

    /**
     * 更新专题调整：把台风登陆地点（ZJ_LAND.landaddress）和登陆风级（ZJ_TFFL.ZJ_GRADE）
     * 回填到专题表（ZHUANTI.ADDRESS / SHIJIAN），跨库（floodtidedata + zjtyphoon）
     */
    @RequestMapping("/updateZhuantiTZ")
    public ResultUtils updateZhuantiTZ(@RequestBody UpdateZhuantiTZParam param) {
        StopWatch watch = new StopWatch();
        watch.start();
        try {
            String stime = param.getSTIME();
            String etime = param.getETIME();
            String tfbh = param.getTFBH();

            // 1. 查专题（内存过滤 STM/STATUS）
            List<ZhuantiPojo> listZT = new ArrayList<>();
            List<ZhuantiPojo> allZt = data.selectList(null);
            if (allZt != null) {
                for (ZhuantiPojo p : allZt) {
                    if (p == null || p.getSTM() == null)
                        continue;
                    if (stime != null && !stime.isEmpty() && p.getSTM().compareTo(stime) < 0)
                        continue;
                    // C# 原逻辑是 STM >= ETIME（疑似应为 <=），此处忠实保留
                    if (etime != null && !etime.isEmpty() && p.getSTM().compareTo(etime) < 0)
                        continue;
                    if (tfbh != null && !tfbh.isEmpty() && !tfbh.equals(p.getSTATUS()))
                        continue;
                    listZT.add(p);
                }
            }

            // 2. 查台风登陆表（按 landtime 过滤，内存过滤 tfbh）
            List<ZJ_LANDPojo> listLAND = zjLandData.selectList(null, null, stime, etime, null, null, null);
            if (listLAND == null)
                listLAND = new ArrayList<>();

            // 3. 查台风路径表（按台风编号列表）
            List<String> aggTFBH = new ArrayList<>();
            for (ZhuantiPojo p : listZT) {
                if (p.getSTATUS() != null && !aggTFBH.contains(p.getSTATUS()))
                    aggTFBH.add(p.getSTATUS());
            }
            List<ZJ_TFLSLJPojo> listLJ = zjTflsljData.selectList(null, null, null, null, aggTFBH, null, null);
            if (listLJ == null)
                listLJ = new ArrayList<>();
            listLJ.sort(Comparator.comparing(ZJ_TFLSLJPojo::getZJ_RQSJ, Comparator.nullsLast(String::compareTo)));

            // 4. 查台风风级表（全表）
            List<ZJ_TFFLPojo> listFL = zjTfflData.selectList(null, null, null, null, null, null, null);
            if (listFL == null)
                listFL = new ArrayList<>();

            // 5. 关联计算：登陆地点 + 风级
            List<ZhuantiPojo> listZTNew = new ArrayList<>();
            for (ZhuantiPojo u : listZT) {
                StringBuilder landAddress = new StringBuilder();
                StringBuilder grade = new StringBuilder();
                for (ZJ_LANDPojo item : listLAND) {
                    if (item == null || !u.getSTATUS().equals(item.getTfbh()))
                        continue;
                    landAddress.append(item.getLandaddress()).append(",");
                    for (ZJ_TFLSLJPojo lj : listLJ) {
                        if (lj == null || !u.getSTATUS().equals(lj.getZJ_TFBH()))
                            continue;
                        if (lj.getZJ_RQSJ() == null || item.getLandtime() == null)
                            continue;
                        if (lj.getZJ_RQSJ().compareTo(item.getLandtime()) < 0)
                            continue;
                        int fs = lj.getZJ_ZXFS() == null ? 0 : lj.getZJ_ZXFS();
                        for (ZJ_TFFLPojo fl : listFL) {
                            if (fl == null || fl.getZJ_Fmin() == null || fl.getZJ_Fmax() == null)
                                continue;
                            if (fl.getZJ_Fmin() <= fs && fl.getZJ_Fmax() >= fs) {
                                grade.append(fl.getZJ_GRADE()).append("级,");
                                break;
                            }
                        }
                        break;
                    }
                }
                if (landAddress.length() > 0)
                    landAddress.setLength(landAddress.length() - 1);
                if (grade.length() > 0)
                    grade.setLength(grade.length() - 1);
                u.setADDRESS(landAddress.toString());
                u.setSHIJIAN(grade.toString());
                listZTNew.add(u);
            }

            // 6. 批量更新
            int total = 0;
            if (!listZTNew.isEmpty()) {
                total = data.upDateAll(listZTNew);
            }
            watch.stop();
            return new ResultUtils<>(total, "操作成功", true, total, watch.getTime());
        } catch (Exception e) {
            watch.stop();
            return new ResultUtils<>(null, "操作失败：" + e.getMessage(), false, -1, watch.getTime());
        }
    }

    /**
     * 专题区域参数：按专题（提供2023）算面雨量
     * - 2020 年前：HY_DP_C 按天累加平均
     * - 2020 年后：WATER_ST_PPTN_RCUSTOMLIST 32 站点累加平均
     */
    @RequestMapping("/ZHUANTIArea")
    public ResultUtils zhuantiArea(@RequestBody UpdateZhuantiTZParam param) {
        StopWatch watch = new StopWatch();
        watch.start();
        try {
            List<ZhuantiPojo> allZt = data.selectZhuanTiList(null, "提供2023", null);
            List<ZhuantiPojo> listZT = new ArrayList<>();
            if (allZt != null) {
                for (ZhuantiPojo p : allZt) {
                    if (p == null || p.getSTM() == null || p.getETM() == null)
                        continue;
                    if (param.getTFBH() != null && !param.getTFBH().isEmpty()
                            && !param.getTFBH().equals(p.getSTATUS()))
                        continue;
                    listZT.add(p);
                }
            }

            List<Map<String, Object>> result = new ArrayList<>();
            for (ZhuantiPojo u : listZT) {
                String stime = u.getSTM();
                String etime = u.getETM();
                String drp;
                int year = parseYear(stime);
                if (year <= 2020) {
                    drp = calcAreaDrpBefore2020(stime, etime);
                } else {
                    drp = calcAreaDrpAfter2020(stime, etime);
                }
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("TFBH", u.getSTATUS());
                row.put("TFNM", u.getTITLE());
                row.put("DRP", drp);
                result.add(row);
            }
            watch.stop();
            return new ResultUtils<>(result, "操作成功", true, result.size(), watch.getTime());
        } catch (Exception e) {
            watch.stop();
            return new ResultUtils<>(null, "操作失败：" + e.getMessage(), false, -1, watch.getTime());
        }
    }

    /** 2020 年前：HY_DP_C 按天累加，每天算站点平均，再累加 */
    private String calcAreaDrpBefore2020(String stime, String etime) {
        List<HY_DP_CPojo> listCompute = hyDpCData.selectList(stime, etime, null);
        if (listCompute == null || listCompute.isEmpty())
            return "0.0";
        Map<String, List<HY_DP_CPojo>> byDay = new LinkedHashMap<>();
        for (HY_DP_CPojo p : listCompute) {
            if (p.getDT() == null || p.getDT().length() < 10)
                continue;
            String day = p.getDT().substring(0, 10);
            byDay.computeIfAbsent(day, k -> new ArrayList<>()).add(p);
        }
        double totalDrpAvg = 0;
        for (List<HY_DP_CPojo> dayList : byDay.values()) {
            double sum = 0;
            for (HY_DP_CPojo p : dayList) {
                if (p.getP() != null)
                    sum += p.getP();
            }
            totalDrpAvg += dayList.size() > 0 ? sum / dayList.size() : 0;
        }
        return String.format("%.1f", totalDrpAvg);
    }

    /** 2020 年后：WATER_ST_PPTN_RCUSTOMLIST 32 站点，FLAG==1 累加 YQ+站码 雨量 */
    private String calcAreaDrpAfter2020(String stime, String etime) {
        String stcd32 = "62724600,62724635,62724612,62724610,63405480,63425900,63424600,63424720,63424800,63426200,63425300,63425210,63425120,62724650,63424200,63425500,63425700,63423500,63426400,63425810,63426720,63423600,63423900,63422500,63422100,63422300,63422900,63423100,63424500,63403100,63422010,63421600";
        List<String> stcdList = Arrays.asList(stcd32.split(","));
        List<Map<String, Object>> dataArray = stPptnRService.WATER_ST_PPTN_RCUSTOMLIST(stcdList, stime, etime, "DAY");
        double avgMianDrp32 = 0;
        if (dataArray != null) {
            for (Map<String, Object> item : dataArray) {
                if (item == null || !"1".equals(String.valueOf(item.get("FLAG"))))
                    continue;
                for (String stcd : stcdList) {
                    Object v = item.get("YQ" + stcd);
                    if (v != null) {
                        try {
                            avgMianDrp32 += Double.parseDouble(String.valueOf(v));
                        } catch (NumberFormatException ignored) {
                        }
                    }
                }
            }
        }
        double totalDrpAvg = avgMianDrp32 / stcdList.size();
        return String.format("%.1f", totalDrpAvg);
    }

    private int parseYear(String tm) {
        if (tm == null || tm.length() < 4)
            return 0;
        try {
            return Integer.parseInt(tm.substring(0, 4));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /**
     * 专题报告查询：专题 + 专题调整（ZHUANTI_TZ）关联，提取潮位/雨量/站名及 6 个固定站点潮位
     */
    @RequestMapping("/ZHUANTIReportSel")
    public ResultUtils zhuantiReportSel(@RequestBody ZHUANTIReportParam param) {
        StopWatch watch = new StopWatch();
        watch.start();
        try {
            // 1. 查专题（KEY 模糊 / DDWJ）
            List<ZhuantiPojo> allZt = data.selectList(null);
            List<ZhuantiPojo> listZT = new ArrayList<>();
            if (allZt != null) {
                for (ZhuantiPojo u : allZt) {
                    if (u == null)
                        continue;
                    if (param.getKEY() != null && !param.getKEY().isEmpty()) {
                        String strKey = param.getKEY().replace(" ", "");
                        boolean match = containsNoSpace(u.getTITLE(), strKey)
                                || containsNoSpace(u.getZONGSHU(), strKey)
                                || containsNoSpace(u.getTITLE2(), strKey)
                                || containsNoSpace(u.getNOTE(), strKey);
                        if (!match)
                            continue;
                    }
                    if (param.getDDWJ() != null && !param.getDDWJ().isEmpty()
                            && !param.getDDWJ().equals(u.getDDWJ()))
                        continue;
                    listZT.add(u);
                }
            }
            if (param.getSTIME() != null && !param.getSTIME().isEmpty()) {
                int startYear = parseYear(param.getSTIME());
                listZT.removeIf(u -> u.getFAYA() == null || parseIntSafe(u.getFAYA()) < startYear);
            }
            if (param.getETIME() != null && !param.getETIME().isEmpty()) {
                int endYear = parseYear(param.getETIME());
                listZT.removeIf(u -> u.getFAYA() == null || parseIntSafe(u.getFAYA()) > endYear);
            }
            listZT.sort((a, b) -> {
                int c = safeCompare(b.getFAYA(), a.getFAYA());
                if (c != 0)
                    return c;
                return safeCompare(b.getSTM(), a.getSTM());
            });

            // 2. 查 ZHUANTI_TZ（按 ID 列表）
            List<String> aggID = new ArrayList<>();
            for (ZhuantiPojo u : listZT) {
                if (u.getID() != null)
                    aggID.add(u.getID());
            }
            List<Zhuanti_tzPojo> listTZAll = zhuantiTzData.selectList(null, aggID, null);
            if (listTZAll == null)
                listTZAll = new ArrayList<>();

            // 3. 站点表（雨量站 TYPE=2）
            List<Flood_ST_STBPRP_BDto> listB = floodStStbprpBData.getBASE_BTZ(null);
            if (listB == null)
                listB = new ArrayList<>();

            // 4. XQKB_BPRP_B（STTP == "PP"）
            List<XQKB_BPRP_BPojo> listBNew = xqkbBprpBData.selectList(null);
            if (listBNew == null)
                listBNew = new ArrayList<>();
            listBNew.removeIf(p -> p == null || !"PP".equals(p.getSTTP()));

            // 5. 组装
            List<ZHUANTIReport> userList = new ArrayList<>();
            for (ZhuantiPojo u : listZT) {
                ZHUANTIReport dto = new ZHUANTIReport();
                dto.setID(u.getID());
                dto.setTITLE(u.getTITLE() != null ? u.getTITLE() : u.getSTATUS());
                dto.setTYPE(u.getTYPE());
                dto.setSTM(u.getSTM());
                dto.setETM(u.getETM());
                dto.setOWEN(u.getOWEN());
                dto.setSTATUS(u.getID());
                dto.setCREATE_TM(u.getCREATE_TM());
                if (u.getSTM() != null && u.getETM() != null) {
                    dto.setFD_TM(formatMD(u.getSTM()) + "-" + formatMD(u.getETM()));
                }
                dto.setNOTE(u.getNOTE());
                dto.setTITLE2(u.getTITLE2());
                dto.setADDRESS(u.getADDRESS());
                dto.setBUMEN(u.getBUMEN());
                dto.setSHIJIAN(u.getSHIJIAN());
                dto.setSHENHE(u.getSHENHE());
                dto.setPIZHUN(u.getPIZHUN());
                dto.setZONGSHU(u.getZONGSHU());
                dto.setSTCD(u.getSTCD());
                dto.setGCDD(u.getGCDD());
                dto.setFXKHJB(u.getFXKHJB());
                dto.setNBCZDB(u.getNBCZDB());
                dto.setDHTZD(u.getDHTZD());
                dto.setDDWJ(u.getDDWJ());
                dto.setFAYA(u.getFAYA());
                dto.setMTLISTID(u.getMTLISTID());
                dto.setTQ(u.getTQ());

                List<Zhuanti_tzPojo> listTZTemp = new ArrayList<>();
                for (Zhuanti_tzPojo tz : listTZAll) {
                    if (tz != null && u.getID() != null && u.getID().trim().equals(tz.getZT_ID())) {
                        listTZTemp.add(tz);
                    }
                }
                List<Zhuanti_tzPojo> listTZNew = new ArrayList<>();
                if (!listTZTemp.isEmpty()) {
                    double psl = 0;
                    for (Zhuanti_tzPojo tz : listTZTemp) {
                        if ("3".equals(tz.getTYPE()) && tz.getMAXVALUE() != null)
                            psl += tz.getMAXVALUE();
                    }
                    dto.setPSL(psl);

                    Double drp = null;
                    Zhuanti_tzPojo drpMax = null;
                    for (Zhuanti_tzPojo tz : listTZTemp) {
                        if ("2".equals(tz.getTYPE()) && tz.getMAXVALUE() != null
                                && (drp == null || tz.getMAXVALUE() > drp)) {
                            drp = tz.getMAXVALUE();
                            drpMax = tz;
                        }
                    }
                    dto.setDRP(drp);
                    if (drpMax != null) {
                        listTZNew.add(drpMax);
                        String stnm = null;
                        for (Flood_ST_STBPRP_BDto b : listB) {
                            if (b.getZSTCD() != null && b.getZSTCD().equals(drpMax.getSTCD())
                                    && "2".equals(b.getTYPE())) {
                                stnm = b.getSTNM();
                                break;
                            }
                        }
                        if (stnm == null) {
                            for (XQKB_BPRP_BPojo bn : listBNew) {
                                if (bn.getSTCD() != null && bn.getSTCD().equals(drpMax.getSTCD())) {
                                    stnm = bn.getSTNM();
                                    break;
                                }
                            }
                        }
                        dto.setSTNM(stnm);
                    }

                    dto.setMAXZ(maxTide(listTZTemp, "1170181", listTZNew));
                    dto.setMAXZG(maxTide(listTZTemp, "1680281", listTZNew));
                    dto.setMAXZL(maxTide(listTZTemp, "1850281", listTZNew));
                    dto.setMAXZM(maxTide(listTZTemp, "1460281", listTZNew));
                    dto.setMAXZH(maxTideMulti(listTZTemp, new String[] { "2060881", "2050181" }, listTZNew));
                    dto.setMAXZJ(maxTide(listTZTemp, "1970281", listTZNew));
                }
                dto.setListTZ(listTZNew);

                // 过滤（雨量站 / 潮位站）
                boolean isMore = false;
                List<Zhuanti_tzPojo> filtered = listTZTemp;
                if (param.getYLSTCD() != null && !param.getYLSTCD().isEmpty()) {
                    isMore = true;
                    filtered = filterTz(filtered, "2", param.getYLSTCD(), param.getYLFUHAO(), param.getYLVALUE());
                }
                if (param.getCWSTCD() != null && !param.getCWSTCD().isEmpty()) {
                    isMore = true;
                    filtered = filterTz(filtered, "1", param.getCWSTCD(), param.getCWFUHAO(), param.getCWVALUE());
                }
                if (isMore) {
                    if (!filtered.isEmpty())
                        userList.add(dto);
                } else {
                    userList.add(dto);
                }
            }
            watch.stop();
            return new ResultUtils<>(userList, "操作成功", true, userList.size(), watch.getTime());
        } catch (Exception e) {
            watch.stop();
            return new ResultUtils<>(null, "操作失败：" + e.getMessage(), false, -1, watch.getTime());
        }
    }

    private boolean containsNoSpace(String s, String key) {
        if (s == null || key == null)
            return false;
        return s.replace(" ", "").contains(key);
    }

    private int parseIntSafe(String s) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private int safeCompare(String a, String b) {
        if (a == null && b == null)
            return 0;
        if (a == null)
            return -1;
        if (b == null)
            return 1;
        return a.compareTo(b);
    }

    private String formatMD(String tm) {
        if (tm == null || tm.length() < 10)
            return null;
        try {
            int m = Integer.parseInt(tm.substring(5, 7));
            int d = Integer.parseInt(tm.substring(8, 10));
            return m + "." + d;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Double maxTide(List<Zhuanti_tzPojo> listTZTemp, String stcd, List<Zhuanti_tzPojo> addTo) {
        List<Zhuanti_tzPojo> matches = new ArrayList<>();
        for (Zhuanti_tzPojo tz : listTZTemp) {
            if ("1".equals(tz.getTYPE()) && stcd.equals(tz.getSTCD()))
                matches.add(tz);
        }
        if (!matches.isEmpty())
            addTo.add(matches.get(0));
        Double max = null;
        for (Zhuanti_tzPojo m : matches) {
            if (m.getMAXVALUE() != null && (max == null || m.getMAXVALUE() > max))
                max = m.getMAXVALUE();
        }
        return max;
    }

    private Double maxTideMulti(List<Zhuanti_tzPojo> listTZTemp, String[] stcds, List<Zhuanti_tzPojo> addTo) {
        List<Zhuanti_tzPojo> matches = new ArrayList<>();
        for (Zhuanti_tzPojo tz : listTZTemp) {
            if ("1".equals(tz.getTYPE())) {
                for (String stcd : stcds) {
                    if (stcd.equals(tz.getSTCD())) {
                        matches.add(tz);
                        break;
                    }
                }
            }
        }
        if (!matches.isEmpty())
            addTo.add(matches.get(0));
        Double max = null;
        for (Zhuanti_tzPojo m : matches) {
            if (m.getMAXVALUE() != null && (max == null || m.getMAXVALUE() > max))
                max = m.getMAXVALUE();
        }
        return max;
    }

    private List<Zhuanti_tzPojo> filterTz(List<Zhuanti_tzPojo> list, String type, String stcd,
            String fuhao, Double value) {
        List<Zhuanti_tzPojo> result = new ArrayList<>();
        for (Zhuanti_tzPojo tz : list) {
            if (!type.equals(tz.getTYPE()))
                continue;
            if (stcd != null && !stcd.isEmpty() && !stcd.equals(tz.getSTCD()))
                continue;
            if (value == null || tz.getMAXVALUE() == null)
                continue;
            if (">".equals(fuhao) && tz.getMAXVALUE() > value)
                result.add(tz);
            else if ("=".equals(fuhao) && tz.getMAXVALUE().equals(value))
                result.add(tz);
            else if ("<".equals(fuhao) && tz.getMAXVALUE() < value)
                result.add(tz);
        }
        return result;
    }

    /**
     * 保存专题特征值（水位 TYPE=1 最大 UPZ + 降雨 TYPE=2 累计 DRP）
     * 近十年用遥测 getSCJY，其他用摘录库 queryDRPList
     */
    @RequestMapping("/SaveZhuantiTZ")
    public ResultUtils saveZhuantiTZ(@RequestBody SaveZhuantiTZParam param) {
        StopWatch watch = new StopWatch();
        watch.start();
        try {
            if (param.getZT_ID() == null || param.getZT_ID().isEmpty()) {
                watch.stop();
                return new ResultUtils<>(null, "参数ZT_ID不能为空！", false, -1, watch.getTime());
            }
            List<String> ztidAgg = Arrays.asList(param.getZT_ID().split(","));
            List<ZhuantiPojo> listZhuanti = new ArrayList<>();
            List<ZhuantiPojo> allZt = data.selectList(null);
            if (allZt != null) {
                for (ZhuantiPojo p : allZt) {
                    if (p != null && p.getID() != null && ztidAgg.contains(p.getID()))
                        listZhuanti.add(p);
                }
            }
            if (listZhuanti.isEmpty()) {
                watch.stop();
                return new ResultUtils<>(0, "操作成功", true, 0, watch.getTime());
            }

            List<Flood_ST_STBPRP_BDto> stStbprpB = floodStStbprpBData.getBASE_BTZ(null);
            if (stStbprpB == null)
                stStbprpB = new ArrayList<>();

            List<Zhuanti_tzPojo> listUser = new ArrayList<>();
            for (ZhuantiPojo item : listZhuanti) {
                String stcd = item.getSTCD();
                if (stcd == null || stcd.isEmpty()) {
                    List<String> temp = new ArrayList<>();
                    for (Flood_ST_STBPRP_BDto b : stStbprpB) {
                        if ("1".equals(b.getTYPE()) && b.getZSTCD() != null)
                            temp.add(b.getZSTCD());
                    }
                    stcd = String.join(",", temp);
                }
                if (stcd != null && !stcd.isEmpty()) {
                    String stm = item.getSTM();
                    String etm = item.getETM();
                    // 水位：按 STCD 分组取最大 UPZ
                    List<String> stcdList = Arrays.asList(stcd.split(","));
                    List<GetWaterViewNewPojo> listWas = server.selectListByHisIsTime(stcdList, stm, etm, null);
                    if (listWas == null)
                        listWas = new ArrayList<>();
                    Map<String, Double> maxZByStcd = new LinkedHashMap<>();
                    Map<String, String> maxTmByStcd = new LinkedHashMap<>();
                    for (GetWaterViewNewPojo was : listWas) {
                        if (was == null || was.getSTCD() == null)
                            continue;
                        double upz = parseDoubleSafe(was.getUPZ());
                        Double cur = maxZByStcd.get(was.getSTCD());
                        if (cur == null || upz > cur) {
                            maxZByStcd.put(was.getSTCD(), upz);
                            maxTmByStcd.put(was.getSTCD(), was.getTM());
                        }
                    }
                    for (Map.Entry<String, Double> e : maxZByStcd.entrySet()) {
                        Zhuanti_tzPojo dto = new Zhuanti_tzPojo();
                        dto.setID(UUID.randomUUID().toString());
                        dto.setSTCD(e.getKey());
                        dto.setTYPE("1");
                        dto.setMAXVALUE(e.getValue());
                        dto.setMAXTM(maxTmByStcd.get(e.getKey()));
                        dto.setZT_ID(item.getID());
                        listUser.add(dto);
                    }

                    // 降雨：按 STCD 分组 Sum DRP
                    String rainStcd = item.getGCDD();
                    if (rainStcd == null || rainStcd.isEmpty()) {
                        List<String> temp = new ArrayList<>();
                        for (Flood_ST_STBPRP_BDto b : stStbprpB) {
                            if ("2".equals(b.getTYPE()) && b.getZSTCD() != null)
                                temp.add(b.getZSTCD());
                        }
                        rainStcd = String.join(",", temp);
                    }
                    int year = parseYear(stm);
                    Map<String, Double> drpByStcd = new LinkedHashMap<>();
                    if (year >= Calendar.getInstance().get(Calendar.YEAR) - 10) {
                        // 近十年：遥测 getSCJY
                        List<String> stcdList2 = Arrays.asList(rainStcd.split(","));
                        List<ST_PPTN_RPojo> stPptnR = rtsqstPptnRData.queryHOURDRPList(stm, etm, null, stcdList2);
                        if (stPptnR != null) {
                            for (ST_PPTN_RPojo m : stPptnR) {
                                String s = m.getSTCD() == null ? null : m.getSTCD().toString();
                                double drp = m.getDRP() == null ? 0 : parseDoubleSafe(m.getDRP().toString());
                                if (s != null)
                                    drpByStcd.merge(s, drp, Double::sum);
                            }
                        }
                    } else {
                        // 其他年份：摘录库 queryDRPList
                        List<String> stcdList2 = Arrays.asList(rainStcd.split(","));
                        List<ST_PPTN_RPojo> stPptnR = rtsqstPptnRData.queryDRPList(stm, etm, null, stcdList2);
                        if (stPptnR != null) {
                            for (ST_PPTN_RPojo p : stPptnR) {
                                if (p == null || p.getSTCD() == null)
                                    continue;
                                double drp = p.getDRP() == null ? 0 : p.getDRP();
                                drpByStcd.merge(p.getSTCD(), drp, Double::sum);
                            }
                        }
                    }
                    for (Map.Entry<String, Double> e : drpByStcd.entrySet()) {
                        Zhuanti_tzPojo dto = new Zhuanti_tzPojo();
                        dto.setID(UUID.randomUUID().toString());
                        dto.setSTCD(e.getKey());
                        dto.setTYPE("2");
                        dto.setMAXVALUE(e.getValue());
                        dto.setZT_ID(item.getID());
                        listUser.add(dto);
                    }
                }
            }

            int total = 0;
            if (!listUser.isEmpty()) {
                total = zhuantiTzData.insertAll(listUser);
            }
            watch.stop();
            return new ResultUtils<>(total, "操作成功", true, total, watch.getTime());
        } catch (Exception e) {
            watch.stop();
            return new ResultUtils<>(null, "操作失败：" + e.getMessage(), false, -1, watch.getTime());
        }
    }

    private double parseDoubleSafe(String s) {
        if (s == null || s.isEmpty())
            return 0;
        try {
            return Double.parseDouble(s);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /**
     * 保存专题特征值6：6 个潮位站特征值，用整编数据
     * 优先 5 分钟数据(ST_TIDE_R TDPTN=2)，无则用高低潮数据(ST_TIDEHL_R TDZRCD=高)
     */
    @RequestMapping("/SaveZhuantiTZ6")
    public ResultUtils saveZhuantiTZ6(@RequestBody SaveZhuantiTZParam param) {
        StopWatch watch = new StopWatch();
        watch.start();
        try {
            List<ZhuantiPojo> allZt = data.selectList(null);
            List<ZhuantiPojo> listZhuanti = new ArrayList<>();
            if (allZt != null) {
                for (ZhuantiPojo p : allZt) {
                    if (p == null)
                        continue;
                    if (param.getSYEAR() != null && !param.getSYEAR().isEmpty()
                            && (p.getFAYA() == null || parseIntSafe(p.getFAYA()) < parseIntSafe(param.getSYEAR())))
                        continue;
                    if (param.getEYEAR() != null && !param.getEYEAR().isEmpty()
                            && (p.getFAYA() == null || parseIntSafe(p.getFAYA()) > parseIntSafe(param.getEYEAR())))
                        continue;
                    if (param.getTFBH() != null && !param.getTFBH().isEmpty()
                            && (p.getSTATUS() == null || !p.getSTATUS().contains(param.getTFBH())))
                        continue;
                    if (param.getZT_ID() != null && !param.getZT_ID().isEmpty()) {
                        List<String> ztidAgg = Arrays.asList(param.getZT_ID().split(","));
                        if (p.getID() == null || !ztidAgg.contains(p.getID()))
                            continue;
                    }
                    listZhuanti.add(p);
                }
            }
            listZhuanti.sort(Comparator.comparing(ZhuantiPojo::getFAYA, Comparator.nullsFirst(String::compareTo)));
            if (listZhuanti.isEmpty()) {
                watch.stop();
                return new ResultUtils<>(0, "操作成功", true, 0, watch.getTime());
            }

            List<Flood_ST_STBPRP_BDto> stStbprpB = floodStStbprpBData.getBASE_BTZ(
                    param.getSTCD() == null || param.getSTCD().isEmpty()
                            ? null
                            : Collections.singletonList(param.getSTCD()));
            if (stStbprpB == null)
                stStbprpB = new ArrayList<>();

            List<Zhuanti_tzPojo> listUser = new ArrayList<>();
            for (ZhuantiPojo item : listZhuanti) {
                String stm = item.getSTM();
                String etm = item.getETM();
                // 5 分钟潮位数据
                List<ST_TIDE_RPojo> listR = stTideRData.selectTideList(null, stm, etm);
                if (listR == null)
                    listR = new ArrayList<>();
                listR.removeIf(r -> r == null || !"2".equals(r.getTDPTN()));
                if (!listR.isEmpty()) {
                    Map<String, Double> maxZ = groupMaxTideR(listR);
                    Map<String, String> maxTm = groupMaxTmTideR(listR);
                    for (Map.Entry<String, Double> e : maxZ.entrySet()) {
                        Zhuanti_tzPojo dto = new Zhuanti_tzPojo();
                        dto.setID(UUID.randomUUID().toString());
                        dto.setSTCD(getZstcd(stStbprpB, e.getKey()));
                        dto.setTYPE("1");
                        dto.setMAXVALUE(e.getValue());
                        dto.setMAXTM(maxTm.get(e.getKey()));
                        dto.setZT_ID(item.getID());
                        listUser.add(dto);
                    }
                } else {
                    // 高低潮数据
                    List<ST_TIDEHL_RPojo> listHL = stTidehlRData.selectList(null, null, stm, etm, null, null, null);
                    if (listHL == null)
                        listHL = new ArrayList<>();
                    listHL.removeIf(h -> h == null || !"高".equals(h.getTDZRCD()));
                    Map<String, Double> maxZ = new LinkedHashMap<>();
                    Map<String, String> maxTm = new LinkedHashMap<>();
                    for (ST_TIDEHL_RPojo h : listHL) {
                        if (h == null || h.getSTCD() == null)
                            continue;
                        Double cur = maxZ.get(h.getSTCD());
                        if (cur == null || (h.getTDZ() != null && h.getTDZ() > cur)) {
                            maxZ.put(h.getSTCD(), h.getTDZ() == null ? 0 : h.getTDZ());
                            maxTm.put(h.getSTCD(), h.getTM());
                        }
                    }
                    for (Map.Entry<String, Double> e : maxZ.entrySet()) {
                        Zhuanti_tzPojo dto = new Zhuanti_tzPojo();
                        dto.setID(UUID.randomUUID().toString());
                        dto.setSTCD(getZstcd(stStbprpB, e.getKey()));
                        dto.setTYPE("1");
                        dto.setMAXVALUE(e.getValue());
                        dto.setMAXTM(maxTm.get(e.getKey()));
                        dto.setZT_ID(item.getID());
                        listUser.add(dto);
                    }
                }
            }

            int total = 0;
            if (!listUser.isEmpty()) {
                total = zhuantiTzData.insertAll(listUser);
            }
            watch.stop();
            return new ResultUtils<>(total, "操作成功", true, total, watch.getTime());
        } catch (Exception e) {
            watch.stop();
            return new ResultUtils<>(null, "操作失败：" + e.getMessage(), false, -1, watch.getTime());
        }
    }

    private Map<String, Double> groupMaxTideR(List<ST_TIDE_RPojo> listR) {
        Map<String, Double> maxZ = new LinkedHashMap<>();
        for (ST_TIDE_RPojo r : listR) {
            if (r == null || r.getSTCD() == null)
                continue;
            Double cur = maxZ.get(r.getSTCD());
            if (cur == null || (r.getTDZ() != null && r.getTDZ() > cur)) {
                maxZ.put(r.getSTCD(), r.getTDZ() == null ? 0 : r.getTDZ());
            }
        }
        return maxZ;
    }

    private Map<String, String> groupMaxTmTideR(List<ST_TIDE_RPojo> listR) {
        Map<String, Double> maxZ = new LinkedHashMap<>();
        Map<String, String> maxTm = new LinkedHashMap<>();
        for (ST_TIDE_RPojo r : listR) {
            if (r == null || r.getSTCD() == null)
                continue;
            Double cur = maxZ.get(r.getSTCD());
            if (cur == null || (r.getTDZ() != null && r.getTDZ() > cur)) {
                maxZ.put(r.getSTCD(), r.getTDZ() == null ? 0 : r.getTDZ());
                maxTm.put(r.getSTCD(), r.getTM());
            }
        }
        return maxTm;
    }

    private String getZstcd(List<Flood_ST_STBPRP_BDto> list, String stcd) {
        for (Flood_ST_STBPRP_BDto b : list) {
            if (stcd.equals(b.getSTCD()))
                return b.getZSTCD();
        }
        return stcd;
    }

    /**
     * 保存专题特征值 2023：水位(ST_TIDEHL_R TDZRCD=高 取最大) + 雨量(ST_PPTNDAY_R_SQTZ 累计)
     */
    @RequestMapping("/SaveZhuantiTZ62023")
    public ResultUtils saveZhuantiTZ62023(@RequestBody SaveZhuantiTZParam param) {
        StopWatch watch = new StopWatch();
        watch.start();
        try {
            // 1. 查专题
            List<ZhuantiPojo> allZt = data.selectList(null);
            List<ZhuantiPojo> listZhuanti = new ArrayList<>();
            if (allZt != null) {
                for (ZhuantiPojo p : allZt) {
                    if (p == null)
                        continue;
                    if (param.getZT_ID() != null && !param.getZT_ID().isEmpty()) {
                        List<String> ztidAgg = Arrays.asList(param.getZT_ID().split(","));
                        if (p.getID() == null || !ztidAgg.contains(p.getID()))
                            continue;
                    }
                    if (param.getDDWJ() != null && !param.getDDWJ().isEmpty()
                            && !param.getDDWJ().equals(p.getDDWJ()))
                        continue;
                    if (param.getSTIME() != null && !param.getSTIME().isEmpty()
                            && (p.getSTM() == null || p.getSTM().compareTo(param.getSTIME()) < 0))
                        continue;
                    if (param.getETIME() != null && !param.getETIME().isEmpty()
                            && (p.getSTM() == null || p.getSTM().compareTo(param.getETIME()) > 0))
                        continue;
                    listZhuanti.add(p);
                }
            }
            listZhuanti.sort(Comparator.comparing(ZhuantiPojo::getFAYA, Comparator.nullsFirst(String::compareTo)));
            if (listZhuanti.isEmpty()) {
                watch.stop();
                return new ResultUtils<>(0, "操作成功", true, 0, watch.getTime());
            }

            // 2. 查高低潮（TDZRCD=高）
            List<ST_TIDEHL_RPojo> listHL = stTidehlRData.selectList(null, null,
                    param.getSTIME(), param.getETIME(), null, null, null);
            if (listHL == null)
                listHL = new ArrayList<>();
            listHL.removeIf(h -> h == null || !"高".equals(h.getTDZRCD())
                    || (param.getSTCD() != null && !param.getSTCD().isEmpty() && !param.getSTCD().equals(h.getSTCD())));

            // 3. 查日雨量（内存过滤 TM/STCD）
            List<ST_PPTNDAY_R_SQTZPojo> listSQTZ = stPptndayRSqtzData.selectList(null);
            if (listSQTZ == null)
                listSQTZ = new ArrayList<>();
            listSQTZ.removeIf(s -> s == null
                    || (param.getSTCD() != null && !param.getSTCD().isEmpty() && !param.getSTCD().equals(s.getSTCD())));

            // 4. 站点表
            List<Flood_ST_STBPRP_BDto> stStbprpB = floodStStbprpBData.getBASE_BTZ(null);
            if (stStbprpB == null)
                stStbprpB = new ArrayList<>();

            List<Zhuanti_tzPojo> listUser = new ArrayList<>();
            for (ZhuantiPojo item : listZhuanti) {
                String stm = item.getSTM();
                String etm = item.getETM();
                // 水位：该专题时间范围内的高低潮，按 STCD 分组取最大 TDZ
                List<ST_TIDEHL_RPojo> listHLTemp = new ArrayList<>();
                for (ST_TIDEHL_RPojo h : listHL) {
                    if (h.getTM() != null && stm != null && h.getTM().compareTo(stm) >= 0
                            && etm != null && h.getTM().compareTo(etm) <= 0) {
                        listHLTemp.add(h);
                    }
                }
                Map<String, Double> maxZ = new LinkedHashMap<>();
                Map<String, String> maxTm = new LinkedHashMap<>();
                for (ST_TIDEHL_RPojo h : listHLTemp) {
                    if (h.getSTCD() == null)
                        continue;
                    Double cur = maxZ.get(h.getSTCD());
                    if (cur == null || (h.getTDZ() != null && h.getTDZ() > cur)) {
                        maxZ.put(h.getSTCD(), h.getTDZ() == null ? 0 : h.getTDZ());
                        maxTm.put(h.getSTCD(), h.getTM());
                    }
                }
                for (Map.Entry<String, Double> e : maxZ.entrySet()) {
                    Zhuanti_tzPojo dto = new Zhuanti_tzPojo();
                    dto.setID(UUID.randomUUID().toString());
                    dto.setSTCD(getZstcdByType(stStbprpB, e.getKey(), "1"));
                    dto.setTYPE("1");
                    dto.setMAXVALUE(e.getValue());
                    dto.setMAXTM(maxTm.get(e.getKey()));
                    dto.setZT_ID(item.getID());
                    listUser.add(dto);
                }

                // 雨量：该专题时间范围内的日雨量，按 STCD 分组 Sum DRP
                Map<String, Double> drpByStcd = new LinkedHashMap<>();
                for (ST_PPTNDAY_R_SQTZPojo s : listSQTZ) {
                    if (s.getSTCD() == null || s.getTM() == null)
                        continue;
                    if (stm != null && s.getTM().compareTo(stm) < 0)
                        continue;
                    if (etm != null && s.getTM().compareTo(etm) > 0)
                        continue;
                    double drp = s.getDRP() == null ? 0 : s.getDRP();
                    drpByStcd.merge(s.getSTCD(), drp, Double::sum);
                }
                for (Map.Entry<String, Double> e : drpByStcd.entrySet()) {
                    Zhuanti_tzPojo dto = new Zhuanti_tzPojo();
                    dto.setID(UUID.randomUUID().toString());
                    dto.setSTCD(getZstcdByType(stStbprpB, e.getKey(), "2"));
                    dto.setTYPE("2");
                    dto.setMAXVALUE(e.getValue());
                    dto.setZT_ID(item.getID());
                    listUser.add(dto);
                }
            }

            int total = 0;
            if (!listUser.isEmpty()) {
                total = zhuantiTzData.insertAll(listUser);
            }
            watch.stop();
            return new ResultUtils<>(total, "操作成功", true, total, watch.getTime());
        } catch (Exception e) {
            watch.stop();
            return new ResultUtils<>(null, "操作失败：" + e.getMessage(), false, -1, watch.getTime());
        }
    }

    private String getZstcdByType(List<Flood_ST_STBPRP_BDto> list, String stcd, String type) {
        for (Flood_ST_STBPRP_BDto b : list) {
            if (type.equals(b.getTYPE()) && stcd.equals(b.getSTCD()))
                return b.getZSTCD();
        }
        return stcd;
    }

    @RequestMapping("/getBASE_BTZ")
    public ResultUtils getBASE_BTZ(@RequestBody ParamField param) {
        StopWatch watch = new StopWatch();
        watch.start();
        try {
            List<String> stcdList = new ArrayList<>();
            if (param.getStcd() != null) {
                stcdList = Arrays.asList(param.getStcd().split(","));
            }
            List<Flood_ST_STBPRP_BDto> listB = floodStStbprpBData.getBASE_BTZ(stcdList);
            watch.stop();
            return new ResultUtils<>(listB, "操作成功", true, listB.size(), watch.getTime());
        } catch (Exception e) {
            watch.stop();
            return new ResultUtils<>(null, "操作失败：" + e.getMessage(), false, -1, watch.getTime());
        }
    }
}
