package swzzmodeserver.workserver.controller.swzzmode;

import org.apache.commons.lang3.time.StopWatch;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import swzzmodeserver.tools.ColumnName;
import swzzmodeserver.tools.ResultUtils;
import swzzmodeserver.workserver.data.swzzmode.ESSlpBaseData;
import swzzmodeserver.workserver.data.swzzmode.ESSlpPlnlData;
import swzzmodeserver.workserver.pojo.swzzmode.ESSlpBasePojo;
import swzzmodeserver.workserver.pojo.swzzmode.ESSlpPlnlPojo;
import swzzmodeserver.workserver.service.swzzmode.SlpForecastService;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 水利片水位预测接口
 */
@RestController("SlpForecastController")
public class SlpForecastController {

    @Autowired
    private ESSlpBaseData esslpBaseData;

    @Autowired
    private ESSlpPlnlData esslpPlnlData;

    @Autowired
    private SlpForecastService slpForecastService;

    // ===================== 基础资料 CRUD =====================

    @RequestMapping("/SWZZ_SLP_BASE/findResult")
    public ResultUtils<List<ESSlpBasePojo>> findResult() {
        StopWatch watch = new StopWatch();
        watch.start();
        List<ESSlpBasePojo> list = esslpBaseData.selectList();
        watch.stop();
        return new ResultUtils<>(list, "操作成功", true, list.size(), watch.getTime());
    }

    @RequestMapping("/SWZZ_SLP_BASE/add")
    public ResultUtils<Integer> add(@RequestBody ESSlpBasePojo pojo) {
        StopWatch watch = new StopWatch();
        watch.start();
        if (pojo.getID() == null || pojo.getID().isEmpty()) {
            pojo.setID(UUID.randomUUID().toString());
        }
        Integer r = esslpBaseData.insertOne(pojo);
        watch.stop();
        return new ResultUtils<>(r, "操作成功", r > 0, r, watch.getTime());
    }

    @RequestMapping("/SWZZ_SLP_BASE/modify")
    public ResultUtils<Integer> modify(@RequestBody ESSlpBasePojo pojo) {
        StopWatch watch = new StopWatch();
        watch.start();
        Integer r = esslpBaseData.updateOne(pojo);
        watch.stop();
        return new ResultUtils<>(r, "操作成功", r > 0, r, watch.getTime());
    }

    @RequestMapping("/SWZZ_SLP_BASE/remove")
    public ResultUtils<Integer> remove(@RequestBody ColumnName param) {
        StopWatch watch = new StopWatch();
        watch.start();
        Integer r = esslpBaseData.deleteOne(param.getPid());
        watch.stop();
        return new ResultUtils<>(r, "操作成功", r > 0, r, watch.getTime());
    }

    // ===================== 预测查询 =====================

    @RequestMapping("/SWZZ_SLP_FORECAST/query")
    public ResultUtils<List<Map<String, Object>>> query(@RequestBody Map<String, String> param) {
        StopWatch watch = new StopWatch();
        watch.start();
        String ddId = param.get("ddId");
        String stime = param.get("stime");
        String typhoonCode = defaultTyphoon(param.get("typhoonCode"));
        String type = defaultType(param.get("type"));
        List<Map<String, Object>> list = slpForecastService.query(ddId, stime, typhoonCode, type);

        // areatype：按 ES_SLP_BASE.BYZD1 筛选（水利片区 / 行政分区），不传则不过滤
        String areaType = param.get("areatype");
        if (areaType != null && !areaType.trim().isEmpty() && !"全部".equals(areaType.trim())) {
            String expected = normalizeAreaType(areaType);
            List<Map<String, Object>> filtered = new ArrayList<>();
            for (Map<String, Object> row : list) {
                Object byzd1 = row.get("byzd1");
                if (byzd1 != null && expected.equals(normalizeAreaType(String.valueOf(byzd1)))) {
                    filtered.add(row);
                }
            }
            list = filtered;
        }
        watch.stop();
        return new ResultUtils<>(list, "操作成功", true, list.size(), watch.getTime());
    }

