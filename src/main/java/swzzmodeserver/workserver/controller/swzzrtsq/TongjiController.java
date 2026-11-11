package swzzmodeserver.workserver.controller.swzzrtsq;

import org.apache.commons.lang3.time.StopWatch;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import swzzmodeserver.tools.ResultUtils;
import swzzmodeserver.tools.javalog;
import swzzmodeserver.workserver.server.swzzrtsq.TongjiServer;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * 统计数据（日/月/年）同步整理接口
 *
 * 数据来源：wds.daydb / wds.monthdb / wds.yeardb
 * 落库：雨量 -> ST_PSTAT_R；潮位极值 -> ST_RVEVS_R；潮位均值 -> ST_RVAV_R
 *
 * 传参（URL query 参数）：
 *   stime/etime：时间范围，格式 yyyy-MM-dd HH:mm:ss，不传则走默认回看窗口
 *   stcd：站点列表，逗号分隔，不传则全部
 *   element：PPTN=仅雨量 / TIDE=仅潮位 / 不传=全部
 * 因雨量按水文日（8时-8时）、潮位按自然日，日界不同，定时器可分开调：
 *   潮位（自然日）：每天凌晨调 ?element=TIDE
 *   雨量（水文日）：每天 08:30 后调 ?element=PPTN
 */
@RestController
@RequestMapping("/Tongji")
public class TongjiController {

    @Autowired
    private TongjiServer tongjiServer;

    @Value("${file.path.templatefilepath}")
    private String templatefilepath;

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /**
     * 日统计同步。默认回看最近 15 天（覆盖源库延迟入库与补录修正）。
     */
    @RequestMapping("/syncDayData")
    public ResultUtils syncDayData(
            @RequestParam(required = false) String stime,
            @RequestParam(required = false) String etime,
            @RequestParam(required = false) String stcd,
            @RequestParam(required = false) String element) {
        return doSync("DAY", stime, etime, stcd, element, 15, "D");
    }

    /**
     * 月统计同步。默认回看最近 3 个月。
     */
    @RequestMapping("/syncMonthData")
    public ResultUtils syncMonthData(
            @RequestParam(required = false) String stime,
            @RequestParam(required = false) String etime,
            @RequestParam(required = false) String stcd,
            @RequestParam(required = false) String element) {
        return doSync("MONTH", stime, etime, stcd, element, 3, "M");
    }

    /**
     * 年统计同步。默认回看最近 3 年。
     */
    @RequestMapping("/syncYearData")
    public ResultUtils syncYearData(
            @RequestParam(required = false) String stime,
            @RequestParam(required = false) String etime,
            @RequestParam(required = false) String stcd,
            @RequestParam(required = false) String element) {
        return doSync("YEAR", stime, etime, stcd, element, 3, "Y");
    }

    /**
     * 日统计补录：指定时间区间全量重拉 + upsert，用于源库修正后重算。
     */
    @RequestMapping("/repairDayData")
    public ResultUtils repairDayData(
            @RequestParam(required = false) String stime,
            @RequestParam(required = false) String etime,
            @RequestParam(required = false) String stcd,
            @RequestParam(required = false) String element) {
        StopWatch watch = new StopWatch();
        watch.start();
        if (stime == null || stime.isEmpty() || etime == null || etime.isEmpty()) {
            return new ResultUtils<>(null, "补录需指定 stime 和 etime", false, 0L, watch.getTime());
        }
        return doSync("DAY", stime, etime, stcd, element, 0, "D");
    }

    /**
     * 小时统计同步。默认回看最近 24 小时（覆盖源库延迟入库与补录修正）。
     */
    @RequestMapping("/syncHourData")
    public ResultUtils syncHourData(
            @RequestParam(required = false) String stime,
            @RequestParam(required = false) String etime,
            @RequestParam(required = false) String stcd,
            @RequestParam(required = false) String element) {
        return doSync("HOUR", stime, etime, stcd, element, 24, "H");
    }

    /**
     * 小时统计补录：指定时间区间全量重拉 + upsert，用于源库修正后重算。
     */
    @RequestMapping("/repairHourData")
    public ResultUtils repairHourData(
            @RequestParam(required = false) String stime,
            @RequestParam(required = false) String etime,
            @RequestParam(required = false) String stcd,
            @RequestParam(required = false) String element) {
        StopWatch watch = new StopWatch();
        watch.start();
        if (stime == null || stime.isEmpty() || etime == null || etime.isEmpty()) {
            return new ResultUtils<>(null, "补录需指定 stime 和 etime", false, 0L, watch.getTime());
        }
        return doSync("HOUR", stime, etime, stcd, element, 0, "H");
    }

    private ResultUtils doSync(String period, String stime, String etime, String stcd,
                               String element, int backCount, String backUnit) {
        StopWatch watch = new StopWatch();
        watch.start();

        // 默认回看窗口
        if (stime == null || stime.isEmpty()) {
            LocalDateTime now = LocalDateTime.now();
            stime = minus(now, backCount, backUnit).format(FMT);
        }
        if (etime == null || etime.isEmpty()) {
            etime = LocalDateTime.now().format(FMT);
        }

        List<String> stcdList = new ArrayList<>();
        if (stcd != null && !stcd.isEmpty()) {
            stcdList = Arrays.asList(stcd.split(","));
        }

        new javalog().writelog("进入统计同步接口：" + period + "(element=" + element + ")，stime=" + stime
                + "，etime=" + etime, templatefilepath, "SWZZServiceTJ");

        Map<String, Object> result = tongjiServer.syncStatData(period, stime, etime, stcdList, element);
        watch.stop();
        int affected = (int) result.getOrDefault("affectedCount", 0);
        return new ResultUtils<>(result, period + " 统计同步完成", true, affected, watch.getTime());
    }

    private LocalDateTime minus(LocalDateTime base, int count, String unit) {
        switch (unit) {
            case "M":
                return base.minusMonths(count);
            case "Y":
                return base.minusYears(count);
            case "H":
                return base.minusHours(count);
            case "D":
            default:
                return base.minusDays(count);
        }
    }
}
