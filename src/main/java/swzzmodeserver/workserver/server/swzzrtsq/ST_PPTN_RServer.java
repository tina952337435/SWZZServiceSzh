package swzzmodeserver.workserver.server.swzzrtsq;

import swzzmodeserver.workserver.data.swzzrtsq.RTSQST_PPTN_RData;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_PPTN_RPojo;
import swzzmodeserver.tools.DateUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.time.ZoneId;
import swzzmodeserver.workserver.pojo.swzzrtsq.MaxRainResultPojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_STBPRP_BPojo;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ST_PPTN_RServer {
    @Autowired
    private RTSQST_PPTN_RData data;

    public List<ST_PPTN_RPojo> selectListByDay(List<String> stcdList, String stime, String etime, String mtype) {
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
        // 查询降雨数据
        List<ST_PPTN_RPojo> msprlist = data.selectListByTimeNull(stcdList, stime, etime, mtype);
        List<ST_PPTN_RPojo> sprlist = null != msprlist
                ? (msprlist.stream().filter(i -> null != i.getDRP() && i.getDRP() > 0).collect(Collectors.toList()))
                : msprlist;
        List<ST_PPTN_RPojo> pptnList = new ArrayList<>();
        if (null != sprlist) {
            for (String stcd : stcdList) {
                List<ST_PPTN_RPojo> collect = sprlist.stream()
                        .filter(i -> i.getSTCD().equals(stcd) && null != i.getDRP() && i.getDRP() > 0)
                        .collect(Collectors.toList());
                for (int i = 0; i < timedif; i++) {
                    Double DRPSum = 0.00;
                    int finalI = i;
                    long finalSTime = sTime;
                    List<ST_PPTN_RPojo> collectList = collect.stream().filter(j -> {
                        if (null != j.getTM()) {
                            Date stm = DateUtil.addTimeToDate(new Date(finalSTime), "d", finalI);
                            Date etm = DateUtil.addTimeToDate(
                                    DateUtil.addTimeToDate(new Date(finalSTime), "d", finalI + 1), "n", 5);
                            try {
                                return dateFormat.parse(j.getTM()).after(stm)
                                        && dateFormat.parse(j.getTM()).before(etm);
                            } catch (ParseException e) {
                                e.printStackTrace();
                            }
                        }
                        return false;
                    }).collect(Collectors.toList());
                    for (ST_PPTN_RPojo pptnRPojo : collectList) {
                        if (null != pptnRPojo.getDRP())
                            DRPSum += pptnRPojo.getDRP();
                    }

                    Date newDate = DateUtil.addTimeToDate(new Date(sTime), "d", finalI);

                    ST_PPTN_RPojo pptnRPojo = new ST_PPTN_RPojo();
                    pptnRPojo.setSTCD(stcd);
                    pptnRPojo.setDRP(Double.parseDouble(String.format("%.1f", DRPSum)));
                    pptnRPojo.setTM(dateFormat.format(newDate));
                    // pptnRPojo.setTM(dateFormat.format(new Date(sTime + (24 * 60 * 60 * 1000) *
                    // finalI)));
                    pptnList.add(pptnRPojo);
                }
            }
        }
        return pptnList;
    }

    public List<ST_PPTN_RPojo> selectListByHour(List<String> stcdList, String stime, String etime, String mtype) {
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        long timedif = 2, sTime = 0, eTime = 0;
        if (!(etime.equals("") && stime.equals(""))) {
            try {
                sTime = dateFormat.parse(stime).getTime();
                eTime = dateFormat.parse(etime).getTime();
                timedif = (eTime - sTime) / (60 * 60 * 1000);
                if (Integer.valueOf(new SimpleDateFormat("HH").format(eTime)) > 8) {
                    timedif = timedif + 1;
                }
                // System.out.println("timedif = " + timedif);
            } catch (ParseException e) {
                e.printStackTrace();
            }
        }
        // 查询降雨数据
        List<ST_PPTN_RPojo> sprlist = data.selectListByTime(stcdList, stime, etime, mtype);
        List<ST_PPTN_RPojo> pptnList = new ArrayList<>();
        if (null != sprlist) {
            for (String stcd : stcdList) {
                List<ST_PPTN_RPojo> collect = sprlist.stream()
                        .filter(i -> i.getSTCD().equals(stcd) && null != i.getDRP() && i.getDRP() > 0)
                        .collect(Collectors.toList());

                System.out.println("collect.size = " + collect.size());
                for (int i = 0; i < timedif; i++) {
                    Double DRPSum = 0.00;
                    int finalI = i;
                    long finalSTime = sTime;
                    Date newDate = DateUtil.addTimeToDate(new Date(sTime), "h", finalI);
                    // String tm = dateFormat.format(new Date(sTime + (1 * 60 * 60 * 1000) * (finalI
                    // + 1)));
                    // System.out.println("finalSTime " + tm +" S > " + dateForhmat.format(new
                    // Date(finalSTime + (1 * 60 * 60 * 1000) * finalI)) + " S <= " +
                    // dateFormat.format(new Date((finalSTime + (1 * 60 * 60 * 1000) * (finalI +
                    // 1)))));

                    List<ST_PPTN_RPojo> collectList = collect.stream().filter(j -> {
                        if (null != j.getTM()) {
                            try {
                                Date stm = DateUtil.addTimeToDate(new Date(finalSTime), "h", finalI);
                                Date etm = DateUtil.addTimeToDate(
                                        DateUtil.addTimeToDate(new Date(finalSTime), "h", finalI + 1), "n", 5);
                                return dateFormat.parse(j.getTM()).after(stm)
                                        && dateFormat.parse(j.getTM()).before(etm);
                                // return dateFormat.parse(j.getTM()).getTime() > finalSTime + (1 * 60 * 60 *
                                // 1000) * finalI
                                // && dateFormat.parse(j.getTM()).getTime() <= finalSTime + (1 * 60 * 60 * 1000)
                                // * (finalI + 1);
                            } catch (ParseException e) {
                                e.printStackTrace();
                            }
                        }
                        return false;
                    }).collect(Collectors.toList());
                    for (ST_PPTN_RPojo pptnRPojo : collectList) {
                        if (null != pptnRPojo.getDRP())
                            DRPSum += pptnRPojo.getDRP();
                    }

                    ST_PPTN_RPojo pptnRPojo = new ST_PPTN_RPojo();
                    pptnRPojo.setSTCD(stcd);
                    pptnRPojo.setDRP(Double.parseDouble(String.format("%.1f", DRPSum)));
                    pptnRPojo.setTM(dateFormat.format(newDate));
                    pptnList.add(pptnRPojo);
                }
            }
        }
        return pptnList;
    }

    /// isNull true 过滤掉降雨为0的数据
    public List<ST_PPTN_RPojo> selectListByHour(List<ST_PPTN_RPojo> sprlist, List<String> stcdList, String stime,
            String etime, boolean isNull) {
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        long timedif = 2, sTime = 0, eTime = 0;
        if (!(etime.equals("") && stime.equals(""))) {
            try {
                sTime = dateFormat.parse(stime).getTime();
                eTime = dateFormat.parse(etime).getTime();
                timedif = (eTime - sTime) / (60 * 60 * 1000);
                if (Integer.valueOf(new SimpleDateFormat("HH").format(eTime)) > 8) {
                    timedif = timedif + 1;
                }
                // System.out.println("timedif = " + timedif);
            } catch (ParseException e) {
                e.printStackTrace();
            }
        }
        // 查询降雨数据
        // List<ST_PPTN_RPojo> sprlist = new ArrayList<>();
        // if(isNull){
        // sprlist = data.selectListByTimeNull(stcdList, stime, etime);
        // }else{
        // sprlist = data.selectListByTime(stcdList, stime, etime);
        // }
        List<ST_PPTN_RPojo> pptnList = new ArrayList<>();
        if (null != sprlist) {
            for (String stcd : stcdList) {
                List<ST_PPTN_RPojo> collect = sprlist.stream()
                        .filter(i -> i.getSTCD().equals(stcd) && null != i.getDRP() && i.getDRP() > 0)
                        .collect(Collectors.toList());

                System.out.println("collect.size = " + collect.size());
                for (int i = 0; i < timedif; i++) {
                    Double DRPSum = 0.00;
                    int finalI = i;
                    long finalSTime = sTime;
                    Date newDate = DateUtil.addTimeToDate(new Date(sTime), "h", finalI);
                    // String tm = dateFormat.format(new Date(sTime + (1 * 60 * 60 * 1000) * (finalI
                    // + 1)));
                    // System.out.println("finalSTime " + tm +" S > " + dateForhmat.format(new
                    // Date(finalSTime + (1 * 60 * 60 * 1000) * finalI)) + " S <= " +
                    // dateFormat.format(new Date((finalSTime + (1 * 60 * 60 * 1000) * (finalI +
                    // 1)))));

                    List<ST_PPTN_RPojo> collectList = collect.stream().filter(j -> {
                        if (null != j.getTM()) {
                            try {
                                Date stm = DateUtil.addTimeToDate(new Date(finalSTime), "h", finalI);
                                Date etm = DateUtil.addTimeToDate(
                                        DateUtil.addTimeToDate(new Date(finalSTime), "h", finalI + 1), "n", 5);
                                return dateFormat.parse(j.getTM()).after(stm)
                                        && dateFormat.parse(j.getTM()).before(etm);
                                // return dateFormat.parse(j.getTM()).getTime() > finalSTime + (1 * 60 * 60 *
                                // 1000) * finalI
                                // && dateFormat.parse(j.getTM()).getTime() <= finalSTime + (1 * 60 * 60 * 1000)
                                // * (finalI + 1);
                            } catch (ParseException e) {
                                e.printStackTrace();
                            }
                        }
                        return false;
                    }).collect(Collectors.toList());
                    for (ST_PPTN_RPojo pptnRPojo : collectList) {
                        if (null != pptnRPojo.getDRP())
                            DRPSum += pptnRPojo.getDRP();
                    }

                    ST_PPTN_RPojo pptnRPojo = new ST_PPTN_RPojo();
                    pptnRPojo.setSTCD(stcd);
                    pptnRPojo.setDRP(Double.parseDouble(String.format("%.1f", DRPSum)));
                    pptnRPojo.setTM(dateFormat.format(newDate));
                    pptnList.add(pptnRPojo);
                }
            }
        }
        return pptnList;
    }

    /**
     * 计算多时段最大滑动雨量（混合精度）
     * 最大60min 使用 5 分钟数据滑动；3h/6h/12h/24h 使用小时数据滑动。
     * 小时数据由 5 分钟数据在内存聚合得到（复刻 queryHOURDRPList 的 DATEADD(SECOND,-1) 语义），
     * 避免对视图的第二次 DB 查询。
     * totalDrp（整时段累计）用 5 分钟数据计算，精度最高。
     *
     * @param rainData5min   5分钟雨量数据（仅DRP>0的记录，含STCD, TM, DRP）
     * @param stationInfoList 站点基础信息（STCD, STNM, HNNM, LGTD, LTTD）
     * @param stime           查询开始时间
     * @param etime           查询结束时间
     * @return MaxRainResultPojo
     */
    public MaxRainResultPojo calculateMaxSlidingRain(List<ST_PPTN_RPojo> rainData5min,
            List<ST_STBPRP_BPojo> stationInfoList,
            String stime, String etime) {
        long t0 = System.currentTimeMillis();

        MaxRainResultPojo result = new MaxRainResultPojo();
        List<MaxRainResultPojo.StationItem> stationItems = new ArrayList<>();

        // 构建 STCD → 站点基础信息的 Map
        Map<String, ST_STBPRP_BPojo> infoMap = new HashMap<>();
        if (stationInfoList != null) {
            for (ST_STBPRP_BPojo b : stationInfoList) {
                if (b.getSTCD() != null) {
                    infoMap.put(b.getSTCD(), b);
                }
            }
        }

        // 收集所有 STCD
        Set<String> allStcds = new LinkedHashSet<>();
        allStcds.addAll(infoMap.keySet());

        // 5分钟数据 → rainMap；小时数据由 5分钟内存聚合得到
        Map<String, Map<Long, Long>> rainMap5min = buildRainMap(rainData5min);
        Map<String, Map<Long, Long>> rainMapHour = aggregateHourRainMap(rainMap5min);

        long t1 = System.currentTimeMillis();

        long stEpoch = parseEpochFast(stime);
        long etEpoch = parseEpochFast(etime);

        // 5分钟网格（用于 60min 窗口 + totalDrp）
        long[] times5min = buildTimes(stEpoch, etEpoch, 5 * 60 * 1000L);
        long windowMs60min = 60L * 60 * 1000L;

        // 1小时网格（用于 1h/3h/6h/12h/24h 窗口）
        long[] timesHour = buildTimes(stEpoch, etEpoch, 60L * 60 * 1000L);
        long[] windowMsHours = { 1L * 60 * 60 * 1000, 3L * 60 * 60 * 1000, 6L * 60 * 60 * 1000,
                12L * 60 * 60 * 1000, 24L * 60 * 60 * 1000 };

        // 仅用于输出格式化（调用次数少，无需优化）
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

        int stationWithRain = 0;
        int stationNoRain = 0;
        for (String stcd : allStcds) {
            Map<Long, Long> stRain5min = rainMap5min.getOrDefault(stcd, Collections.emptyMap());
            Map<Long, Long> stRainHour = rainMapHour.getOrDefault(stcd, Collections.emptyMap());

            // 5分钟前缀和（用于 totalDrp + 60min 窗口）
            long[] prefix5min = buildPrefix(stRain5min, times5min);
            double totalDrp = prefix5min[times5min.length] / 10.0;

            MaxRainResultPojo.StationItem item = new MaxRainResultPojo.StationItem();
            item.setStcd(stcd);
            item.setTotalDrp(totalDrp);

            ST_STBPRP_BPojo info = infoMap.get(stcd);
            if (info != null) {
                item.setStnm(info.getSTNM());
                item.setHnnm(info.getHNNM());
                item.setAddvnm(info.getADDVNM());
                item.setLgtd(info.getLGTD());
                item.setLttd(info.getLTTD());
            }

            // 如果该站没有任何雨量数据，直接填充空结果跳过滑动窗口计算
            if (stRain5min.isEmpty() && stRainHour.isEmpty()) {
                stationNoRain++;
                for (int w = 0; w < 6; w++) {
                    MaxRainResultPojo.WindowRainInfo win = new MaxRainResultPojo.WindowRainInfo();
                    win.setStcd(stcd);
                    win.setDrp(0.0);
                    if (info != null) {
                        win.setStnm(info.getSTNM());
                    }
                    setWindowField(item, w, win);
                }
                stationItems.add(item);
                continue;
            }
            stationWithRain++;

            // 60min 窗口：5分钟网格
            long[] r60 = slideSingleWindow(prefix5min, times5min, windowMs60min);
            MaxRainResultPojo.WindowRainInfo win60 = new MaxRainResultPojo.WindowRainInfo();
            win60.setStcd(stcd);
            win60.setDrp(r60[0] / 10.0);
            win60.setStime(sdf.format(new Date(times5min[(int) r60[1]])));
            win60.setEtime(sdf.format(new Date(times5min[(int) r60[2]])));
            if (info != null) {
                win60.setStnm(info.getSTNM());
            }
            item.setMax60min(win60);

            // 1h/3h/6h/12h/24h 窗口：1小时网格
            long[] prefixHour = buildPrefix(stRainHour, timesHour);
            for (int w = 0; w < 5; w++) {
                long[] rw = slideSingleWindow(prefixHour, timesHour, windowMsHours[w]);
                MaxRainResultPojo.WindowRainInfo win = new MaxRainResultPojo.WindowRainInfo();
                win.setStcd(stcd);
                win.setDrp(rw[0] / 10.0);
                win.setStime(sdf.format(new Date(timesHour[(int) rw[1]])));
                win.setEtime(sdf.format(new Date(timesHour[(int) rw[2]])));
                if (info != null) {
                    win.setStnm(info.getSTNM());
                }
                setWindowField(item, w + 1, win);
            }

            stationItems.add(item);
        }

        long t2 = System.currentTimeMillis();

        result.setStations(stationItems);

        MaxRainResultPojo.Summary summary = new MaxRainResultPojo.Summary();
        summary.setMax60min(findGlobalMax(stationItems, 0));
        summary.setMax1h(findGlobalMax(stationItems, 1));
        summary.setMax3h(findGlobalMax(stationItems, 2));
        summary.setMax6h(findGlobalMax(stationItems, 3));
        summary.setMax12h(findGlobalMax(stationItems, 4));
        summary.setMax24h(findGlobalMax(stationItems, 5));
        result.setSummary(summary);

        long t3 = System.currentTimeMillis();

        System.out.println("========== calculateMaxSlidingRain 耗时分析 ==========");
        System.out.println("总站点数: " + allStcds.size());
        System.out.println("有雨站点: " + stationWithRain + " | 无雨站点: " + stationNoRain);
        System.out.println("5分钟网格点数: " + times5min.length + " | 小时网格点数: " + timesHour.length
                + " (范围: " + stime + " ~ " + etime + ")");
        System.out.println("---");
        System.out.println("阶段1-数据分组: " + (t1 - t0) + " ms");
        System.out.println("阶段2-逐站前缀和+滑动窗口:  " + (t2 - t1) + " ms");
        System.out.println("阶段3-汇总Summary:            " + (t3 - t2) + " ms");
        System.out.println("calculateMaxSlidingRain 总耗时: " + (t3 - t0) + " ms");
        System.out.println("=====================================================");

        return result;
    }

    /**
     * 将雨量数据按 STCD 分组，构建 (epoch → drp×10) 的 Map。
     * 用快速解析替代 SimpleDateFormat.parse()，避免每条记录创建 Calendar 对象。
     */
    private Map<String, Map<Long, Long>> buildRainMap(List<ST_PPTN_RPojo> rainData) {
        Map<String, Map<Long, Long>> rainMap = new HashMap<>();
        if (rainData != null) {
            for (ST_PPTN_RPojo r : rainData) {
                if (r.getSTCD() == null || r.getTM() == null || r.getDRP() == null)
                    continue;
                try {
                    long epoch = parseEpochFast(r.getTM());
                    long val = Math.round(r.getDRP() * 10.0);
                    rainMap.computeIfAbsent(r.getSTCD(), k -> new HashMap<>()).put(epoch, val);
                } catch (Exception ignored) {
                }
            }
        }
        return rainMap;
    }

    /**
     * 将 5分钟数据在内存聚合为小时数据。
     * 复刻 queryHOURDRPList 的 DATEADD(SECOND,-1) 语义：tm 减 1 秒后向下取整到小时，
     * 使整点记录（如 10:00:00）归入前一个小时桶（09:00-10:00）。
     */
    private Map<String, Map<Long, Long>> aggregateHourRainMap(Map<String, Map<Long, Long>> rainMap5min) {
        Map<String, Map<Long, Long>> hourMap = new HashMap<>();
        for (Map.Entry<String, Map<Long, Long>> e : rainMap5min.entrySet()) {
            Map<Long, Long> stHour = hourMap.computeIfAbsent(e.getKey(), k -> new HashMap<>());
            for (Map.Entry<Long, Long> rec : e.getValue().entrySet()) {
                long hourEpoch = ((rec.getKey() - 1000L) / 3600000L) * 3600000L;
                stHour.merge(hourEpoch, rec.getValue(), Long::sum);
            }
        }
        return hourMap;
    }

    /**
     * 构建时间网格（从 stEpoch 开始，每 gridStep 一个点）
     */
    private long[] buildTimes(long stEpoch, long etEpoch, long gridStep) {
        int gridSize = (int) ((etEpoch - stEpoch) / gridStep) + 1;
        long[] times = new long[gridSize];
        for (int i = 0; i < gridSize; i++) {
            times[i] = stEpoch + i * gridStep;
        }
        return times;
    }

    /**
     * 构建单站点的前缀和数组（times 长度 + 1）
     */
    private long[] buildPrefix(Map<Long, Long> stRain, long[] times) {
        long[] prefix = new long[times.length + 1];
        for (int i = 0; i < times.length; i++) {
            Long v = stRain.get(times[i]);
            prefix[i + 1] = prefix[i] + (v != null ? v : 0L);
        }
        return prefix;
    }

    /**
     * 单窗口滑动：在指定网格上计算窗口内的最大累计雨量。
     *
     * @return long[]{maxSum(drp×10), maxLeftIndex, maxRightIndex}
     */
    private long[] slideSingleWindow(long[] prefix, long[] times, long windowMs) {
        int left = 0;
        long maxSum = 0;
        int maxLeft = 0;
        int maxRight = 0;
        for (int right = 0; right < times.length; right++) {
            long tRight = times[right];
            while (left < right && tRight - times[left] >= windowMs) {
                left++;
            }
            long sum = prefix[right + 1] - prefix[left];
            if (sum > maxSum) {
                maxSum = sum;
                maxLeft = left;
                maxRight = right;
            }
        }
        return new long[] { maxSum, maxLeft, maxRight };
    }

    /**
     * 构建片区的面平均和序列（每个时刻 = 片区内所有站点雨量之和，缺测按 0）
     */
    private long[] buildAreaSum(Map<String, Map<Long, Long>> rainMap, List<String> stcdList, long[] times) {
        long[] areaSum = new long[times.length];
        for (int i = 0; i < times.length; i++) {
            long sum = 0;
            for (String stcd : stcdList) {
                Map<Long, Long> stRain = rainMap.get(stcd);
                if (stRain != null) {
                    Long v = stRain.get(times[i]);
                    if (v != null) {
                        sum += v;
                    }
                }
            }
            areaSum[i] = sum;
        }
        return areaSum;
    }

    /**
     * 对 long 数组构建前缀和（返回长度 + 1 的数组）
     */
    private long[] prefixSum(long[] values) {
        long[] prefix = new long[values.length + 1];
        for (int i = 0; i < values.length; i++) {
            prefix[i + 1] = prefix[i] + values[i];
        }
        return prefix;
    }

    private void setWindowField(MaxRainResultPojo.StationItem item, int w,
            MaxRainResultPojo.WindowRainInfo win) {
        switch (w) {
            case 0:
                item.setMax60min(win);
                break;
            case 1:
                item.setMax1h(win);
                break;
            case 2:
                item.setMax3h(win);
                break;
            case 3:
                item.setMax6h(win);
                break;
            case 4:
                item.setMax12h(win);
                break;
            case 5:
                item.setMax24h(win);
                break;
        }
    }

    private MaxRainResultPojo.WindowRainInfo findGlobalMax(List<MaxRainResultPojo.StationItem> items, int windowIndex) {
        MaxRainResultPojo.WindowRainInfo best = null;
        double maxDrp = -1;
        for (MaxRainResultPojo.StationItem item : items) {
            MaxRainResultPojo.WindowRainInfo win = null;
            switch (windowIndex) {
                case 0:
                    win = item.getMax60min();
                    break;
                case 1:
                    win = item.getMax1h();
                    break;
                case 2:
                    win = item.getMax3h();
                    break;
                case 3:
                    win = item.getMax6h();
                    break;
                case 4:
                    win = item.getMax12h();
                    break;
                case 5:
                    win = item.getMax24h();
                    break;
            }
            if (win != null && win.getDrp() != null && win.getDrp() > maxDrp) {
                maxDrp = win.getDrp();
                best = win;
            }
        }
        return best;
    }

    /**
     * 快速解析固定格式 "yyyy-MM-dd HH:mm:ss" 为 epoch 毫秒。
     * 用手动字符运算 + LocalDateTime 替代 SimpleDateFormat，
     * 避免每条记录创建 Calendar 对象，性能提升 5-10 倍。
     */
    private static long parseEpochFast(String tm) {
        int year = (tm.charAt(0) - '0') * 1000 + (tm.charAt(1) - '0') * 100 + (tm.charAt(2) - '0') * 10
                + (tm.charAt(3) - '0');
        int month = (tm.charAt(5) - '0') * 10 + (tm.charAt(6) - '0');
        int day = (tm.charAt(8) - '0') * 10 + (tm.charAt(9) - '0');
        int hour = (tm.charAt(11) - '0') * 10 + (tm.charAt(12) - '0');
        int minute = (tm.charAt(14) - '0') * 10 + (tm.charAt(15) - '0');
        int second = (tm.charAt(17) - '0') * 10 + (tm.charAt(18) - '0');
        return LocalDateTime.of(year, month, day, hour, minute, second)
                .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
    }

    /**
     * 计算片区面平均雨量的滑动窗口最大（等权重面平均口径，混合精度）。
     * 面平均序列 = 片区内所有站点在同一时刻的雨量求和 / 站点总数（缺测按 0 处理），
     * 再对这条面平均序列做滑动窗口求 max。
     * 最大60min 用 5 分钟数据；3h/6h/12h/24h 用小时数据（由 5 分钟内存聚合）。
     *
     * @param rainData5min  5分钟雨量数据，含 STCD、TM、DRP
     * @param areaStations  片区标识 → 该片区内站点码列表
     * @param stime         查询开始时间
     * @param etime         查询结束时间
     * @return 片区标识 → 5 个窗口（60min/3h/6h/12h/24h）面平均结果，含雨量、起止时间
     */
    public Map<String, List<MaxRainResultPojo.WindowRainInfo>> calculateAreaMaxSlidingRain(
            List<ST_PPTN_RPojo> rainData5min,
            Map<String, List<String>> areaStations,
            String stime, String etime) {
        Map<String, List<MaxRainResultPojo.WindowRainInfo>> result = new HashMap<>();
        if (areaStations == null || areaStations.isEmpty()) {
            return result;
        }

        Map<String, Map<Long, Long>> rainMap5min = buildRainMap(rainData5min);
        Map<String, Map<Long, Long>> rainMapHour = aggregateHourRainMap(rainMap5min);

        long stEpoch = parseEpochFast(stime);
        long etEpoch = parseEpochFast(etime);

        // 5分钟网格（60min 窗口）
        long[] times5min = buildTimes(stEpoch, etEpoch, 5 * 60 * 1000L);
        long windowMs60min = 60L * 60 * 1000L;

        // 1小时网格（1h/3h/6h/12h/24h 窗口）
        long[] timesHour = buildTimes(stEpoch, etEpoch, 60L * 60 * 1000L);
        long[] windowMsHours = { 1L * 60 * 60 * 1000, 3L * 60 * 60 * 1000, 6L * 60 * 60 * 1000,
                12L * 60 * 60 * 1000, 24L * 60 * 60 * 1000 };

        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

        for (Map.Entry<String, List<String>> entry : areaStations.entrySet()) {
            List<String> stcdList = entry.getValue();
            if (stcdList == null || stcdList.isEmpty()) {
                continue;
            }
            int stationCount = stcdList.size();

            List<MaxRainResultPojo.WindowRainInfo> windows = new ArrayList<>(6);

            // 60min 窗口：5分钟网格面平均
            long[] areaSum5min = buildAreaSum(rainMap5min, stcdList, times5min);
            long[] prefix5min = prefixSum(areaSum5min);
            long[] r60 = slideSingleWindow(prefix5min, times5min, windowMs60min);
            windows.add(buildAreaWindow(r60, times5min, stationCount, sdf));

            // 1h/3h/6h/12h/24h 窗口：1小时网格面平均
            long[] areaSumHour = buildAreaSum(rainMapHour, stcdList, timesHour);
            long[] prefixHour = prefixSum(areaSumHour);
            for (int w = 0; w < 5; w++) {
                long[] rw = slideSingleWindow(prefixHour, timesHour, windowMsHours[w]);
                windows.add(buildAreaWindow(rw, timesHour, stationCount, sdf));
            }

            result.put(entry.getKey(), windows);
        }

        return result;
    }

    /**
     * 将滑动窗口结果（[maxSum, maxLeft, maxRight]）组装成 WindowRainInfo，
     * 雨量按站点数换算为面平均，起止时间取自网格。
     */
    private MaxRainResultPojo.WindowRainInfo buildAreaWindow(long[] r, long[] times, int stationCount,
            SimpleDateFormat sdf) {
        MaxRainResultPojo.WindowRainInfo win = new MaxRainResultPojo.WindowRainInfo();
        win.setDrp(r[0] / 10.0 / stationCount);
        win.setStime(sdf.format(new Date(times[(int) r[1]])));
        win.setEtime(sdf.format(new Date(times[(int) r[2]])));
        return win;
    }
}