    /**
     * 查询水利片水位/库容（读快照表，不再实时调模型）
     * 入参: { typhoonCode, type }（stime/etime 已不再参与查询，读最新快照）
     */
    @RequestMapping("/SWZZ_CSXSL/query")
    public ResultUtils<List<Map<String, Object>>> queryCsxsl(@RequestBody Map<String, String> param) {
        StopWatch watch = new StopWatch();
        watch.start();
        String typhoonCode = defaultTyphoon(param.get("typhoonCode"));
        String type = defaultType(param.get("type"));
        List<Map<String, Object>> list = slpForecastService.queryCsxsl(null, null, typhoonCode, type);
        watch.stop();
        return new ResultUtils<>(list, "操作成功", true, list.size(), watch.getTime());
    }

    /**
     * 刷新水利片模型快照（供外部程序定时/手动调用）
     * 入参（都可选）：typhoonCode(默认2613)、stime/etime(默认 etime=当前整点, stime=etime-12h)
     * 每次固定刷新 24h / 12h 两套排涝能力快照
     */
    @RequestMapping("/SWZZ_CSXSL/refresh")
    public ResultUtils<Map<String, Object>> refreshCsxsl(@RequestBody Map<String, String> param) {
        StopWatch watch = new StopWatch();
        watch.start();
        String etime = param.get("etime");
        String stime = param.get("stime");
        // 默认时间：etime=当前整点，stime=etime-12小时
        if (etime == null || etime.isEmpty() || stime == null || stime.isEmpty()) {
            Calendar cal = Calendar.getInstance();
            cal.set(Calendar.MINUTE, 0);
            cal.set(Calendar.SECOND, 0);
            cal.set(Calendar.MILLISECOND, 0);
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:00:00");
            etime = sdf.format(cal.getTime());
            stime = sdf.format(new Date(cal.getTimeInMillis() - 12L * 3600 * 1000));
        }
        String typhoonCode = defaultTyphoon(param.get("typhoonCode"));
        Map<String, Object> result = slpForecastService.refreshSnapshot(stime, etime, typhoonCode);
        watch.stop();
        boolean success = Boolean.TRUE.equals(result.get("success"));
        Object rc = result.get("resultCount");
        long total = rc instanceof Number ? ((Number) rc).longValue() : 0;
        return new ResultUtils<>(result, String.valueOf(result.get("message")), success, total, watch.getTime());
    }

