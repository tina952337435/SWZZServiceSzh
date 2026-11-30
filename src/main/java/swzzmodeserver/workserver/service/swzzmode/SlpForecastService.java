package swzzmodeserver.workserver.service.swzzmode;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import swzzmodeserver.workserver.data.swzzmode.BDMS_PREDICTData;
import swzzmodeserver.workserver.data.swzzmode.ESSlpBaseData;
import swzzmodeserver.workserver.data.swzzmode.ESSlpModelProcessData;
import swzzmodeserver.workserver.data.swzzmode.ESSlpModelResultData;
import swzzmodeserver.workserver.data.swzzmode.ESSlpPlnlData;
import swzzmodeserver.workserver.pojo.swzzmode.BDMS_PREDICTPojo;
import swzzmodeserver.workserver.pojo.swzzmode.ESSlpBasePojo;
import swzzmodeserver.workserver.pojo.swzzmode.ESSlpModelProcessPojo;
import swzzmodeserver.workserver.pojo.swzzmode.ESSlpModelResultPojo;
import swzzmodeserver.workserver.pojo.swzzmode.ESSlpPlnlPojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.GetWaterViewNewPojo;
import swzzmodeserver.workserver.server.swzzrtsq.GetWaterViewNewServer;

import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.*;

/**
 * 水利片水位预测业务
 */
@Service
public class SlpForecastService {

    @Autowired
    private ESSlpBaseData esslpBaseData;

    @Autowired
    private ESSlpPlnlData esslpPlnlData;

    @Autowired
    private BDMS_PREDICTData bdmsPredictData;

    @Autowired
    private GetWaterViewNewServer getWaterViewNewServer;

    @Autowired
    private HuishuiApiService huishuiApiService;

    @Autowired
    private ESSlpModelResultData esslpModelResultData;

    @Autowired
    private ESSlpModelProcessData esslpModelProcessData;

    private static final DecimalFormat df2 = new DecimalFormat("0.00");

    /** 预测最高水位取最新方案时，先只回溯最近 N 小时（窄窗口），查不到再回退全表。 */
    private static final int MAX_FORECAST_LOOKBACK_HOURS = 72;

