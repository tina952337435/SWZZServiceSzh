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
     * 入参（都可选）：typhoonCode(默认2613)、type(默认24h)、stime/etime(默认 etime=当前整点, stime=etime-12h)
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
        String type = defaultType(param.get("type"));
        Map<String, Object> result = slpForecastService.refreshSnapshot(stime, etime, typhoonCode, type);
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
    @RequestMapping("/SWZZ_SW_QUERY/query")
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
        double sumXsl = 0, sumBxsl = 0, sumPlnl = 0, sumAreaJlx = 0, sumDtXsl = 0;      // 全市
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
            item.put("sw", isModel ? full.get("sw") : full.get("actualSw"));               // 实测水位
            item.put("xsl", isModel ? full.get("xsl") : full.get("actualXsl"));            // 当前库容
            item.put("dtXsl", full.get("dtXsl"));                                         // 动态库容
            item.put("bxsl", full.get("bxsl"));                                            // 距保证水位剩余库容
            item.put("nyl", full.get("bzNyl"));                                            // 纳雨量(保证)
            item.put("tm", isModel ? full.get("swTm") : full.get("actualTm"));            // 实测水位对应时间
            list.add(item);

            sumXsl += toDouble(isModel ? full.get("xsl") : full.get("actualXsl"));
            sumDtXsl += toDouble(full.get("dtXsl"));
            sumBxsl += toDouble(full.get("bxsl"));
            sumPlnl += toDouble(full.get("plnl"));
        }

        // 全市汇总
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("xsl", round(sumXsl, 1));    // 全市总蓄量
        summary.put("dtXsl", round(sumDtXsl, 1));  // 全市动态库容
        summary.put("bxsl", round(sumBxsl, 1));  // 全市保证可调蓄库容
        summary.put("nyl", sumAreaJlx != 0 ? round((sumBxsl + sumPlnl / 100) / sumAreaJlx * 1000, 1) : null); // 全市纳雨量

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