    /**
     * 统一查询入口，按 swtype 路由
     * swtype=="模型" → 调模型接口(SWZZ_CSXSL/query)
     * swtype=="实测" → 调实测接口(SWZZ_SLP_FORECAST/query)
     */
    @RequestMapping("/SWZZ_SW_QUERY_NEW/query")
    public ResultUtils<Map<String, Object>> queryByType(@RequestBody Map<String, String> param) {
        StopWatch watch = new StopWatch();
        watch.start();
        String swtype = param.get("swtype");
        String typhoonCode = defaultTyphoon(param.get("typhoonCode"));
        String type = defaultType(param.get("type"));

        List<Map<String, Object>> fullList;
        boolean isModel = "模型".equals(swtype);
        if (isModel) {
            // 模型分支默认时间：etime=当前整点，stime=etime-12小时
            String etime = param.get("etime");
            String stime = param.get("stime");
            if (etime == null || etime.isEmpty() || stime == null || stime.isEmpty()) {
                Calendar cal = Calendar.getInstance();
                cal.set(Calendar.MINUTE, 0);
                cal.set(Calendar.SECOND, 0);
                cal.set(Calendar.MILLISECOND, 0);
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:00:00");
                etime = sdf.format(cal.getTime());
                stime = sdf.format(new Date(cal.getTimeInMillis() - 12L * 3600 * 1000));
            }
            fullList = slpForecastService.queryCsxsl(stime, etime, typhoonCode, type);
        } else {
            fullList = slpForecastService.query(param.get("ddId"), param.get("stime"), typhoonCode, type);
        }

        // 精简字段 + 全市汇总累加
        List<Map<String, Object>> list = new ArrayList<>();
        double sumXsl = 0, sumBxsl = 0, sumJxsl = 0, sumPlnl = 0, sumAreaJlx = 0, sumDtXsl = 0, sumJdtXsl = 0;      // 全市
        for (Map<String, Object> full : fullList) {
            String slpName = String.valueOf(full.get("slpName"));

            // 面积累加（所有片，不管能否算纳雨量）
            double area = toDouble(full.get("area"));
            double jlxs2 = toDouble(full.get("jlxs2"));
            sumAreaJlx += area * jlxs2;

            // 不能计算纳雨量的片不返回（但面积已计入分母）
            if (full.get("bzNyl") == null) continue;

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("slpName", slpName);                                                       // 水利名称
            item.put("wrz", full.get("xjjSw"));                                            // 警戒水位 m
            item.put("grz", full.get("bzSw"));                                             // 保证水位 m
            item.put("sw", isModel ? full.get("sw") : full.get("actualSw"));               // 实测水位
            item.put("xsl", isModel ? full.get("xsl") : full.get("actualXsl"));            // 当前库容
            item.put("dtXsl", full.get("dtXsl"));                                         // 动态库容(保证)
            item.put("jdtXsl", full.get("jdtXsl"));                                       // 警戒动态库容
            item.put("bxsl", full.get("bxsl"));                                            // 距保证水位剩余库容
            item.put("jxsl", full.get("jxsl"));                                            // 距警戒水位剩余库容
            item.put("nyl", full.get("bzNyl"));                                            // 纳雨量(保证)
            item.put("xjjNyl", full.get("xjjNyl"));                                        // 纳雨量(警戒)
            item.put("lxnyl", full.get("lxnyl"));                                          // 理想纳雨量(=保证纳雨量)
            item.put("elnyl", full.get("elnyl"));                                          // 恶劣纳雨量(保证,排涝能力×0.2)
            item.put("lxjnyl", full.get("lxjnyl"));                                        // 理想纳雨量(警戒=警戒纳雨量)
            item.put("eljnyl", full.get("eljnyl"));                                        // 恶劣纳雨量(警戒,排涝能力×0.2)
            item.put("staticNyl", full.get("staticNyl"));                                  // 静态纳雨量(保证,不含排涝)
            item.put("xjjStaticNyl", full.get("xjjStaticNyl"));                            // 静态纳雨量(警戒,不含排涝)
            item.put("tm", isModel ? full.get("swTm") : full.get("actualTm"));            // 实测水位对应时间
            list.add(item);

            sumXsl += toDouble(isModel ? full.get("xsl") : full.get("actualXsl"));
            sumDtXsl += toDouble(full.get("dtXsl"));
            sumJdtXsl += toDouble(full.get("jdtXsl"));
            sumBxsl += toDouble(full.get("bxsl"));
            sumJxsl += toDouble(full.get("jxsl"));
            sumPlnl += toDouble(full.get("plnl"));
        }

        // 全市汇总
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("xsl", round(sumXsl, 1));    // 全市总蓄量
        summary.put("dtXsl", round(sumDtXsl, 1));  // 全市动态库容(保证)
        summary.put("jdtXsl", round(sumJdtXsl, 1));  // 全市警戒动态库容
        summary.put("bxsl", round(sumBxsl, 1));  // 全市保证可调蓄库容
        summary.put("jxsl", round(sumJxsl, 1));  // 全市距警戒剩余库容
        summary.put("nyl", sumAreaJlx != 0 ? round((sumBxsl + sumPlnl / 100) / sumAreaJlx * 1000, 1) : null); // 全市纳雨量(保证)
        summary.put("xjjNyl", sumAreaJlx != 0 ? round((sumJxsl + sumPlnl / 100) / sumAreaJlx * 1000, 1) : null); // 全市纳雨量(警戒)
        summary.put("lxnyl", sumAreaJlx != 0 ? round((sumBxsl + sumPlnl / 100) / sumAreaJlx * 1000, 1) : null); // 全市理想纳雨量(=保证纳雨量)
        summary.put("elnyl", sumAreaJlx != 0 ? round((sumBxsl + sumPlnl * 0.2 / 100) / sumAreaJlx * 1000, 1) : null); // 全市恶劣纳雨量(排涝能力×0.2)
        summary.put("lxjnyl", sumAreaJlx != 0 ? round((sumJxsl + sumPlnl / 100) / sumAreaJlx * 1000, 1) : null); // 全市理想纳雨量(警戒=警戒纳雨量)
        summary.put("eljnyl", sumAreaJlx != 0 ? round((sumJxsl + sumPlnl * 0.2 / 100) / sumAreaJlx * 1000, 1) : null); // 全市恶劣纳雨量(警戒,排涝能力×0.2)
        summary.put("staticNyl", sumAreaJlx != 0 ? round(sumBxsl / sumAreaJlx * 1000, 1) : null); // 全市静态纳雨量(保证,不含排涝)
        summary.put("xjjStaticNyl", sumAreaJlx != 0 ? round(sumJxsl / sumAreaJlx * 1000, 1) : null); // 全市静态纳雨量(警戒,不含排涝)

        // 大陆汇总(扣除崇明/长兴/横沙) —— 暂注释，后续需要再开启
        // double landXsl = 0, landBxsl = 0, landPlnl = 0, landAreaJlx = 0;
        // boolean isIsland = "崇明岛片".equals(slpName) || "长兴岛片".equals(slpName) || "横沙岛片".equals(slpName);
        // ...

        Map<String, Object> resultMap = new LinkedHashMap<>();
        resultMap.put("list", list);
        resultMap.put("summary", summary);
        watch.stop();
        return new ResultUtils<>(resultMap, "操作成功", true, list.size(), watch.getTime());
    }

