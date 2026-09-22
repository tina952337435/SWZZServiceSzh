package swzzmodeserver.workserver.controller.swzzflood;

import org.apache.commons.lang3.time.StopWatch;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import swzzmodeserver.tools.ResultUtils;
import swzzmodeserver.workserver.data.swzzflood.ST_RAINSTORMFREQUENCY_RData;
import swzzmodeserver.workserver.pojo.swzzflood.DataRainPatternParam;
import swzzmodeserver.workserver.pojo.swzzflood.ST_RAINSTORMFREQUENCY_RPojo;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 雨型统计：多年暴雨级别对比（暴雨频次）
 * 按暴雨级别（DRP24 分级）× 年份 × 雨型（Ⅰ-Ⅶ）统计场次
 */
@RestController
@RequestMapping("/SWZZ_FLOOD_DATARAINPATTERN")
public class DataRainPatternController {

    @Autowired
    private ST_RAINSTORMFREQUENCY_RData data;

    @RequestMapping("/getRainPatternTypeNum")
    public ResultUtils getRainPatternTypeNum(@RequestBody DataRainPatternParam param) {
        StopWatch watch = new StopWatch();
        watch.start();
        try {
            String[] grades = (param.getGRADE() == null || param.getGRADE().isEmpty())
                    ? new String[]{"暴雨", "大暴雨", "特大暴雨"}
                    : param.getGRADE().split(",");
            String[] years = (param.getYEARS() == null || param.getYEARS().isEmpty())
                    ? new String[]{String.valueOf(java.time.Year.now().getValue())}
                    : param.getYEARS().split(",");
            int sMonth = param.getSMONTH() == null ? 1 : param.getSMONTH();
            int eMonth = param.getEMONTH() == null ? 12 : param.getEMONTH();

            // 查询暴雨频率结果表（按站码）
            List<ST_RAINSTORMFREQUENCY_RPojo> allList = data.selectList(param.getSTCD(), null, null);

            List<Map<String, Object>> result = new ArrayList<>();
            for (String grade : grades) {
                double min = 0, max = 0;
                if ("暴雨".equals(grade)) { min = 50; max = 100; }
                else if ("大暴雨".equals(grade)) { min = 100; max = 200; }
                else if ("特大暴雨".equals(grade)) { min = 200; max = 100000; }
                else { continue; }

                for (String year : years) {
                    int one = 0, two = 0, three = 0, four = 0, five = 0, six = 0, seven = 0, total = 0;
                    for (ST_RAINSTORMFREQUENCY_RPojo p : allList) {
                        if (p.getDRP24() == null || p.getBGTM() == null) continue;
                        if (p.getDRP24() < min || p.getDRP24() >= max) continue;
                        if (!inYearMonth(p.getBGTM(), year, sMonth, eMonth)) continue;
                        total++;
                        String rtype = p.getRTYPE();
                        if ("Ⅰ".equals(rtype)) one++;
                        else if ("Ⅱ".equals(rtype)) two++;
                        else if ("Ⅲ".equals(rtype)) three++;
                        else if ("Ⅳ".equals(rtype)) four++;
                        else if ("Ⅴ".equals(rtype)) five++;
                        else if ("Ⅵ".equals(rtype)) six++;
                        else if ("Ⅶ".equals(rtype)) seven++;
                    }
                    Map<String, Object> row = new HashMap<>();
                    row.put("YEAR", year);
                    row.put("ONE", one);
                    row.put("TWO", two);
                    row.put("THREE", three);
                    row.put("FOUR", four);
                    row.put("FIVE", five);
                    row.put("SIX", six);
                    row.put("SEVEN", seven);
                    row.put("NUMBER", total);
                    row.put("GRADE", grade);
                    result.add(row);
                }
            }
            watch.stop();
            return new ResultUtils<>(result, "操作成功", true, result.size(), watch.getTime());
        } catch (Exception e) {
            watch.stop();
            return new ResultUtils<>(null, "操作失败：" + e.getMessage(), false, -1, watch.getTime());
        }
    }

    /**
     * 判断时间字符串（yyyy-MM-dd HH:mm:ss）是否落在 [year-sMonth-01, year-eMonth-月末]
     */
    private boolean inYearMonth(String bgtm, String year, int sMonth, int eMonth) {
        if (bgtm == null || bgtm.length() < 7) return false;
        if (!bgtm.startsWith(year + "-")) return false;
        try {
            int month = Integer.parseInt(bgtm.substring(5, 7));
            return month >= sMonth && month <= eMonth;
        } catch (NumberFormatException e) {
            return false;
        }
    }
}