    /**
     * 查询水利片水位预测数据
     */
    public List<Map<String, Object>> query(String ddId, String stime, String typhoonCode, String type) {
        List<Map<String, Object>> result = new ArrayList<>();
        List<ESSlpBasePojo> baseList = esslpBaseData.selectList();
        if (baseList == null || baseList.isEmpty())
            return result;

        Set<String> allStcds = new LinkedHashSet<>();
        for (ESSlpBasePojo base : baseList) {
            if (base.getSTCD_LIST() != null && !base.getSTCD_LIST().isEmpty()) {
                allStcds.addAll(Arrays.asList(base.getSTCD_LIST().split(",")));
            }
        }

        Map<String, Double> predictMap = queryPredict(ddId, stime, allStcds);
        Map<String, GetWaterViewNewPojo> actualMap = queryActual(allStcds);
        Map<String, GetWaterViewNewPojo> actualYestMap = queryActualAt(stime, allStcds);
        // 预测最高水位（最新方案 + type 窗口），供总库容/调蓄库容等扩展字段使用
        MaxForecast maxForecast = queryForecastMax(type, baseList);
        Map<String, Double> maxzMap = maxForecast.getValues();
        String maxPlanN = maxForecast.getPlanN();

        // 查该台风下的排涝能力
        Map<String, Double> plnlMap = new HashMap<>();
        if (typhoonCode != null && !typhoonCode.isEmpty()) {
            List<ESSlpPlnlPojo> plnlList = esslpPlnlData.selectByTyphoon(typhoonCode, type + "最大排水量");
            if (plnlList != null) {
                for (ESSlpPlnlPojo p : plnlList) {
                    if (p.getSLP_ID() != null && p.getPLNL() != null) {
                        plnlMap.put(p.getSLP_ID(), p.getPLNL());
                    }
                }
            }
        }

        for (ESSlpBasePojo base : baseList) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("xh", base.getXH()); // 序号
            row.put("slpName", base.getSLP_NAME()); // 水利片名称
            row.put("area", base.getAREA()); // 面积(km²)
            row.put("hhArea", base.getHH_AREA()); // 河湖面积(km²)
            row.put("stnmList", base.getSTNM_LIST()); // 站点名称列表
            row.put("yjSw", base.getYJ_SW()); // 预降水位(输入水位)
            row.put("cSw", base.getC_SW()); // 常水位
            row.put("xjjSw", base.getXJJ_SW()); // 新警戒水位
            row.put("bzSw", base.getBZ_SW()); // 保证水位
            row.put("bzSw2", base.getBZ_SW2()); // 保证水位（汇报专用，后面还是需要用BZ_SW）
            row.put("formulaA", base.getFORMULA_A()); // 库容公式系数a
            row.put("formulaB", base.getFORMULA_B()); // 库容公式系数b
            row.put("formulaC", base.getFORMULA_C()); // 库容公式系数c (y=ax²+bx+c)
            row.put("xjjKr", base.getXJJ_KR()); // 警戒水位对应库容
            row.put("bzKr", base.getBZ_KR()); // 保证水位对应库容
            row.put("mxswId", base.getMXSW_ID()); // 与模型关联的水位id
            row.put("mxkrId", base.getMXKR_ID()); // 与模型关联的库容id
            row.put("jlxs1", base.getJLXS1()); // 径流系数1
            row.put("jlxs2", base.getJLXS2()); // 径流系数2
            row.put("byzd1", base.getBYZD1()); // 备用字段1
            row.put("byzd2", base.getBYZD2()); // 备用字段2
            row.put("lgtd", base.getLGTD()); // 经度
            row.put("lttd", base.getLTTD()); // 纬度

            Double capacityXsl = null; // 当前库容，用于扩展字段（总库容/调蓄库容等）
            if (base.getSTCD_LIST() != null && !base.getSTCD_LIST().isEmpty()) {
                List<String> stcds = Arrays.asList(base.getSTCD_LIST().split(","));
                Double predictSw = avg(predictMap, stcds); // 方案+时间预测水位(片内多站平均)
                Double actualSw = round(avgUpz(actualMap, stcds), 2); // 实测水位(配置站点最新值平均，对齐前端2位精度)
                String actualTm = latestTm(actualMap, stcds); // 实测水位对应时间
                Double swYest = avgUpz(actualYestMap, stcds); // 开始时间水位
                String swYestTm = latestTm(actualYestMap, stcds); // 开始时间
                Double xslYest = calcCapacity(swYest, base.getFORMULA_A(), base.getFORMULA_B(), base.getFORMULA_C()); // 开始时间蓄量

                Double plnl = plnlMap.get(base.getSLP_NAME()); // 台风排涝能力，查不到或没传台风为 null

                // 实测库容 = 库容公式 f(actualSw)
                Double actualXsl = calcCapacity(actualSw, base.getFORMULA_A(), base.getFORMULA_B(),
                        base.getFORMULA_C());
                capacityXsl = actualXsl;
                // 保证/警戒水位对应库容按公式算（保证用 BZ_SW2，返回给前端的 bzSw 仍是 BZ_SW）
                Double bzXsl = calcCapacity(bzSwForCapacity(base), base.getFORMULA_A(), base.getFORMULA_B(),
                        base.getFORMULA_C());
                Double xjjXsl = calcCapacity(xjjSwForCapacity(base), base.getFORMULA_A(), base.getFORMULA_B(),
                        base.getFORMULA_C());
                Double jxsl = clampKr(xjjXsl != null && actualXsl != null ? xjjXsl - actualXsl : null); // 距警戒剩余库容(负数按0)
                Double bxsl = clampKr(bzXsl != null && actualXsl != null ? bzXsl - actualXsl : null); // 距保证剩余库容(负数按0)
                Double xjjNyl = calcNyl(jxsl, plnl, base.getAREA(), base.getJLXS2()); // 警戒纳雨量
                Double bzNyl = calcNyl(bxsl, plnl, base.getAREA(), base.getJLXS2()); // 保证纳雨量
                Double xjjStaticNyl = calcStaticNyl(jxsl, base.getAREA(), base.getJLXS2()); // 静态警戒纳雨量(不含排涝)
                Double staticNyl = calcStaticNyl(bxsl, base.getAREA(), base.getJLXS2()); // 静态保证纳雨量(不含排涝)
                Double elnyl = calcElnyl(bxsl, plnl, base.getAREA(), base.getJLXS2()); // 恶劣纳雨量(保证,排涝能力×0.2)
                Double lxjnyl = xjjNyl; // 理想纳雨量(警戒) = 警戒纳雨量
                Double eljnyl = calcElnyl(jxsl, plnl, base.getAREA(), base.getJLXS2()); // 恶劣纳雨量(警戒,排涝能力×0.2)

                row.put("plnl", plnl);
                row.put("predictSw", round(predictSw, 2)); // 预测水位
                row.put("actualSw", round(actualSw, 2)); // 实测水位
                row.put("sw", round(actualSw, 2)); // 实测水位(同actualSw)
                row.put("actualTm", actualTm); // 实测水位对应时间
                row.put("swTm", actualTm); // 实测水位时间(同actualTm)
                row.put("swYest", round(swYest, 2)); // 开始时间水位
                row.put("swYestTm", swYestTm); // 开始时间
                row.put("xslYest", round(xslYest, 1)); // 开始时间蓄量
                row.put("actualXsl", round(actualXsl, 1)); // 实测库容
                row.put("xsl", round(actualXsl, 1)); // 蓄量
                row.put("jxsl", round(jxsl, 1)); // 距警戒剩余库容
                row.put("bxsl", round(bxsl, 1)); // 距保证剩余库容
                row.put("xjjNyl", round(xjjNyl, 1)); // 警戒纳雨量
                row.put("bzNyl", round(bzNyl, 1)); // 保证纳雨量
                row.put("lxnyl", round(bzNyl, 1)); // 理想纳雨量(=保证纳雨量)
                row.put("elnyl", round(elnyl, 1)); // 恶劣纳雨量(保证,排涝能力×0.2)
                row.put("lxjnyl", round(lxjnyl, 1)); // 理想纳雨量(警戒=警戒纳雨量)
                row.put("eljnyl", round(eljnyl, 1)); // 恶劣纳雨量(警戒,排涝能力×0.2)
                row.put("xjjStaticNyl", round(xjjStaticNyl, 1)); // 静态警戒纳雨量(不含排涝)
                row.put("staticNyl", round(staticNyl, 1)); // 静态保证纳雨量(不含排涝)
                row.put("dtXsl", round(calcDynamicXsl(bxsl, plnl), 1)); // 动态库容(保证剩余库容+24h外排)
                row.put("jdtXsl", round(calcDynamicXsl(jxsl, plnl), 1)); // 警戒动态库容(警戒剩余库容+24h外排)
                row.put("predictDiffBz", diff(predictSw, base.getBZ_SW())); // 预测水位距保证水位
                row.put("predictDiffXjj", diff(predictSw, base.getXJJ_SW())); // 预测水位距新警戒水位
                row.put("actualDiffBz", diff(actualSw, base.getBZ_SW())); // 实测水位距保证水位
                row.put("actualDiffXjj", diff(actualSw, base.getXJJ_SW())); // 实测水位距新警戒水位
            } else {
                // 无代表站的片：水位字段为空，基础资料照常返回
                row.put("plnl", null);
                row.put("predictSw", null);
                row.put("actualSw", null);
                row.put("sw", null);
                row.put("actualTm", null);
                row.put("swTm", null);
                row.put("swYest", null);
                row.put("swYestTm", null);
                row.put("xslYest", null);
                row.put("actualXsl", null);
                row.put("xsl", null);
                row.put("jxsl", null);
                row.put("bxsl", null);
                row.put("xjjNyl", null);
                row.put("bzNyl", null);
                row.put("lxnyl", null);
                row.put("elnyl", null);
                row.put("lxjnyl", null);
                row.put("eljnyl", null);
                row.put("xjjStaticNyl", null);
                row.put("staticNyl", null);
                row.put("dtXsl", null);
                row.put("jdtXsl", null);
                row.put("predictDiffBz", null);
                row.put("predictDiffXjj", null);
                row.put("actualDiffBz", null);
                row.put("actualDiffXjj", null);
            }

            // 扩展字段：低水位库容/调蓄库容/总库容/预测最高水位（实测、模型共用）
            putCapacityExt(row, base, capacityXsl, maxzMap, maxPlanN);
            result.add(row);
        }
        return result;
    }

    /** 预测水位：BDMS_PREDICT 按方案+时间查，返回 STCD → 水位 */
    private Map<String, Double> queryPredict(String ddId, String stime, Set<String> allStcds) {
        Map<String, Double> map = new LinkedHashMap<>();
        if (ddId == null || ddId.isEmpty())
            return map;
        try {
            List<String> planList = Collections.singletonList(ddId);
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            Date d = stime != null ? sdf.parse(stime) : new Date();
            Calendar cal = Calendar.getInstance();
            cal.setTime(d);
            cal.add(Calendar.HOUR, -1);
            String qstime = new SimpleDateFormat("yyyy-MM-dd HH:00:00").format(cal.getTime());
            cal.add(Calendar.HOUR, 2);
            String qetime = new SimpleDateFormat("yyyy-MM-dd HH:59:59").format(cal.getTime());

            List<String> stcdList = new ArrayList<>(allStcds);
            List<BDMS_PREDICTPojo> list = bdmsPredictData.selectList(
                    "", qstime, qetime, planList, null, "1", null, null, "", stcdList);
            if (list != null) {
                for (BDMS_PREDICTPojo p : list) {
                    if (p.getSTCD() != null && p.getDATA() != null) {
                        map.put(p.getSTCD(), p.getDATA().doubleValue());
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return map;
    }

    /** 实测水位：各站点最新实测值（取当前时间，与所选预报时间无关），返回 STCD → 完整对象(含UPZ/TM) */
    private Map<String, GetWaterViewNewPojo> queryActual(Set<String> allStcds) {
        Map<String, GetWaterViewNewPojo> latest = new LinkedHashMap<>();
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            Date now = new Date();
            String qetime = sdf.format(now);
            String qstime = sdf.format(new Date(now.getTime() - 3L * 3600 * 1000));

            List<String> stcdList = new ArrayList<>(allStcds);
            List<GetWaterViewNewPojo> list = getWaterViewNewServer.selectListByHisIsTime(
                    stcdList, qstime, qetime, null);
            if (list != null) {
                for (GetWaterViewNewPojo w : list) {
                    if (w.getSTCD() == null || w.getUPZ() == null)
                        continue;
                    if (!latest.containsKey(w.getSTCD())
                            || (w.getTM() != null && w.getTM().compareTo(latest.get(w.getSTCD()).getTM()) > 0)) {
                        latest.put(w.getSTCD(), w);
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return latest;
    }

    /** 实测水位：查询所选开始时间(stime)附近的实测值，返回 STCD → 完整对象(含UPZ/TM) */
    private Map<String, GetWaterViewNewPojo> queryActualAt(String stime, Set<String> allStcds) {
        Map<String, GetWaterViewNewPojo> latest = new LinkedHashMap<>();
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            Date d = stime != null ? sdf.parse(stime) : new Date();
            String qetime = sdf.format(d);
            String qstime = sdf.format(new Date(d.getTime() - 3L * 3600 * 1000));

            List<String> stcdList = new ArrayList<>(allStcds);
            List<GetWaterViewNewPojo> list = getWaterViewNewServer.selectListByHisIsTime(
                    stcdList, qstime, qetime, null);
            if (list != null) {
                for (GetWaterViewNewPojo w : list) {
                    if (w.getSTCD() == null || w.getUPZ() == null)
                        continue;
                    if (!latest.containsKey(w.getSTCD())
                            || (w.getTM() != null && w.getTM().compareTo(latest.get(w.getSTCD()).getTM()) > 0)) {
                        latest.put(w.getSTCD(), w);
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return latest;
    }

    /** 多站取平均 */
    private Double avg(Map<String, Double> map, List<String> stcds) {
        double sum = 0;
        int cnt = 0;
        for (String stcd : stcds) {
            Double v = map.get(stcd.trim());
            if (v != null) {
                sum += v;
                cnt++;
            }
        }
        return cnt == 0 ? null : sum / cnt;
    }

    /** 差值 = 水位 - 参考水位 */
    private String diff(Double sw, Double ref) {
        if (sw == null || ref == null)
            return null;
        return df2.format(sw - ref);
    }

    /** 从实测对象取 UPZ 平均 */
    private Double avgUpz(Map<String, GetWaterViewNewPojo> map, List<String> stcds) {
        double sum = 0;
        int cnt = 0;
        for (String stcd : stcds) {
            GetWaterViewNewPojo w = map.get(stcd.trim());
            if (w != null && w.getUPZ() != null) {
                try {
                    sum += Double.parseDouble(w.getUPZ());
                    cnt++;
                } catch (Exception ignore) {
                }
            }
        }
        return cnt == 0 ? null : sum / cnt;
    }

    /** 从实测对象取最新时间 */
    private String latestTm(Map<String, GetWaterViewNewPojo> map, List<String> stcds) {
        String tm = null;
        for (String stcd : stcds) {
            GetWaterViewNewPojo w = map.get(stcd.trim());
            if (w != null && w.getTM() != null && (tm == null || w.getTM().compareTo(tm) > 0)) {
                tm = w.getTM();
            }
        }
        return tm;
    }

    /**
     * 查询水利片水位/库容（读快照表，不再实时调模型）
     * 返回 ES_SLP_BASE 所有字段 + 快照中的水位/库容/剩余库容/纳雨量
     */
    public List<Map<String, Object>> queryCsxsl(String stime, String etime, String typhoonCode, String type) {
        List<Map<String, Object>> result = new ArrayList<>();
        List<ESSlpBasePojo> baseList = esslpBaseData.selectList();
        if (baseList == null || baseList.isEmpty())
            return result;

        // 预测最高水位（最新方案 + type 窗口），供总库容/调蓄库容等扩展字段使用
        MaxForecast maxForecast = queryForecastMax(type, baseList);
        Map<String, Double> maxzMap = maxForecast.getValues();
        String maxPlanN = maxForecast.getPlanN();

        // 读快照：只读最新批次（结果 + 过程）
        String batchId = esslpModelResultData.selectLatestBatchId(typhoonCode, type);
        Map<String, ESSlpModelResultPojo> snapMap = new HashMap<>();
        Map<String, List<ESSlpModelProcessPojo>> procMap = new HashMap<>();
        String lastUpdateTime = null;
        if (batchId != null) {
            List<ESSlpModelResultPojo> snapList = esslpModelResultData.selectListByBatch(batchId);
            if (snapList != null) {
                for (ESSlpModelResultPojo s : snapList) {
                    if (s.getSLP_NAME() != null) {
                        snapMap.put(s.getSLP_NAME(), s);
                        if (s.getCREATE_TIME() != null
                                && (lastUpdateTime == null || s.getCREATE_TIME().compareTo(lastUpdateTime) > 0)) {
                            lastUpdateTime = s.getCREATE_TIME();
                        }
                    }
                }
            }
            List<ESSlpModelProcessPojo> procList = esslpModelProcessData.selectListByBatch(batchId);
            if (procList != null) {
                for (ESSlpModelProcessPojo p : procList) {
                    if (p.getSLP_NAME() != null) {
                        procMap.computeIfAbsent(p.getSLP_NAME(), k -> new ArrayList<>()).add(p);
                    }
                }
            }
        }

        for (ESSlpBasePojo base : baseList) {
            ESSlpModelResultPojo snap = snapMap.get(base.getSLP_NAME());
            // 剩余库容/纳雨量负数按 0 处理（兜底旧快照中的负值）
            Double jxsl = clampKr(snap != null ? snap.getJXSL() : null);
            Double bxsl = clampKr(snap != null ? snap.getBXSL() : null);
            Double xjjNyl = clampKr(snap != null ? snap.getXJJ_NYL() : null);
            Double bzNyl = clampKr(snap != null ? snap.getNYL() : null);

            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", base.getID());
            row.put("xh", base.getXH());
            row.put("slpName", base.getSLP_NAME());
            row.put("area", base.getAREA());
            row.put("hhArea", base.getHH_AREA());
            row.put("stcdList", base.getSTCD_LIST());
            row.put("stnmList", base.getSTNM_LIST());
            row.put("yjSw", base.getYJ_SW());
            row.put("cSw", base.getC_SW());
            row.put("xjjSw", base.getXJJ_SW());
            row.put("bzSw", base.getBZ_SW());
            row.put("formulaA", base.getFORMULA_A());
            row.put("formulaB", base.getFORMULA_B());
            row.put("formulaC", base.getFORMULA_C());
            row.put("xjjKr", base.getXJJ_KR());
            row.put("bzKr", base.getBZ_KR());
            row.put("xjjNyl", xjjNyl); // 警戒水位纳雨量(1位)
            row.put("bzNyl", bzNyl); // 保证水位纳雨量(1位)
            row.put("lxnyl", bzNyl); // 理想纳雨量(=保证纳雨量)
            row.put("elnyl",
                    snap != null ? round(calcElnyl(bxsl, snap.getPLNL(), base.getAREA(), base.getJLXS2()), 1)
                            : null); // 恶劣纳雨量(保证,排涝能力×0.2)
            row.put("lxjnyl", xjjNyl); // 理想纳雨量(警戒=警戒纳雨量)
            row.put("eljnyl",
                    snap != null ? round(calcElnyl(jxsl, snap.getPLNL(), base.getAREA(), base.getJLXS2()), 1)
                            : null); // 恶劣纳雨量(警戒,排涝能力×0.2)
            row.put("plnl", snap != null ? snap.getPLNL() : null);
            row.put("mxswId", base.getMXSW_ID());
            row.put("mxkrId", base.getMXKR_ID());
            row.put("jlxs1", base.getJLXS1());
            row.put("jlxs2", base.getJLXS2());
            row.put("byzd1", base.getBYZD1());
            row.put("byzd2", base.getBYZD2());
            row.put("lgtd", base.getLGTD());
            row.put("lttd", base.getLTTD());
            row.put("remark", base.getREMARK());
            row.put("sw", snap != null ? snap.getSW() : null); // 当前水位(2位)
            row.put("swTm", snap != null ? snap.getSW_TM() : null); // 当前水位对应时间
            row.put("swYest", snap != null ? snap.getSW_YEST() : null); // 昨日水位(2位)
            row.put("swYestTm", snap != null ? snap.getSW_YEST_TM() : null); // 昨日水位对应时间
            row.put("xsl", snap != null ? snap.getXSL() : null); // 当前库容(蓄量,1位)
            row.put("xslYest", snap != null ? snap.getXSL_YEST() : null); // 昨日库容(蓄量,1位)
            row.put("jxsl", jxsl); // 距警戒水位剩余库容(1位)
            row.put("bxsl", bxsl); // 距保证水位剩余库容(1位)
            row.put("dtXsl", snap != null ? round(calcDynamicXsl(bxsl, snap.getPLNL()), 1) : null); // 动态库容(保证剩余库容+24h外排)
            row.put("jdtXsl", snap != null ? round(calcDynamicXsl(jxsl, snap.getPLNL()), 1) : null); // 警戒动态库容(警戒剩余库容+24h外排)
            row.put("xjjStaticNyl",
                    snap != null ? round(calcStaticNyl(jxsl, base.getAREA(), base.getJLXS2()), 1) : null); // 静态警戒纳雨量(不含排涝)
            row.put("staticNyl",
                    snap != null ? round(calcStaticNyl(bxsl, base.getAREA(), base.getJLXS2()), 1) : null); // 静态保证纳雨量(不含排涝)
            row.put("process", buildProcessFromSnapshot(procMap.get(base.getSLP_NAME()))); // 水位/蓄量过程
            row.put("lastUpdateTime", lastUpdateTime); // 快照更新时间
            // 扩展字段：低水位库容/调蓄库容/总库容/预测最高水位（实测、模型共用）
            putCapacityExt(row, base, snap != null ? snap.getXSL() : null, maxzMap, maxPlanN);
            result.add(row);
        }
        return result;
    }

    /**
     * 扩展库容字段（实测/模型共用，只在这里维护）：
     * 低水位库容、调蓄库容(保证/警戒)、总库容(保证/警戒)、预测最高水位及其距保证/警戒库容。
     *
     * @param row        当前水利片返回行
     * @param base       水利片基础配置
     * @param currentXsl 当前库容（实测=公式算，模型=快照蓄量；无数据为 null）
     * @param maxzMap    预测最高水位（片名 → 水位）
     * @param maxPlanN   预测最高水位所用的预报方案号
     */
    private void putCapacityExt(Map<String, Object> row, ESSlpBasePojo base, Double currentXsl,
            Map<String, Double> maxzMap, String maxPlanN) {
        // 保证/警戒水位对应库容：按库容公式 f(水位) 计算（保证水位槽蓄量用 BZ_SW2）
        Double bzKr = calcCapacity(bzSwForCapacity(base), base.getFORMULA_A(), base.getFORMULA_B(),
                base.getFORMULA_C());
        Double xjjKr = calcCapacity(xjjSwForCapacity(base), base.getFORMULA_A(), base.getFORMULA_B(), base.getFORMULA_C());
        Double dSwkr = base.getD_SWKR();

        // 调蓄库容 = 对应水位库容 - 低水位库容；总库容 = 对应水位对应的库容
        Double ktxbxsl = bzKr != null && dSwkr != null ? bzKr - dSwkr : null;
        Double ktxjxsl = xjjKr != null && dSwkr != null ? xjjKr - dSwkr : null;
        Double zbxsl = bzKr;
        Double zjxsl = xjjKr;

        // 预测最高水位及其距保证/警戒库容
        Double maxz = maxzMap == null ? null : maxzMap.get(base.getSLP_NAME());
        Double maxzKr = calcCapacity(maxz, base.getFORMULA_A(), base.getFORMULA_B(), base.getFORMULA_C());
        Double maxzbxsl = bzKr != null && maxzKr != null ? bzKr - maxzKr : null;
        Double maxzjxsl = xjjKr != null && maxzKr != null ? xjjKr - maxzKr : null;

        row.put("dSwkr", dSwkr); // 低水位库容
        row.put("ktxbxsl", round(ktxbxsl, 1)); // 调蓄库容(保证)
        row.put("ktxjxsl", round(ktxjxsl, 1)); // 调蓄库容(警戒)
        row.put("zbxsl", round(zbxsl, 1)); // 总库容(保证)
        row.put("zjxsl", round(zjxsl, 1)); // 总库容(警戒)
        row.put("maxz", round(maxz, 2)); // 预测最高水位 m
        row.put("maxPlanN", maxz == null ? null : maxPlanN); // 预测最高水位所用方案号
        row.put("maxzbxsl", round(maxzbxsl, 1)); // 预测最高水位距保证库容
        row.put("maxzjxsl", round(maxzjxsl, 1)); // 预测最高水位距警戒库容
    }

    /** 预测最高水位计算结果：所用方案号 + 片名 → 最高水位 */
    public static class MaxForecast {
        private final String planN;
        private final Map<String, Double> values;

        public MaxForecast(String planN, Map<String, Double> values) {
            this.planN = planN;
            this.values = values;
        }

        public String getPlanN() {
            return planN;
        }

        public Map<String, Double> getValues() {
            return values;
        }
    }

    /**
     * 预测最高水位：取包含 MXSW_ID 站点的最新一次预报方案（模型水位 DATA_TYPE=19），
     * 从预报起点截取 24h/12h 窗口，片内各 MXSW_ID 站点先取最大值再平均。
     */
    private MaxForecast queryForecastMax(String type, List<ESSlpBasePojo> baseList) {
        Map<String, Double> resultMap = new LinkedHashMap<>();
        String planN = null;
        try {
            Set<String> stcdSet = new LinkedHashSet<>();
            for (ESSlpBasePojo b : baseList) {
                if (b.getMXSW_ID() != null && !b.getMXSW_ID().isEmpty()) {
                    for (String s : b.getMXSW_ID().split(",")) {
                        if (!s.trim().isEmpty())
                            stcdSet.add(s.trim());
                    }
                }
            }
            if (stcdSet.isEmpty())
                return new MaxForecast(null, resultMap);

            // 模型水位节点（MXSW_ID）在 BDMS_PREDICT 中为 DATA_TYPE=19；
            // 取包含这些站点的最新一次方案（中央气象台方案不一定包含模型节点）
            // 窄窗口先查最近 N 小时内的方案；查不到再回退全表（语义与原来完全一致，只是避免全历史 group by）
            planN = bdmsPredictData.selectLatestPlan("19", new ArrayList<>(stcdSet), forecastLookbackCutoff());
            if (planN == null || planN.isEmpty()) {
                planN = bdmsPredictData.selectLatestPlan("19", new ArrayList<>(stcdSet), null);
            }
            if (planN == null || planN.isEmpty())
                return new MaxForecast(null, resultMap);

            List<BDMS_PREDICTPojo> rows = bdmsPredictData.selectList("", null, null,
                    Collections.singletonList(planN), null, "19", null, null, null, new ArrayList<>(stcdSet));
            if (rows == null || rows.isEmpty())
                return new MaxForecast(planN, resultMap);

            // 预报起点 = 该方案最早预报时间；窗口终点 = 起点 + 24h/12h
            String start = null;
            for (BDMS_PREDICTPojo r : rows) {
                if (r.getYMDHM() != null && (start == null || r.getYMDHM().compareTo(start) < 0)) {
                    start = r.getYMDHM();
                }
            }
            String end = null;
            if (start != null) {
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
                end = sdf.format(new Date(sdf.parse(start).getTime() + parseHours(type) * 3600L * 1000));
            }

            // 各站取窗口内最大水位
            Map<String, Double> maxByStcd = new HashMap<>();
            for (BDMS_PREDICTPojo r : rows) {
                if (r.getSTCD() == null || r.getDATA() == null)
                    continue;
                if (end != null && r.getYMDHM() != null && r.getYMDHM().compareTo(end) > 0)
                    continue;
                double v = r.getDATA().doubleValue();
                Double old = maxByStcd.get(r.getSTCD());
                if (old == null || v > old)
                    maxByStcd.put(r.getSTCD(), v);
            }

            // 片内多站取平均
            for (ESSlpBasePojo b : baseList) {
                if (b.getMXSW_ID() == null || b.getMXSW_ID().isEmpty())
                    continue;
                double sum = 0;
                int cnt = 0;
                for (String s : b.getMXSW_ID().split(",")) {
                    Double v = maxByStcd.get(s.trim());
                    if (v != null) {
                        sum += v;
                        cnt++;
                    }
                }
                if (cnt > 0)
                    resultMap.put(b.getSLP_NAME(), sum / cnt);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return new MaxForecast(planN, resultMap);
    }

    /** 窄窗口下界：当前时间往前 N 小时，格式与 YMDHM 字符串一致（yyyy-MM-dd HH:mm:ss） */
    private String forecastLookbackCutoff() {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss")
                .format(new Date(System.currentTimeMillis() - MAX_FORECAST_LOOKBACK_HOURS * 3600L * 1000));
    }

    /** type("24h"/"12h") → 小时数，默认 24 */
    private int parseHours(String type) {
        if (type != null) {
            String digits = type.replaceAll("[^0-9]", "");
            if (!digits.isEmpty()) {
                try {
                    return Integer.parseInt(digits);
                } catch (Exception ignore) {
                }
            }
        }
        return 24;
    }

    /**
     * 刷新水利片模型快照：调模型 → 算每个水利片结果 → 落库（只留最新一批）。
     * 每次固定刷新 24h / 12h 两套排涝能力快照（模型结果共用，仅排涝能力类型不同）。
     * 供外部程序定时/手动调用，与查询接口解耦。失败时保留旧快照。
     */
    public Map<String, Object> refreshSnapshot(String stime, String etime, String typhoonCode) {
        Map<String, Object> result = new LinkedHashMap<>();
        try {
            // 1. 调模型一次获取所有输出项（模型结果与排涝能力类型无关，24h/12h 共用）
            Map<String, HuishuiApiService.PresetItem> presetMap = huishuiApiService.getTaskPreset(stime, etime);
            if (presetMap == null || presetMap.isEmpty()) {
                result.put("success", false);
                result.put("message", "模型接口无数据或调用失败，保留旧快照");
                return result;
            }

            // 2. 固定刷新 24h / 12h 两套排涝能力快照
            String[] types = new String[] { "24h", "12h" };
            List<String> okTypes = new ArrayList<>();
            int totalResult = 0, totalProcess = 0;
            for (String t : types) {
                try {
                    // 查该类型排涝能力（DB 配置，与模型无关）
                    Map<String, Double> plnlMap = new HashMap<>();
                    if (typhoonCode != null && !typhoonCode.isEmpty()) {
                        List<ESSlpPlnlPojo> plnlList = esslpPlnlData.selectByTyphoon(typhoonCode, t + "最大排水量");
                        if (plnlList != null) {
                            for (ESSlpPlnlPojo p : plnlList) {
                                if (p.getSLP_ID() != null && p.getPLNL() != null) {
                                    plnlMap.put(p.getSLP_ID(), p.getPLNL());
                                }
                            }
                        }
                    }

                    // 计算每个水利片的结果 + 过程
                    String batchId = UUID.randomUUID().toString();
                    List<ESSlpModelResultPojo> resultList = new ArrayList<>();
                    List<ESSlpModelProcessPojo> processList = new ArrayList<>();
                    buildSnapshot(batchId, typhoonCode, t, presetMap, plnlMap, resultList, processList);
                    if (resultList.isEmpty()) {
                        continue; // 该类型没算出结果，跳过（保留该类型旧快照）
                    }

                    // 落库：先插新批次，成功后删同台风/类型的旧批次（保证任何时刻库里都有数据）
                    esslpModelResultData.insertBatch(resultList);
                    int chunkSize = 200; // 过程数据量较大(约4320条)，分批插入避免 SQL 超长
                    for (int i = 0; i < processList.size(); i += chunkSize) {
                        List<ESSlpModelProcessPojo> sub = processList.subList(i,
                                Math.min(i + chunkSize, processList.size()));
                        esslpModelProcessData.insertBatch(sub);
                    }
                    esslpModelResultData.deleteOldBatch(typhoonCode, t, batchId);
                    esslpModelProcessData.deleteOldBatch(typhoonCode, t, batchId);

                    totalResult += resultList.size();
                    totalProcess += processList.size();
                    okTypes.add(t);
                } catch (Exception e) {
                    e.printStackTrace(); // 单个类型失败不影响另一个类型
                }
            }

            if (okTypes.isEmpty()) {
                result.put("success", false);
                result.put("message", "未计算出任何水利片结果，保留旧快照");
                return result;
            }
            result.put("success", true);
            result.put("message", "刷新成功（" + String.join(",", okTypes) + "）");
            result.put("types", okTypes);
            result.put("resultCount", totalResult);
            result.put("processCount", totalProcess);
        } catch (Exception e) {
            e.printStackTrace();
            result.put("success", false);
            result.put("message", "刷新异常：" + e.getMessage());
        }
        return result;
    }

    /** 根据模型结果计算每个水利片的快照结果与过程（不落库） */
    private void buildSnapshot(String batchId, String typhoonCode, String type,
            Map<String, HuishuiApiService.PresetItem> presetMap, Map<String, Double> plnlMap,
            List<ESSlpModelResultPojo> resultList, List<ESSlpModelProcessPojo> processList) {
        List<ESSlpBasePojo> baseList = esslpBaseData.selectList();
        if (baseList == null)
            return;

        for (ESSlpBasePojo base : baseList) {
            Double sw = avgByIds(base.getMXSW_ID(), presetMap, true); // 当前水位：多ID取平均(原值)
            Double swYest = avgByIds(base.getMXSW_ID(), presetMap, false); // 昨日水位
            Double xsl = sumByIds(base.getMXKR_ID(), presetMap, true); // 当前蓄量：多ID求和(除以1000000)
            Double xslYest = sumByIds(base.getMXKR_ID(), presetMap, false); // 昨日蓄量
            String swTm = getTm(base.getMXSW_ID(), presetMap, true); // 当前水位对应时间
            String swYestTm = getTm(base.getMXSW_ID(), presetMap, false); // 昨日水位对应时间
            Double plnl = plnlMap.get(base.getSLP_NAME()); // 台风排涝能力，查不到或没传台风为 null

            // 剩余库容 = 警戒/保证水位库容 - 当前库容（保证/警戒水位槽蓄量按 BZ_SW2 / XJJ_SW2 的库容公式计算）
            Double bzKr = calcCapacity(bzSwForCapacity(base), base.getFORMULA_A(), base.getFORMULA_B(),
                    base.getFORMULA_C());
            Double xjjKr = calcCapacity(xjjSwForCapacity(base), base.getFORMULA_A(), base.getFORMULA_B(),
                    base.getFORMULA_C());
            Double jxsl = clampKr(xjjKr != null && xsl != null ? xjjKr - xsl : null);
            Double bxsl = clampKr(bzKr != null && xsl != null ? bzKr - xsl : null);

            // 纳雨量 = (剩余库容[百万m³] + 排涝能力[万m³]÷100) ÷ (面积 × 径流系数2) × 1000
            Double xjjNyl = calcNyl(jxsl, plnl, base.getAREA(), base.getJLXS2());
            Double bzNyl = calcNyl(bxsl, plnl, base.getAREA(), base.getJLXS2());

            ESSlpModelResultPojo r = new ESSlpModelResultPojo();
            r.setID(UUID.randomUUID().toString());
            r.setBATCH_ID(batchId);
            r.setSLP_NAME(base.getSLP_NAME());
            r.setTYPHOON_CODE(typhoonCode);
            r.setTYPE(type);
            r.setSW(round(sw, 2));
            r.setSW_TM(swTm);
            r.setSW_YEST(round(swYest, 2));
            r.setSW_YEST_TM(swYestTm);
            r.setXSL(round(xsl, 1));
            r.setXSL_YEST(round(xslYest, 1));
            r.setJXSL(round(jxsl, 1));
            r.setBXSL(round(bxsl, 1));
            r.setXJJ_NYL(round(xjjNyl, 1));
            r.setNYL(round(bzNyl, 1));
            r.setPLNL(plnl);
            resultList.add(r);

            // 过程曲线
            List<Map<String, Object>> process = buildProcess(base.getMXSW_ID(), base.getMXKR_ID(), presetMap);
            for (Map<String, Object> p : process) {
                ESSlpModelProcessPojo pp = new ESSlpModelProcessPojo();
                pp.setID(UUID.randomUUID().toString());
                pp.setBATCH_ID(batchId);
                pp.setSLP_NAME(base.getSLP_NAME());
                pp.setTYPHOON_CODE(typhoonCode);
                pp.setTYPE(type);
                pp.setTM((String) p.get("tm"));
                pp.setSW((Double) p.get("upz"));
                pp.setXSL((Double) p.get("xsl"));
                processList.add(pp);
            }
        }
    }

    /** 把过程快照还原成前端约定的 [{tm, upz, xsl}] 结构 */
    private List<Map<String, Object>> buildProcessFromSnapshot(List<ESSlpModelProcessPojo> procList) {
        List<Map<String, Object>> process = new ArrayList<>();
        if (procList == null)
            return process;
        for (ESSlpModelProcessPojo pp : procList) {
            Map<String, Object> p = new LinkedHashMap<>();
            p.put("tm", pp.getTM());
            p.put("upz", pp.getSW());
            p.put("xsl", pp.getXSL());
            process.add(p);
        }
        return process;
    }

    /** 多ID取平均（水位原值）。isLast=true 取尾值(当前)，false 取首值(昨日) */
    private Double avgByIds(String idStr, Map<String, HuishuiApiService.PresetItem> presetMap, boolean isLast) {
        if (idStr == null || idStr.isEmpty())
            return null;
        double sum = 0;
        int cnt = 0;
        for (String id : idStr.split(",")) {
            HuishuiApiService.PresetItem v = presetMap.get(id.trim());
            if (v != null && !v.vals.isEmpty()) {
                sum += isLast ? v.vals.get(v.vals.size() - 1) : v.vals.get(0);
                cnt++;
            }
        }
        return cnt == 0 ? null : sum / cnt;
    }

    /** 多ID求和（蓄量，除以1000000转百万m³）。isLast=true 取尾值(当前)，false 取首值(昨日) */
    private Double sumByIds(String idStr, Map<String, HuishuiApiService.PresetItem> presetMap, boolean isLast) {
        if (idStr == null || idStr.isEmpty())
            return null;
        double sum = 0;
        int cnt = 0;
        for (String id : idStr.split(",")) {
            HuishuiApiService.PresetItem v = presetMap.get(id.trim());
            if (v != null && !v.vals.isEmpty()) {
                double val = isLast ? v.vals.get(v.vals.size() - 1) : v.vals.get(0);
                sum += val / 1000000;
                cnt++;
            }
        }
        return cnt == 0 ? null : sum;
    }

    /** 库容公式 f(x) = a·x² + b·x + c */
    private Double calcCapacity(Double sw, Double a, Double b, Double c) {
        if (sw == null || a == null || b == null || c == null)
            return null;
        return a * sw * sw + b * sw + c;
    }

    /** 纳雨量 = (可调蓄库容[百万m³] + 排涝能力[万m³]÷100) ÷ (面积 × 径流系数2) × 1000 */
    private Double calcNyl(Double kr, Double plnl, Double area, Double jlxs2) {
        if (kr == null || plnl == null || area == null || jlxs2 == null || jlxs2 == 0)
            return null;
        return (kr + plnl / 100) / (area * jlxs2) * 1000;
    }

    /** 静态纳雨量 = 剩余库容[百万m³] ÷ (面积 × 径流系数2) × 1000（不含排涝能力） */
    private Double calcStaticNyl(Double kr, Double area, Double jlxs2) {
        if (kr == null || area == null || jlxs2 == null || jlxs2 == 0)
            return null;
        return kr / (area * jlxs2) * 1000;
    }

    /** 计算保证水位槽蓄量用的水位：优先 BZ_SW2，未配置时退回 BZ_SW */
    private Double bzSwForCapacity(ESSlpBasePojo base) {
        return base.getBZ_SW2() != null ? base.getBZ_SW2() : base.getBZ_SW();
    }

    /** 计算警戒水位槽蓄量用的水位：优先 XJJ_SW2，未配置时退回 XJJ_SW */
    private Double xjjSwForCapacity(ESSlpBasePojo base) {
        return base.getXJJ_SW2() != null ? base.getXJJ_SW2() : base.getXJJ_SW();
    }

    /** 剩余库容/纳雨量负数按 0 处理（已超保证/警戒水位时视为无剩余可调蓄库容） */
    private Double clampKr(Double kr) {
        if (kr == null)
            return null;
        return kr < 0 ? 0 : kr;
    }

    /** 恶劣纳雨量 = (剩余库容[百万m³] + 排涝能力×0.2[万m³]÷100) ÷ (面积 × 径流系数2) × 1000 */
    private Double calcElnyl(Double kr, Double plnl, Double area, Double jlxs2) {
        if (kr == null || plnl == null || area == null || jlxs2 == null || jlxs2 == 0)
            return null;
        return (kr + plnl * 0.2 / 100) / (area * jlxs2) * 1000;
    }

    /** 动态库容 = 剩余库容[百万m³] + 24h排涝能力[万m³]÷100 */
    private Double calcDynamicXsl(Double kr, Double plnl) {
        if (kr == null || plnl == null)
            return null;
        return kr + plnl / 100;
    }

    /** 生成水位/蓄量过程数组 [{tm, upz, xsl}]，以水位时间序列为基准，蓄量按时间匹配 */
    private List<Map<String, Object>> buildProcess(String swIdStr, String krIdStr,
            Map<String, HuishuiApiService.PresetItem> presetMap) {
        List<Map<String, Object>> process = new ArrayList<>();
        if (swIdStr == null || swIdStr.isEmpty())
            return process;

        HuishuiApiService.PresetItem swItem = presetMap.get(swIdStr.split(",")[0].trim());
        if (swItem == null)
            return process;

        // 蓄量按时间建索引
        Map<String, Double> krByTime = new HashMap<>();
        if (krIdStr != null && !krIdStr.isEmpty()) {
            HuishuiApiService.PresetItem krItem = presetMap.get(krIdStr.split(",")[0].trim());
            if (krItem != null) {
                for (int j = 0; j < krItem.times.size(); j++) {
                    krByTime.put(krItem.times.get(j), krItem.vals.get(j) / 1000000);
                }
            }
        }

        for (int i = 0; i < swItem.times.size(); i++) {
            Map<String, Object> p = new LinkedHashMap<>();
            String rawTm = swItem.times.get(i);
            String tm = formatTm(rawTm);
            p.put("tm", tm);
            p.put("upz", round(swItem.vals.get(i), 2));
            p.put("xsl", round(krByTime.get(rawTm), 1));
            process.add(p);
        }
        return process;
    }

    /** ISO8601 UTC时间(如 2026-08-21T00:05:00.000Z) → 北京时间 yyyy-MM-dd HH:mm:ss */
    private String formatTm(String isoTime) {
        if (isoTime == null)
            return null;
        try {
            java.time.Instant instant = java.time.Instant.parse(isoTime);
            java.time.ZonedDateTime bj = instant.atZone(java.time.ZoneId.of("Asia/Shanghai"));
            return bj.toLocalDateTime().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        } catch (Exception e) {
            return isoTime;
        }
    }

    /** 保留小数位（四舍五入） */
    private Double round(Double v, int scale) {
        if (v == null)
            return null;
        return new java.math.BigDecimal(v).setScale(scale, java.math.RoundingMode.HALF_UP).doubleValue();
    }

    /** 取某个输出项的时间（北京时间格式）。isLast=true 尾值(当前)，false 首值(昨日) */
    private String getTm(String idStr, Map<String, HuishuiApiService.PresetItem> presetMap, boolean isLast) {
        if (idStr == null || idStr.isEmpty())
            return null;
        HuishuiApiService.PresetItem item = presetMap.get(idStr.split(",")[0].trim());
        if (item == null || item.times.isEmpty())
            return null;
        String raw = isLast ? item.times.get(item.times.size() - 1) : item.times.get(0);
        return formatTm(raw);
    }
}