    /**
     * 水利片库容综合查询（新）
     * 返回：实测水位、当前库容、距保证/警戒剩余库容(静态/动态)、最大纳雨能力、
     * 总库容、调蓄库容、预测最高水位及其距保证/警戒库容。
     * 入参: { swtype, typhoonCode, type, stime, etime, ddId }
     *   swtype="模型" 读模型快照；其他值走实测
     *   type 传 "24h"/"12h"，用于预测最高水位的截取窗口
     */
    @RequestMapping("/SWZZ_SW_QUERY/query")
    public ResultUtils<Map<String, Object>> querySwCapacity(@RequestBody Map<String, String> param) {
        StopWatch watch = new StopWatch();
        watch.start();
        String swtype = param.get("swtype");
        String typhoonCode = defaultTyphoon(param.get("typhoonCode"));
        String type = defaultType(param.get("type"));
        boolean isModel = "模型".equals(swtype);

        String stime = param.get("stime");
        String etime = param.get("etime");
        if (isModel && (etime == null || etime.isEmpty() || stime == null || stime.isEmpty())) {
            // 模型分支默认时间：etime=当前整点，stime=etime-12小时
            Calendar cal = Calendar.getInstance();
            cal.set(Calendar.MINUTE, 0);
            cal.set(Calendar.SECOND, 0);
            cal.set(Calendar.MILLISECOND, 0);
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:00:00");
            etime = sdf.format(cal.getTime());
            stime = sdf.format(new Date(cal.getTimeInMillis() - 12L * 3600 * 1000));
        }

        // 与 SWZZ_SW_QUERY/query 完全同源：模型走 queryCsxsl，其他走 query
        List<Map<String, Object>> fullList = isModel
                ? slpForecastService.queryCsxsl(stime, etime, typhoonCode, type)
                : slpForecastService.query(param.get("ddId"), param.get("stime"), typhoonCode, type);

        // areatype：按 ES_SLP_BASE.BYZD1 筛选（水利片区 / 行政分区），不传则不过滤
        String areaType = param.get("areatype");
        if (areaType != null && !areaType.trim().isEmpty() && !"全部".equals(areaType.trim())) {
            String expected = normalizeAreaType(areaType);
            List<Map<String, Object>> filtered = new ArrayList<>();
            for (Map<String, Object> full : fullList) {
                Object byzd1 = full.get("byzd1");
                if (byzd1 != null && expected.equals(normalizeAreaType(String.valueOf(byzd1)))) {
                    filtered.add(full);
                }
            }
            fullList = filtered;
        }

        // 精简字段 + 汇总累加（与 SWZZ_SW_QUERY/query 口径一致）
        List<Map<String, Object>> list = new ArrayList<>();
        double sumXsl = 0, sumBxsl = 0, sumJxsl = 0, sumDtXsl = 0, sumJdtXsl = 0;
        double sumPlnl = 0, sumAreaJlx = 0, sumZb = 0, sumZj = 0, sumKtxb = 0, sumKtxj = 0;
        for (Map<String, Object> full : fullList) {
            double area = toDouble(full.get("area"));
            double jlxs2 = toDouble(full.get("jlxs2"));
            sumAreaJlx += area * jlxs2;

            // 不能计算纳雨量的片不返回（但面积已计入分母）
            if (full.get("bzNyl") == null) continue;

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("slpName", full.get("slpName"));                                     // 水利片名称
            item.put("lgtd", full.get("lgtd"));                                           // 经度
            item.put("lttd", full.get("lttd"));                                           // 纬度
            item.put("wrz", full.get("xjjSw"));                                           // 警戒水位 m
            item.put("grz", full.get("bzSw"));                                            // 保证水位 m
            item.put("sw", isModel ? full.get("sw") : full.get("actualSw"));              // 实测水位 m
            item.put("xsl", isModel ? full.get("xsl") : full.get("actualXsl"));           // 当前库容
            item.put("bxsl", full.get("bxsl"));                                           // 距保证水位库容(静态)
            item.put("nyl", full.get("bzNyl"));                                           // 最大纳雨能力(保证)
            item.put("dtXsl", full.get("dtXsl"));                                         // 距保证水位库容(动态)
            item.put("jxsl", full.get("jxsl"));                                           // 距警戒水位库容(静态)
            item.put("jdtXsl", full.get("jdtXsl"));                                       // 距警戒水位库容(动态)
            item.put("xjjNyl", full.get("xjjNyl"));                                       // 最大纳雨能力(警戒)
            item.put("lxnyl", full.get("lxnyl"));                                         // 理想纳雨量(=保证纳雨量)
            item.put("elnyl", full.get("elnyl"));                                         // 恶劣纳雨量(保证,排涝能力×0.2)
            item.put("lxjnyl", full.get("lxjnyl"));                                        // 理想纳雨量(警戒=警戒纳雨量)
            item.put("eljnyl", full.get("eljnyl"));                                        // 恶劣纳雨量(警戒,排涝能力×0.2)
            item.put("staticNyl", full.get("staticNyl"));                                 // 静态纳雨量(保证,不含排涝)
            item.put("xjjStaticNyl", full.get("xjjStaticNyl"));                           // 静态纳雨量(警戒,不含排涝)
            item.put("zbxsl", full.get("zbxsl"));                                         // 总库容(保证)
            item.put("zjxsl", full.get("zjxsl"));                                         // 总库容(警戒)
            item.put("ktxbxsl", full.get("ktxbxsl"));                                     // 调蓄库容(保证)
            item.put("ktxjxsl", full.get("ktxjxsl"));                                     // 调蓄库容(警戒)
            item.put("maxz", full.get("maxz"));                                           // 预测最高水位 m
            item.put("maxzbxsl", full.get("maxzbxsl"));                                   // 预测最高水位距保证库容
            item.put("maxzjxsl", full.get("maxzjxsl"));                                   // 预测最高水位距警戒库容
            item.put("maxPlanN", full.get("maxPlanN"));                                   // 预测最高水位所用预报方案号
            item.put("tm", isModel ? full.get("swTm") : full.get("actualTm"));            // 水位对应时间
            list.add(item);

            sumXsl += toDouble(item.get("xsl"));
            sumBxsl += toDouble(item.get("bxsl"));
            sumJxsl += toDouble(item.get("jxsl"));
            sumDtXsl += toDouble(item.get("dtXsl"));
            sumJdtXsl += toDouble(item.get("jdtXsl"));
            sumZb += toDouble(item.get("zbxsl"));
            sumZj += toDouble(item.get("zjxsl"));
            sumKtxb += toDouble(item.get("ktxbxsl"));
            sumKtxj += toDouble(item.get("ktxjxsl"));
            sumPlnl += toDouble(full.get("plnl"));
        }

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("xsl", round(sumXsl, 1));
        summary.put("dtXsl", round(sumDtXsl, 1));
        summary.put("bxsl", round(sumBxsl, 1));
        summary.put("jxsl", round(sumJxsl, 1));
        summary.put("jdtXsl", round(sumJdtXsl, 1));
        summary.put("nyl", sumAreaJlx != 0 ? round((sumBxsl + sumPlnl / 100) / sumAreaJlx * 1000, 1) : null);
        summary.put("xjjNyl", sumAreaJlx != 0 ? round((sumJxsl + sumPlnl / 100) / sumAreaJlx * 1000, 1) : null);
        summary.put("lxnyl", sumAreaJlx != 0 ? round((sumBxsl + sumPlnl / 100) / sumAreaJlx * 1000, 1) : null);
        summary.put("elnyl", sumAreaJlx != 0 ? round((sumBxsl + sumPlnl * 0.2 / 100) / sumAreaJlx * 1000, 1) : null);
        summary.put("lxjnyl", sumAreaJlx != 0 ? round((sumJxsl + sumPlnl / 100) / sumAreaJlx * 1000, 1) : null);
        summary.put("eljnyl", sumAreaJlx != 0 ? round((sumJxsl + sumPlnl * 0.2 / 100) / sumAreaJlx * 1000, 1) : null);
        summary.put("staticNyl", sumAreaJlx != 0 ? round(sumBxsl / sumAreaJlx * 1000, 1) : null);
        summary.put("xjjStaticNyl", sumAreaJlx != 0 ? round(sumJxsl / sumAreaJlx * 1000, 1) : null);
        summary.put("zbxsl", round(sumZb, 1));
        summary.put("zjxsl", round(sumZj, 1));
        summary.put("ktxbxsl", round(sumKtxb, 1));
        summary.put("ktxjxsl", round(sumKtxj, 1));

        Map<String, Object> resultMap = new LinkedHashMap<>();
        resultMap.put("list", list);
        // 行政分区不返回汇总信息
        if (!"行政分区".equals(areaType == null ? "" : areaType.trim())) {
            resultMap.put("summary", summary);
        }
        watch.stop();
        return new ResultUtils<>(resultMap, "操作成功", true, list.size(), watch.getTime());
    }

    /** Object 转 double，null 返回 0 */
    private double toDouble(Object v) {
        if (v == null) return 0;
        if (v instanceof Number) return ((Number) v).doubleValue();
        try { return Double.parseDouble(v.toString()); } catch (Exception e) { return 0; }
    }

    /** 保留小数位 */
    private Double round(double v, int scale) {
        return new java.math.BigDecimal(v).setScale(scale, java.math.RoundingMode.HALF_UP).doubleValue();
    }

    /** BYZD1 类型值归一：兼容库中“水利分区”与前端传的“水利片区” */
    private String normalizeAreaType(String v) {
        String s = v.trim();
        return "水利分区".equals(s) ? "水利片区" : s;
    }

    /** 台风编号默认 2613 */
    private String defaultTyphoon(String code) {
        return (code == null || code.isEmpty()) ? "2613" : code;
    }

    /** 排涝能力类型默认 24h */
    private String defaultType(String type) {
        return (type == null || type.isEmpty()) ? "24h" : type;
    }

    // ===================== 排涝能力明细 CRUD =====================

    @RequestMapping("/SWZZ_SLP_PLNL/findResult")
    public ResultUtils<List<ESSlpPlnlPojo>> plnlFindResult(@RequestBody ColumnName param) {
        StopWatch watch = new StopWatch();
        watch.start();
        String typhoonCode = param.getPathname();
        List<ESSlpPlnlPojo> list = esslpPlnlData.selectList(typhoonCode);
        watch.stop();
        return new ResultUtils<>(list, "操作成功", true, list.size(), watch.getTime());
    }

    @RequestMapping("/SWZZ_SLP_PLNL/add")
    public ResultUtils<Integer> plnlAdd(@RequestBody ESSlpPlnlPojo pojo) {
        StopWatch watch = new StopWatch();
        watch.start();
        if (pojo.getID() == null || pojo.getID().isEmpty()) {
            pojo.setID(UUID.randomUUID().toString());
        }
        Integer r = esslpPlnlData.insertOne(pojo);
        watch.stop();
        return new ResultUtils<>(r, "操作成功", r > 0, r, watch.getTime());
    }

    @RequestMapping("/SWZZ_SLP_PLNL/modify")
    public ResultUtils<Integer> plnlModify(@RequestBody ESSlpPlnlPojo pojo) {
        StopWatch watch = new StopWatch();
        watch.start();
        Integer r = esslpPlnlData.updateOne(pojo);
        watch.stop();
        return new ResultUtils<>(r, "操作成功", r > 0, r, watch.getTime());
    }

    @RequestMapping("/SWZZ_SLP_PLNL/remove")
    public ResultUtils<Integer> plnlRemove(@RequestBody ColumnName param) {
        StopWatch watch = new StopWatch();
        watch.start();
        Integer r = esslpPlnlData.deleteOne(param.getPid());
        watch.stop();
        return new ResultUtils<>(r, "操作成功", r > 0, r, watch.getTime());
    }
}
