package swzzmodeserver.tools;

import org.jfree.chart.ChartFactory;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.StandardChartTheme;
import org.jfree.chart.axis.AxisLocation;
import org.jfree.chart.axis.CategoryAxis;
import org.jfree.chart.axis.CategoryLabelPositions;
import org.jfree.chart.axis.DateAxis;
import org.jfree.chart.axis.DateTickUnit;
import org.jfree.chart.axis.DateTickUnitType;
import org.jfree.chart.axis.NumberAxis;
import org.jfree.chart.axis.NumberTickUnit;
import org.jfree.chart.annotations.CategoryLineAnnotation;
import org.jfree.chart.annotations.XYTextAnnotation;
import org.jfree.chart.labels.ItemLabelAnchor;
import org.jfree.chart.labels.ItemLabelPosition;
import org.jfree.chart.labels.PieSectionLabelGenerator;
import org.jfree.chart.labels.StandardCategoryItemLabelGenerator;
import org.jfree.chart.plot.CategoryPlot;
import org.jfree.chart.plot.DatasetRenderingOrder;
import org.jfree.chart.plot.PiePlot;
import org.jfree.chart.plot.PiePlot3D;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.chart.plot.XYPlot;
import org.jfree.chart.renderer.category.BarRenderer;
import org.jfree.chart.renderer.category.GroupedStackedBarRenderer;
import org.jfree.chart.renderer.category.LineAndShapeRenderer;
import org.jfree.chart.renderer.category.StackedBarRenderer;
import org.jfree.chart.renderer.category.StandardBarPainter;
import org.jfree.data.KeyToGroupMap;
import org.jfree.chart.renderer.xy.XYLineAndShapeRenderer;
import org.jfree.chart.title.TextTitle;
import org.jfree.chart.ui.HorizontalAlignment;
import org.jfree.chart.ui.RectangleEdge;
import org.jfree.chart.ui.TextAnchor;
import org.jfree.data.category.CategoryDataset;
import org.jfree.data.category.DefaultCategoryDataset;
import org.jfree.data.general.DefaultPieDataset;
import org.jfree.data.general.PieDataset;
import org.jfree.data.time.Day;
import org.jfree.data.time.Millisecond;
import org.jfree.data.time.TimeSeries;
import org.jfree.data.time.TimeSeriesCollection;

import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Date;

public class SqkbChartUtils {

    static {
        try {
            java.net.URL fontsUrl = SqkbChartUtils.class.getClassLoader().getResource("fonts");
            if (fontsUrl != null) {
                java.io.File fontsDir = new java.io.File(fontsUrl.getPath());
                java.io.File[] fontFiles = fontsDir.listFiles();
                for (java.io.File f : fontFiles == null ? new java.io.File[0] : fontFiles) {
                    if (f.getName().endsWith(".ttf") || f.getName().endsWith(".ttc")) {
                        java.awt.Font font = java.awt.Font.createFont(java.awt.Font.TRUETYPE_FONT, f);
                        java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(font);
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static String generateRainfallChart(List<Map<String, Object>> hourlyData, String stationName, String savePath) {
        try {
            // 设置中文字体
            StandardChartTheme theme = new StandardChartTheme("CN");
            theme.setLargeFont(new Font("宋体", Font.BOLD, 14));
            theme.setRegularFont(new Font("宋体", Font.PLAIN, 12));
            theme.setExtraLargeFont(new Font("宋体", Font.BOLD, 16));
            ChartFactory.setChartTheme(theme);

            // 准备数据
            String[] timeLabels = new String[hourlyData.size()];
            double[] rainValues = new double[hourlyData.size()];
            double[] cumulativeValues = new double[hourlyData.size()];
            double cumulative = 0;

            for (int i = 0; i < hourlyData.size(); i++) {
                Map<String, Object> record = hourlyData.get(i);
                double drp = record.get("drp") != null ? ((Number) record.get("drp")).doubleValue() : 0;
                rainValues[i] = drp;
                cumulative += drp;
                cumulativeValues[i] = cumulative;

                String tm = record.get("tm") != null ? record.get("tm").toString() : "";
                if (tm.length() >= 16) {
                    timeLabels[i] = tm.substring(11, 16);
                } else {
                    timeLabels[i] = tm;
                }
            }

            // 创建数据集
            DefaultCategoryDataset dataset = new DefaultCategoryDataset();
            for (int i = 0; i < hourlyData.size(); i++) {
                dataset.addValue(rainValues[i], "降雨量(mm)", timeLabels[i]);
                dataset.addValue(cumulativeValues[i], "累计(mm)", timeLabels[i]);
            }

            // 创建图表
            JFreeChart chart = ChartFactory.createLineChart(
                    stationName + " 降雨过程图",
                    "时间",
                    "降雨量(mm)",
                    dataset,
                    PlotOrientation.VERTICAL,
                    true,
                    true,
                    false
            );

            CategoryPlot plot = chart.getCategoryPlot();

            // 第一个渲染器：柱状图
            BarRenderer barRenderer = new BarRenderer() {
                @Override
                public Paint getItemPaint(int row, int column) {
                    if (row == 0) {
                        return new Color(65, 105, 225);
                    }
                    return super.getItemPaint(row, column);
                }
            };
            barRenderer.setDefaultItemLabelsVisible(true);
            barRenderer.setDefaultItemLabelGenerator(new StandardCategoryItemLabelGenerator());
            barRenderer.setDefaultPositiveItemLabelPosition(new ItemLabelPosition(ItemLabelAnchor.OUTSIDE3, TextAnchor.BOTTOM_CENTER));
            plot.setRenderer(0, barRenderer);

            // 第二个渲染器：折线图
            org.jfree.chart.renderer.category.LineAndShapeRenderer lineRenderer =
                    new org.jfree.chart.renderer.category.LineAndShapeRenderer(true, true);
            lineRenderer.setSeriesPaint(0, new Color(220, 20, 60));
            lineRenderer.setSeriesStroke(0, new BasicStroke(2.0f));
            lineRenderer.setDefaultItemLabelsVisible(true);
            lineRenderer.setDefaultItemLabelGenerator(new StandardCategoryItemLabelGenerator("{2}", new DecimalFormat("0.0")));
            plot.setRenderer(1, lineRenderer);

            // Y轴
            NumberAxis yAxis = (NumberAxis) plot.getRangeAxis();
            yAxis.setTickUnit(new NumberTickUnit(5));
            double maxY = Math.max(Arrays.stream(cumulativeValues).max().orElse(0), Arrays.stream(rainValues).max().orElse(0)) * 1.2;
            yAxis.setRange(0, maxY);

            // X轴
            CategoryAxis xAxis = plot.getDomainAxis();
            xAxis.setCategoryLabelPositions(org.jfree.chart.axis.CategoryLabelPositions.UP_45);

            plot.setBackgroundPaint(new Color(245, 245, 245));

            // 保存图片
            BufferedImage image = chart.createBufferedImage(800, 500);
            File file = new File(savePath);
            File parentDir = file.getParentFile();
            if (!parentDir.exists()) {
                parentDir.mkdirs();
            }
            ImageIO.write(image, "png", file);

            return savePath;

        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public static String generateStationRainChart(List<Map<String, Object>> rainData, String stationName, String saveDir,
            String stime, String etime) {
        Map<String, Double> hourlyMap = new LinkedHashMap<>();
        for (Map<String, Object> record : rainData) {
            String tm = record.get("tm") != null ? record.get("tm").toString() : "";
            double drp = record.get("drp") != null ? ((Number) record.get("drp")).doubleValue() : 0;

            if (tm.length() >= 13) {
                String hour = tm.substring(0, 13);
                hourlyMap.merge(hour, drp, Double::sum);
            }
        }

        List<Map<String, Object>> hourlyData = new ArrayList<>();
        for (Map.Entry<String, Double> entry : hourlyMap.entrySet()) {
            Map<String, Object> item = new HashMap<>();
            item.put("tm", entry.getKey() + ":00");
            item.put("drp", entry.getValue());
            hourlyData.add(item);
        }

        hourlyData.sort(Comparator.comparing(m -> m.get("tm").toString()));

        String fileName = stationName.replaceAll("[^\\u4e00-\\u9fa5a-zA-Z0-9]", "_") + "_" + System.currentTimeMillis() + ".png";
        String savePath = saveDir + File.separator + fileName;

        return generateStationRainBarChart(hourlyData, stationName, stime, etime, savePath);
    }

    /**
     * 生成单站降雨柱状图（只有柱子，无累计线）
     */
     public static String generateStationRainBarChart(List<Map<String, Object>> hourlyData, String stationName,
                                                 String stime, String etime, String savePath) {
        try {
            // 1. 全局主题设置：统一使用宋体，防止乱码
            StandardChartTheme theme = new StandardChartTheme("CN");
            theme.setExtraLargeFont(new Font("宋体", Font.BOLD, 16)); // 标题字体
            theme.setLargeFont(new Font("宋体", Font.BOLD, 14));     // 图例字体
            theme.setRegularFont(new Font("宋体", Font.PLAIN, 12));   // 其他字体
            ChartFactory.setChartTheme(theme);

            // 2. 准备数据
            int n = hourlyData.size();
            String[] timeLabels = new String[n];
            double[] rainValues = new double[n];

            // 自适应X轴标签抽稀：数据点较多时按间隔显示标签，避免标签密集重叠看不清
            final int labelInterval = (n > 24) ? (int) Math.ceil(n / 18.0) : 1;
            // 记录上一个已显示标签的日期，用于跨天时显示日期
            String lastShownDay = null;

            for (int i = 0; i < n; i++) {
                Map<String, Object> record = hourlyData.get(i);
                double drp = record.get("drp") != null ? ((Number) record.get("drp")).doubleValue() : 0;
                rainValues[i] = drp;

                if (i % labelInterval != 0) {
                    timeLabels[i] = ""; // 抽掉的位置显示空标签
                    continue;
                }
                String tm = record.get("tm") != null ? record.get("tm").toString() : "";
                String day = tm.substring(8, 10);
                String hour = tm.substring(11, 13);
                if (i == 0 || !day.equals(lastShownDay)) {
                    // 首点或跨天：显示日期+小时
                    timeLabels[i] = day + "日\n" + hour + "时";
                    lastShownDay = day;
                } else {
                    // 同一天内只显示小时数字
                    timeLabels[i] = hour;
                }
            }

            // 峰值所在的柱子始终标注数值，避免抽稀后最大雨量小时看不到数字
            final int maxIndex;
            int tmpMax = 0;
            for (int i = 1; i < n; i++) {
                if (rainValues[i] > rainValues[tmpMax]) tmpMax = i;
            }
            maxIndex = tmpMax;

            // 3. 创建数据集（用 CategoryLabelKey 保证 columnKey 唯一，同时控制坐标轴显示文本）
            DefaultCategoryDataset dataset = new DefaultCategoryDataset();
            for (int i = 0; i < n; i++) {
                dataset.addValue(rainValues[i], "", new CategoryLabelKey(timeLabels[i], i));
            }

            // 4. 构建标题
            String titleStime = formatTitleTime(stime);
            String titleEtime = formatTitleTime(etime);
            String title = stationName + "\n" + "开始时间：" + titleStime + "-结束时间：" + titleEtime;

            // 5. 创建图表（关闭图例）
            JFreeChart chart = ChartFactory.createBarChart(
                    title,
                    "",
                    "",
                    dataset,
                    PlotOrientation.VERTICAL,
                    false,
                    true,
                    false
            );

            // 6. 设置标题样式
            chart.getTitle().setFont(new Font("宋体", Font.BOLD, 16));
            chart.getTitle().setPaint(Color.BLACK);

            CategoryPlot plot = chart.getCategoryPlot();

            // 7. 背景设置
            plot.setBackgroundPaint(Color.WHITE);
            plot.setOutlineVisible(false);

            // 8. 柱子渲染器设置
            BarRenderer renderer = (BarRenderer) plot.getRenderer();
            renderer.setSeriesPaint(0, new Color(34, 145, 34));
            renderer.setDrawBarOutline(false);
            renderer.setShadowVisible(false);
            renderer.setBarPainter(new StandardBarPainter());
            renderer.setDefaultItemLabelsVisible(true);
            renderer.setDefaultItemLabelGenerator(new StandardCategoryItemLabelGenerator("{2}", new DecimalFormat("0.0")) {
                @Override
                public String generateLabel(CategoryDataset dataset, int row, int column) {
                    Number v = dataset.getValue(row, column);
                    if (v != null && v.doubleValue() <= 0) return "";
                    // 与X轴抽稀保持一致：密集时仅显示部分柱子数值，避免数字重叠；峰值始终标注
                    if (column % labelInterval != 0 && column != maxIndex) return "";
                    return super.generateLabel(dataset, row, column);
                }
            });
            renderer.setDefaultItemLabelPaint(Color.BLACK);
            renderer.setDefaultItemLabelFont(new Font("宋体", Font.PLAIN, 14));
            renderer.setDefaultPositiveItemLabelPosition(new ItemLabelPosition(ItemLabelAnchor.OUTSIDE12, TextAnchor.BOTTOM_CENTER));

            // 9. Y 轴设置
            NumberAxis yAxis = (NumberAxis) plot.getRangeAxis();
            yAxis.setLabel("降雨量(mm)");
            yAxis.setLabelFont(new Font("宋体", Font.PLAIN, 14));
            yAxis.setTickLabelFont(new Font("宋体", Font.PLAIN, 14));
            yAxis.setTickMarkPaint(Color.BLACK);
            yAxis.setAxisLinePaint(Color.BLACK);
            yAxis.setStandardTickUnits(NumberAxis.createIntegerTickUnits());

            double maxVal = Arrays.stream(rainValues).max().orElse(10.0);
            double upperMargin = maxVal * 0.2;
            if (upperMargin < 2) upperMargin = 2;
            yAxis.setRange(0, maxVal + upperMargin);

            // 10. 网格线设置
            plot.setRangeGridlinesVisible(true);
            plot.setRangeGridlinePaint(new Color(200, 200, 200));
            plot.setRangeGridlineStroke(new BasicStroke(1.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                    1.0f, new float[]{2.0f, 4.0f}, 0.0f));

            // 11. X 轴设置
            CategoryAxis xAxis = plot.getDomainAxis();
            xAxis.setLabelFont(new Font("宋体", Font.PLAIN, 14));
            xAxis.setTickLabelFont(new Font("宋体", Font.PLAIN, 14));
            xAxis.setAxisLinePaint(Color.BLACK);
            xAxis.setTickMarkPaint(Color.BLACK);
            xAxis.setCategoryLabelPositions(CategoryLabelPositions.STANDARD);
            xAxis.setMaximumCategoryLabelLines(2);
            xAxis.setMaximumCategoryLabelWidthRatio(Math.max(3.0f, n * 0.06f)); // 按数据量放宽标签宽度限制，避免日期标签被截断成省略号
            xAxis.setLowerMargin(0.04);
            xAxis.setUpperMargin(0.02);

            // 13. 整体背景（图表边框区域）
            chart.setBackgroundPaint(Color.WHITE); // 纯白背景

            // 12. 保存文件
            BufferedImage image = chart.createBufferedImage(900, 500);
            File file = new File(savePath);
            File parentDir = file.getParentFile();
            if (!parentDir.exists()) {
                parentDir.mkdirs();
            }
            ImageIO.write(image, "png", file);

            return savePath;

        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * 分类轴标签键：类别数据集要求 columnKey 唯一，但坐标轴显示的是 columnKey.toString()。
     * 用它代替"用空格/零宽字符凑长度"的老做法——空文本标签不会显示，也不会被截断成省略号"…"。
     */
    private static final class CategoryLabelKey implements Comparable<CategoryLabelKey> {
        private final String text;
        private final int index;

        private CategoryLabelKey(String text, int index) {
            this.text = text == null ? "" : text;
            this.index = index;
        }

        @Override
        public String toString() {
            return text;
        }

        @Override
        public int compareTo(CategoryLabelKey o) {
            return Integer.compare(this.index, o.index);
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof CategoryLabelKey)) return false;
            return this.index == ((CategoryLabelKey) o).index;
        }

        @Override
        public int hashCode() {
            return index;
        }
    }

    // 辅助方法：格式化时间标题
    private static String formatTitleTime(String timeStr) {
        // if (timeStr == null || timeStr.length() < 16) return "";
        // String month = timeStr.substring(5, 7);
        // String day = timeStr.substring(8, 10);
        // String hour = timeStr.substring(11, 13);
        // return month + "月" + day + "日" + hour + "时";

        String startFmt = timeStr.length() >= 16 ? timeStr.substring(0, 4) + "/" + timeStr.substring(5, 7) + "/" + timeStr.substring(8, 10) + " " + timeStr.substring(11, 16) : timeStr;
        return startFmt;
    }
    /**
     * 生成雨量等级饼图
     * @param rainLevels 雨量等级统计 Map<等级名称, 数量>
     * @param saveDir 保存目录
     * @return 图片路径
     */
    public static String generateRainLevelPieChart(Map<String, Integer> rainLevels, String saveDir, int totalStations) {
        try {
            StandardChartTheme theme = new StandardChartTheme("CN");
            theme.setLargeFont(new Font("宋体", Font.BOLD, 14));
            theme.setRegularFont(new Font("宋体", Font.PLAIN, 12));
            theme.setExtraLargeFont(new Font("宋体", Font.BOLD, 16));
            ChartFactory.setChartTheme(theme);

            DefaultPieDataset dataset = new DefaultPieDataset();
            // 只加入有数据的等级
            for (Map.Entry<String, Integer> entry : rainLevels.entrySet()) {
                if (entry.getValue() > 0) {
                    dataset.setValue(entry.getKey(), entry.getValue());
                }
            }

            JFreeChart chart = ChartFactory.createPieChart(
                    "雨量等级分布",
                    dataset,
                    true,
                    true,
                    false
            );

            final int total = totalStations > 0 ? totalStations : 1;
            PiePlot plot = (PiePlot) chart.getPlot();
            // 1. 设置 Plot 区域背景为白色（修复灰色背景的关键）
            plot.setBackgroundPaint(Color.WHITE);
            plot.setOutlineVisible(false);
            // 自定义标签生成器：百分比统一用 totalStations 做分母
            plot.setLabelGenerator(new org.jfree.chart.labels.PieSectionLabelGenerator() {
                public String generateSectionLabel(org.jfree.data.general.PieDataset dataset,
                        Comparable key) {
                    Number value = dataset.getValue(key);
                    if (value == null) value = 0;
                    int v = value.intValue();
                    double pct = v * 100.0 / total;
                    return key + "(" + v + ") " + String.format("%.2f%%", pct);
                }
                public java.text.AttributedString generateAttributedSectionLabel(
                        org.jfree.data.general.PieDataset dataset, Comparable key) {
                    return null;
                }
            });

            // 设置饼图颜色
            Color[] colors = {
                    new Color(166,242,142),   // 小雨
                    new Color(0,123,0),       // 中雨
                    new Color(61,188,249),    // 大雨
                    new Color(0,0,249),       // 暴雨
                    new Color(251,61,250),    // 大暴雨
                    new Color(123,0,0)        // 特大暴雨
            };

            int i = 0;
            for (Map.Entry<String, Integer> entry : rainLevels.entrySet()) {
                if (entry.getValue() > 0 && i < colors.length) {
                    plot.setSectionPaint(entry.getKey(), colors[i++]);
                }
            }

            // 设置背景白色
            chart.setBackgroundPaint(Color.WHITE);

            // 扇区标签和图例字号
            plot.setLabelFont(new Font("宋体", Font.PLAIN, 14));
            if (chart.getLegend() != null) {
                chart.getLegend().setItemFont(new Font("宋体", Font.PLAIN, 14));
            }

            BufferedImage image = chart.createBufferedImage(800, 500);
            String fileName = "rain_level_pie_" + System.currentTimeMillis() + ".png";
            File file = new File(saveDir + File.separator + fileName);
            ImageIO.write(image, "png", file);

            return file.getAbsolutePath();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * 生成各区面雨量对照柱状图
     * @param areaRainMap 分区雨量 Map<分区名称, 面雨量>
     * @param saveDir 保存目录
     * @return 图片路径
     */
    public static String generateAreaRainBarChart(Map<String, Double> areaRainMap, String saveDir,String AvgDrp) {
        try {
            areaRainMap.put("全市", Double.parseDouble(AvgDrp));
            // 1. 全局主题设置：统一使用宋体
            StandardChartTheme theme = new StandardChartTheme("CN");
            theme.setExtraLargeFont(new Font("宋体", Font.BOLD, 16)); // 主标题
            theme.setLargeFont(new Font("宋体", Font.BOLD, 14));     // 图例
            theme.setRegularFont(new Font("宋体", Font.PLAIN, 12));   // 坐标轴标签
            ChartFactory.setChartTheme(theme);

            // 2. 创建数据集：全市在第一个，其余按雨量从高到低排列
            DefaultCategoryDataset dataset = new DefaultCategoryDataset();

            // 全市始终排第一个
            if (areaRainMap.containsKey("全市")) {
                dataset.addValue(areaRainMap.get("全市"), "雨量(mm)", "全市");
            }

            // 其他区域按雨量值降序排列
            areaRainMap.entrySet().stream()
                    .filter(entry -> !"全市".equals(entry.getKey()))
                    .sorted(Map.Entry.<String, Double>comparingByValue().reversed())
                    .forEach(entry -> {
                        String label = entry.getKey();
                        if ("中心城区".equals(label)) label = "中心\n城区";
                        dataset.addValue(entry.getValue(), "雨量(mm)", label);
                    });

            // 3. 创建图表
            JFreeChart chart = ChartFactory.createBarChart(
                    "各区面雨量对照图", // 标题
                    "",             // X轴标签（空）
                    "雨量(mm)",      // Y轴标签
                    dataset,
                    PlotOrientation.VERTICAL,
                    false, // 是否显示图例（截图无图例）
                    true,  // 是否生成工具提示
                    false
            );

            CategoryPlot plot = chart.getCategoryPlot();

            // 4. 设置背景与边框
            chart.setBackgroundPaint(Color.WHITE); // 整体背景：纯白
            plot.setBackgroundPaint(Color.WHITE);                // 绘图区背景：纯白
            plot.setOutlinePaint(Color.BLACK);                   // 绘图区边框：黑色
            plot.setOutlineVisible(true);                        // 显示边框

            // 5. 设置网格线（关键：水平虚线）
            plot.setRangeGridlinesVisible(true);
            plot.setRangeGridlinePaint(new Color(192, 192, 192)); // 浅灰色
            plot.setRangeGridlineStroke(new BasicStroke(
                    1.0f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER,
                    10.0f, new float[]{4.0f, 4.0f}, 0.0f
            )); // 虚线样式
            plot.setDomainGridlinesVisible(false); // 隐藏垂直网格线

            // 6. 设置柱子渲染器
            BarRenderer renderer = new BarRenderer() {
                @Override
                public Paint getItemPaint(int row, int column) {
                    return new Color(79, 129, 189); // #4F81BD 纯蓝色，无渐变
                }
            };
            renderer.setDrawBarOutline(false); // 不绘制柱子边框
            renderer.setShadowVisible(false);  // 关闭阴影
            renderer.setBarPainter(new StandardBarPainter()); // 消除渐变效果
            renderer.setDefaultItemLabelFont(new Font("宋体", Font.PLAIN, 14));

            // 7. 设置数值标签（在柱子正上方）
            renderer.setDefaultItemLabelsVisible(true);
            renderer.setDefaultItemLabelGenerator(new StandardCategoryItemLabelGenerator("{2}", new DecimalFormat("0.0")));
            renderer.setDefaultItemLabelPaint(Color.BLACK);
            // OUTSIDE12 + CENTER 确保标签在柱子正上方居中
            renderer.setDefaultPositiveItemLabelPosition(new ItemLabelPosition(ItemLabelAnchor.OUTSIDE12, TextAnchor.BOTTOM_CENTER));
            plot.setRenderer(renderer);

            // 8. Y轴设置
            NumberAxis rangeAxis = (NumberAxis) plot.getRangeAxis();
            rangeAxis.setStandardTickUnits(NumberAxis.createIntegerTickUnits()); // 自动整数刻度
            rangeAxis.setTickMarkPaint(Color.BLACK); // 刻度线黑色
            rangeAxis.setAxisLinePaint(Color.BLACK); // 轴线黑色
            rangeAxis.setLowerBound(0); // 从0开始
            rangeAxis.setLabelFont(new Font("宋体", Font.PLAIN, 14));
            rangeAxis.setTickLabelFont(new Font("宋体", Font.PLAIN, 14));

            // 动态调整Y轴最大值
            if (!areaRainMap.isEmpty()) {
                double maxVal = areaRainMap.values().stream().mapToDouble(Double::doubleValue).max().orElse(0);
                double upperBound = Math.ceil(maxVal / 10.0) * 10; // 向上取整到10的倍数
                if (upperBound < 10) upperBound = 10;
                rangeAxis.setUpperBound(upperBound * 1.15); // 留出顶部空间给标签
            }

            // 9. X轴设置（关键：水平显示）
            CategoryAxis domainAxis = plot.getDomainAxis();
            domainAxis.setAxisLinePaint(Color.BLACK); // 轴线黑色
            domainAxis.setTickMarkPaint(Color.BLACK); // 刻度线黑色
            domainAxis.setCategoryLabelPositions(CategoryLabelPositions.STANDARD);
            domainAxis.setMaximumCategoryLabelLines(2);
            domainAxis.setTickLabelFont(new Font("宋体", Font.PLAIN, 14));

            // 10. 保存图片
            BufferedImage image = chart.createBufferedImage(900, 500);
            String fileName = "area_rain_bar_" + System.currentTimeMillis() + ".png";
            File file = new File(saveDir, fileName);
            if (!file.getParentFile().exists()) {
                file.getParentFile().mkdirs();
            }
            ImageIO.write(image, "png", file);

            return file.getAbsolutePath();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * 生成「雨量与多年同期对比图」：分类为 6月/7月/8月/9月/汛期，两组柱子（当年 / 常年均值）。
     *
     * @param currentMap   当年值，key 为 "6月"/"7月"/"8月"/"9月"/"汛期"
     * @param changNianMap 常年均值，key 同上（缺省则该柱为 0）
     * @param seriesName   当年系列名，一般传 "2026年"
     * @param saveDir      保存目录
     * @return 图片绝对路径
     */
    public static String generateRainCompareChart(Map<String, Double> currentMap,
            Map<String, Double> changNianMap, String seriesName, String saveDir) {
        try {
            StandardChartTheme theme = new StandardChartTheme("CN");
            theme.setExtraLargeFont(new Font("宋体", Font.BOLD, 16));
            theme.setLargeFont(new Font("宋体", Font.BOLD, 13));
            theme.setRegularFont(new Font("宋体", Font.PLAIN, 13));
            ChartFactory.setChartTheme(theme);

            String[] cats = { "6月", "7月", "8月", "9月", "汛期" };
            DefaultCategoryDataset dataset = new DefaultCategoryDataset();
            for (String c : cats) {
                dataset.addValue(valOrZero(currentMap, c), seriesName, c);
            }
            for (String c : cats) {
                dataset.addValue(valOrZero(changNianMap, c), "常年均值", c);
            }

            JFreeChart chart = ChartFactory.createBarChart(
                    "", "", "雨量/mm", dataset,
                    PlotOrientation.VERTICAL, true, false, false);

            CategoryPlot plot = chart.getCategoryPlot();
            chart.setBackgroundPaint(Color.WHITE);
            plot.setBackgroundPaint(Color.WHITE);
            plot.setOutlineVisible(false);
            plot.setRangeGridlinesVisible(true);
            plot.setRangeGridlinePaint(new Color(192, 192, 192));
            plot.setDomainGridlinesVisible(false);

            BarRenderer renderer = (BarRenderer) plot.getRenderer();
            renderer.setSeriesPaint(0, new Color(0x44, 0x72, 0xC4)); // 当年：蓝
            renderer.setSeriesPaint(1, new Color(0xED, 0x7D, 0x31)); // 常年：橙
            renderer.setDrawBarOutline(false);
            renderer.setShadowVisible(false);
            renderer.setBarPainter(new StandardBarPainter());
            renderer.setDefaultItemLabelsVisible(false);
            renderer.setMaximumBarWidth(0.16);

            NumberAxis rangeAxis = (NumberAxis) plot.getRangeAxis();
            rangeAxis.setLowerBound(0);
            rangeAxis.setTickLabelFont(new Font("宋体", Font.PLAIN, 14));
            rangeAxis.setLabelFont(new Font("宋体", Font.PLAIN, 14));
            rangeAxis.setLabelAngle(0);
            double maxVal = 0;
            for (int r = 0; r < dataset.getRowCount(); r++) {
                for (int c = 0; c < dataset.getColumnCount(); c++) {
                    Number n = dataset.getValue(r, c);
                    if (n != null) {
                        maxVal = Math.max(maxVal, n.doubleValue());
                    }
                }
            }
            double step = maxVal > 400 ? 200.0 : 100.0;
            rangeAxis.setTickUnit(new NumberTickUnit(step));
            rangeAxis.setNumberFormatOverride(new java.text.DecimalFormat("0")); // 1000 不显示成千分位
            rangeAxis.setUpperBound(maxVal <= 0 ? 100.0 : Math.ceil(maxVal / step) * step);

            CategoryAxis domainAxis = plot.getDomainAxis();
            domainAxis.setCategoryLabelPositions(CategoryLabelPositions.STANDARD);
            domainAxis.setTickLabelFont(new Font("宋体", Font.PLAIN, 14));
            domainAxis.setAxisLinePaint(Color.BLACK);
            domainAxis.setTickMarkPaint(Color.BLACK);

            BufferedImage image = chart.createBufferedImage(1000, 520);
            String fileName = "season_rain_compare_" + System.currentTimeMillis() + ".png";
            File file = new File(saveDir, fileName);
            if (!file.getParentFile().exists()) {
                file.getParentFile().mkdirs();
            }
            ImageIO.write(image, "png", file);
            return file.getAbsolutePath();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * 汛期流量对比图（图3-1）：8 个代表站 × 6/7/8/9 月及汛期，分组柱状图。
     *
     * @param stationMonthMap 站名 -> ("6月"/"7月"/"8月"/"9月"/"汛期" -> 平均流量)
     */
    public static String generateFlowCompareChart(Map<String, Map<String, Double>> stationMonthMap,
            String saveDir) {
        try {
            if (stationMonthMap == null || stationMonthMap.isEmpty()) {
                return null;
            }
            StandardChartTheme theme = new StandardChartTheme("CN");
            theme.setExtraLargeFont(new Font("宋体", Font.BOLD, 16));
            theme.setLargeFont(new Font("宋体", Font.BOLD, 13));
            theme.setRegularFont(new Font("宋体", Font.PLAIN, 13));
            ChartFactory.setChartTheme(theme);

            String[] cats = { "6月", "7月", "8月", "9月", "汛期" };
            DefaultCategoryDataset dataset = new DefaultCategoryDataset();
            for (Map.Entry<String, Map<String, Double>> e : stationMonthMap.entrySet()) {
                for (String c : cats) {
                    dataset.addValue(valOrZero(e.getValue(), c), e.getKey(), c);
                }
            }

            JFreeChart chart = ChartFactory.createBarChart(
                    "", "", "流量(m³/s)", dataset,
                    PlotOrientation.VERTICAL, true, false, false);

            CategoryPlot plot = chart.getCategoryPlot();
            chart.setBackgroundPaint(Color.WHITE);
            plot.setBackgroundPaint(Color.WHITE);
            plot.setOutlineVisible(false);
            plot.setRangeGridlinesVisible(true);
            plot.setRangeGridlinePaint(new Color(192, 192, 192));
            plot.setDomainGridlinesVisible(false);

            // 与客户成品一致的 8 色柱
            Color[] colors = {
                    new Color(0x44, 0x72, 0xC4), new Color(0xC0, 0x50, 0x4D),
                    new Color(0x9B, 0xBB, 0x59), new Color(0x80, 0x64, 0xA2),
                    new Color(0x4B, 0xAC, 0xC6), new Color(0xF7, 0x96, 0x46),
                    new Color(0x1F, 0x49, 0x7D), new Color(0x77, 0x2C, 0x2A) };
            BarRenderer renderer = (BarRenderer) plot.getRenderer();
            for (int i = 0; i < dataset.getRowCount(); i++) {
                renderer.setSeriesPaint(i, colors[i % colors.length]);
            }
            renderer.setDrawBarOutline(false);
            renderer.setShadowVisible(false);
            renderer.setBarPainter(new StandardBarPainter());
            renderer.setDefaultItemLabelsVisible(false);
            renderer.setMaximumBarWidth(0.09);

            NumberAxis rangeAxis = (NumberAxis) plot.getRangeAxis();
            rangeAxis.setLowerBound(0);
            rangeAxis.setTickLabelFont(new Font("宋体", Font.PLAIN, 14));
            rangeAxis.setLabelFont(new Font("宋体", Font.PLAIN, 14));
            double maxVal = 0;
            for (int r = 0; r < dataset.getRowCount(); r++) {
                for (int c = 0; c < dataset.getColumnCount(); c++) {
                    Number n = dataset.getValue(r, c);
                    if (n != null) {
                        maxVal = Math.max(maxVal, n.doubleValue());
                    }
                }
            }
            double step = 100.0;
            rangeAxis.setTickUnit(new NumberTickUnit(step));
            rangeAxis.setNumberFormatOverride(new java.text.DecimalFormat("0"));
            rangeAxis.setUpperBound(maxVal <= 0 ? 100.0 : Math.ceil(maxVal / step) * step);

            CategoryAxis domainAxis = plot.getDomainAxis();
            domainAxis.setCategoryLabelPositions(CategoryLabelPositions.STANDARD);
            domainAxis.setTickLabelFont(new Font("宋体", Font.PLAIN, 14));
            domainAxis.setAxisLinePaint(Color.BLACK);
            domainAxis.setTickMarkPaint(Color.BLACK);

            BufferedImage image = chart.createBufferedImage(1100, 560);
            String fileName = "season_flow_compare_" + System.currentTimeMillis() + ".png";
            File file = new File(saveDir, fileName);
            if (!file.getParentFile().exists()) {
                file.getParentFile().mkdirs();
            }
            ImageIO.write(image, "png", file);
            return file.getAbsolutePath();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    private static double valOrZero(Map<String, Double> map, String key) {
        if (map == null) {
            return 0.0;
        }
        Double v = map.get(key);
        return v != null ? v : 0.0;
    }

    /**
     * 生成水位过程折线图
     * @param waterDataList 水位数据列表
     * @param stationName 站名
     * @param stime 开始时间
     * @param etime 结束时间
     * @param wrz 警戒水位
     * @param saveDir 保存目录
     * @return 图片路径
     */
    public static String generateWaterLevelChart(List<Map<String, Object>> waterDataList, String stationName,
                                             String stime, String etime, Double wrz, String saveDir) {
        try {
            if (waterDataList == null || waterDataList.isEmpty()) {
                return null;
            }

            // 1. 设置中文字体主题
            StandardChartTheme theme = new StandardChartTheme("CN");
            theme.setLargeFont(new Font("宋体", Font.BOLD, 14));
            theme.setRegularFont(new Font("宋体", Font.PLAIN, 12));
            theme.setExtraLargeFont(new Font("宋体", Font.BOLD, 16));
            ChartFactory.setChartTheme(theme);

            // 2. 准备时间序列数据集
            TimeSeries waterSeries = new TimeSeries("水位(m)");

            // 用于解析时间的格式，根据你的数据库字段调整，这里假设是 yyyy-MM-dd HH:mm:ss
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

            Date lastDate = null; // 记录最后的时间点，用于标注

            // 记录水位最小/最大值，用于动态设置Y轴范围
            double waterMin = Double.MAX_VALUE;
            double waterMax = Double.MIN_VALUE;

            for (Map<String, Object> record : waterDataList) {
                String tmStr = record.get("tm") != null ? record.get("tm").toString() : "";
                Double upz = record.get("upz") != null ? ((Number) record.get("upz")).doubleValue() : 0;

                if (upz < waterMin) waterMin = upz;
                if (upz > waterMax) waterMax = upz;

                Date date = sdf.parse(tmStr);
                lastDate = date; // 更新最后时间

                // 使用 Millisecond 包装日期（也可以根据精度用 Minute.class）
                waterSeries.add(new Millisecond(date), upz);
            }

            TimeSeriesCollection dataset = new TimeSeriesCollection();
            dataset.addSeries(waterSeries);

            // 警戒水位序列（仅在有值时添加）
            TimeSeries warnSeries = null;
            if (wrz != null) {
                warnSeries = new TimeSeries("警戒水位");
                for (Map<String, Object> record : waterDataList) {
                    String tmStr = record.get("tm") != null ? record.get("tm").toString() : "";
                    if (!tmStr.isEmpty()) {
                        Date date = sdf.parse(tmStr);
                        warnSeries.add(new Millisecond(date), wrz);
                    }
                }
                dataset.addSeries(warnSeries);
            }

            // 3. 创建时间序列图表
            JFreeChart chart = ChartFactory.createTimeSeriesChart(
                    "", "", "水位(m)", dataset, true, true, false);
            chart.addSubtitle(new TextTitle(stime + " ~ " + etime, new Font("宋体", Font.PLAIN, 14)));

            // 4. 获取 XYPlot 进行高级设置
            XYPlot plot = chart.getXYPlot();
            plot.setBackgroundPaint(Color.WHITE);

            // 水平虚线网格
            plot.setRangeGridlinesVisible(true);
            plot.setRangeGridlinePaint(new Color(200, 200, 200));
            plot.setRangeGridlineStroke(new BasicStroke(1.0f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER,
                    10.0f, new float[]{5.0f, 5.0f}, 0.0f));

            // 获取已有渲染器并设置线条样式
            XYLineAndShapeRenderer renderer = (XYLineAndShapeRenderer) plot.getRenderer();

            // 水位线：蓝色，实线，宽度2
            renderer.setSeriesPaint(0, new Color(0, 0, 255));
            renderer.setSeriesStroke(0, new BasicStroke(2.0f));
            renderer.setSeriesShapesVisible(0, false); // 不显示数据点圆点

            // 警戒水位：橙色，虚线
            if (wrz != null) {
                renderer.setSeriesPaint(1, new Color(251, 90, 16));
                renderer.setSeriesStroke(1, new BasicStroke(2.0f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10.0f, new float[]{10.0f, 6.0f}, 0.0f));
                renderer.setSeriesShapesVisible(1, false);
            }

            // 图例字号
            if (chart.getLegend() != null) {
                chart.getLegend().setItemFont(new Font("宋体", Font.PLAIN, 14));
            }

            // 5. Y轴设置：根据实际数据动态计算范围
            NumberAxis yAxis = (NumberAxis) plot.getRangeAxis();
            yAxis.setTickUnit(new NumberTickUnit(0.5));
            // 纳入警戒水位范围
            if (wrz != null) {
                waterMin = Math.min(waterMin, wrz);
                waterMax = Math.max(waterMax, wrz);
            }
            // 下界向下取整到0.5，上界向上取整到1.0（间距不足0.5则再加1.0）
            double yLower = Math.floor(waterMin / 0.5) * 0.5;
            double yUpper = Math.ceil(waterMax / 1.0) * 1.0;
            if (yUpper - waterMax < 0.5) yUpper += 1.0;
            yAxis.setRange(yLower, yUpper);
            yAxis.setLabelFont(new Font("宋体", Font.PLAIN, 14));
            yAxis.setTickLabelFont(new Font("宋体", Font.PLAIN, 14));

            // 6. X轴设置（解决密集问题的核心代码）
            DateAxis xAxis = (DateAxis) plot.getDomainAxis();

            // --- 核心设置开始 ---
            // 设置每隔 4 小时显示一个标签
            xAxis.setTickUnit(new DateTickUnit(DateTickUnitType.HOUR, 4, new SimpleDateFormat("HH:mm")));

            // 强制显示这个间隔，不自动缩放
            xAxis.setAutoTickUnitSelection(false);

            // 设置日期格式（如果标签显示日期的话）
            xAxis.setDateFormatOverride(new SimpleDateFormat("dd HH:mm"));
            xAxis.setTickLabelFont(new Font("宋体", Font.PLAIN, 14));
            // --- 核心设置结束 ---

            // 7. 添加文字标注（改为 XYTextAnnotation）
            if (lastDate != null) {
                long timeMillis = lastDate.getTime();
                // X坐标稍微往右偏移一点，防止贴边
                long xOffset = 3600 * 1000 * 2; // 偏移2小时

                if (wrz != null) {
                    XYTextAnnotation ann = new XYTextAnnotation("警戒水位", timeMillis + xOffset, wrz);
                    ann.setFont(new Font("宋体", Font.PLAIN, 14));
                    ann.setPaint(new Color(251, 90, 16));
                    ann.setTextAnchor(TextAnchor.CENTER_LEFT);
                    plot.addAnnotation(ann);
                }
            }

            // 8. 保存图片
            BufferedImage image = chart.createBufferedImage(900, 500);
            String fileName = "water_level_" + System.currentTimeMillis() + ".png";
            File file = new File(saveDir, fileName);
            if (!file.getParentFile().exists()) {
                file.getParentFile().mkdirs();
            }
            ImageIO.write(image, "png", file);

            return file.getAbsolutePath();

        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * 生成多站水位过程线图（7站合一）
     */
    public static String generateMultiWaterLevelChart(Map<String, List<Map<String, Object>>> stationDataMap,
            String stime, String etime, String saveDir) {
        try {
            StandardChartTheme theme = new StandardChartTheme("CN");
            theme.setLargeFont(new Font("宋体", Font.BOLD, 14));
            theme.setRegularFont(new Font("宋体", Font.PLAIN, 12));
            ChartFactory.setChartTheme(theme);

            TimeSeriesCollection dataset = new TimeSeriesCollection();
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

            for (Map.Entry<String, List<Map<String, Object>>> entry : stationDataMap.entrySet()) {
                TimeSeries series = new TimeSeries(entry.getKey());
                for (Map<String, Object> record : entry.getValue()) {
                    String tmStr = record.get("tm") != null ? record.get("tm").toString() : "";
                    Double upz = record.get("upz") != null ? ((Number) record.get("upz")).doubleValue() : 0;
                    if (!tmStr.isEmpty()) {
                        series.add(new Millisecond(sdf.parse(tmStr)), upz);
                    }
                }
                dataset.addSeries(series);
            }

            JFreeChart chart = ChartFactory.createTimeSeriesChart(
                    "", "", "水位(m)", dataset, true, true, false);
            chart.addSubtitle(new TextTitle(stime + " ~ " + etime, new Font("宋体", Font.PLAIN, 12)));

            XYPlot plot = chart.getXYPlot();
            plot.setBackgroundPaint(Color.WHITE);
            plot.setRangeGridlinePaint(Color.LIGHT_GRAY);
            plot.setDomainGridlinePaint(Color.LIGHT_GRAY);
            // 折线加粗
            for (int i = 0; i < dataset.getSeriesCount(); i++) {
                plot.getRenderer().setSeriesStroke(i, new java.awt.BasicStroke(2.0f));
            }
            // 坐标轴字加大2号
            DateAxis xAxis = (DateAxis) plot.getDomainAxis();
            xAxis.setDateFormatOverride(new SimpleDateFormat("dd HH:mm"));
            xAxis.setTickLabelFont(new Font("宋体", Font.PLAIN, 16));
            plot.getRangeAxis().setTickLabelFont(new Font("宋体", Font.PLAIN, 16));
            chart.getLegend().setItemFont(new Font("宋体", Font.PLAIN, 15));

            BufferedImage image = chart.createBufferedImage(900, 500);
            String fileName = "water_multi_" + System.currentTimeMillis() + ".png";
            File file = new File(saveDir, fileName);
            if (!file.getParentFile().exists()) file.getParentFile().mkdirs();
            ImageIO.write(image, "png", file);
            return file.getAbsolutePath();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * 生成日平均雨量柱状图（图1）
     * @param dayAvgMap 日期 -> 日面雨量 Map<yyyy-MM-dd, 面雨量>，按日期升序
     * @param saveDir   保存目录
     * @return 图片路径
     */
    public static String generateDailyRainBarChart(Map<String, Double> dayAvgMap, String saveDir) {
        try {
            StandardChartTheme theme = new StandardChartTheme("CN");
            theme.setExtraLargeFont(new Font("宋体", Font.BOLD, 16));
            theme.setLargeFont(new Font("宋体", Font.BOLD, 14));
            theme.setRegularFont(new Font("宋体", Font.PLAIN, 12));
            ChartFactory.setChartTheme(theme);

            // 构建数据集，X轴标签用"M月d日"，每隔5天显示一个标签（柱子全部显示）
            DefaultCategoryDataset dataset = new DefaultCategoryDataset();
            int idx = 0;
            for (Map.Entry<String, Double> entry : dayAvgMap.entrySet()) {
                String day = entry.getKey();
                String label;
                if (idx % 5 == 0) {
                    if (day != null && day.length() >= 10) {
                        int m = Integer.parseInt(day.substring(5, 7));
                        int d = Integer.parseInt(day.substring(8, 10));
                        label = m + "月" + d + "日";
                    } else {
                        label = day != null ? day : "";
                    }
                } else {
                    // 用不同数量的空格保证 columnKey 唯一，显示为空白（避免空标签导致柱子覆盖）
                    StringBuilder sb = new StringBuilder();
                    for (int i = 0; i <= idx; i++) sb.append(" ");
                    label = sb.toString();
                }
                double v = entry.getValue() != null ? entry.getValue() : 0.0;
                dataset.addValue(v, "日雨量(mm)", label);
                idx++;
            }

            JFreeChart chart = ChartFactory.createBarChart(
                    "", "", "雨量(mm)", dataset,
                    PlotOrientation.VERTICAL, false, true, false);

            CategoryPlot plot = chart.getCategoryPlot();
            chart.setBackgroundPaint(Color.WHITE);
            plot.setBackgroundPaint(Color.WHITE);

            // 柱子渲染
            BarRenderer renderer = (BarRenderer) plot.getRenderer();
            renderer.setSeriesPaint(0, new Color(0, 0, 255));  // #0000FF
            renderer.setDrawBarOutline(false);
            renderer.setShadowVisible(false);
            renderer.setBarPainter(new StandardBarPainter());
            // 每根柱子上标数字
            renderer.setDefaultItemLabelsVisible(true);
            renderer.setDefaultItemLabelGenerator(new StandardCategoryItemLabelGenerator("{2}", new DecimalFormat("0.0")));
            renderer.setDefaultItemLabelFont(new Font("宋体", Font.PLAIN, 13));
            renderer.setDefaultPositiveItemLabelPosition(new ItemLabelPosition(ItemLabelAnchor.OUTSIDE12, TextAnchor.BOTTOM_CENTER));

            // 网格线
            plot.setRangeGridlinesVisible(true);
            plot.setRangeGridlinePaint(new Color(192, 192, 192));
            plot.setDomainGridlinesVisible(false);

            // 轴
            CategoryAxis xAxis = plot.getDomainAxis();
            xAxis.setCategoryLabelPositions(CategoryLabelPositions.STANDARD);
            xAxis.setTickLabelFont(new Font("宋体", Font.PLAIN, 15));
            // 放宽标签宽度限制，避免空格标签和"6月1日"被截断成省略号
            xAxis.setMaximumCategoryLabelWidthRatio(10.0f);
            xAxis.setMaximumCategoryLabelLines(2);
            NumberAxis yAxis = (NumberAxis) plot.getRangeAxis();
            yAxis.setTickLabelFont(new Font("宋体", Font.PLAIN, 15));
            yAxis.setLabelFont(new Font("宋体", Font.PLAIN, 15));

            BufferedImage image = chart.createBufferedImage(1200, 500);
            String fileName = "daily_rain_bar_" + System.currentTimeMillis() + ".png";
            File file = new File(saveDir, fileName);
            if (!file.getParentFile().exists()) file.getParentFile().mkdirs();
            ImageIO.write(image, "png", file);
            return file.getAbsolutePath();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    // ===================== 年报专用图 =====================

    /**
     * 年报 图1-3：逐月降水量与多年同期对比（1~12 月），并在图下带数据表。
     *
     * <p>三个系列：当年降水量（蓝）、常年降水量（红）、距平（%，绿，可为负）。
     * 月份标签放在图下数据表表头，图内 X 轴不显示刻度文字。
     *
     * @param currentMap   月份标签（"1月".."12月"）→ 当年月降水量
     * @param changNianMap 月份标签 → 常年月降水量
     * @param yearLabel    当年系列名（如 "2026年"）
     */
    public static String generateAnnualRainCompareChart(Map<String, Double> currentMap,
            Map<String, Double> changNianMap, String yearLabel, String saveDir) {
        try {
            StandardChartTheme theme = new StandardChartTheme("CN");
            theme.setExtraLargeFont(new Font("宋体", Font.BOLD, 16));
            theme.setLargeFont(new Font("宋体", Font.BOLD, 13));
            theme.setRegularFont(new Font("宋体", Font.PLAIN, 13));
            ChartFactory.setChartTheme(theme);

            String[] cats = new String[12];
            for (int i = 0; i < 12; i++) {
                cats[i] = (i + 1) + "月";
            }
            Color curColor = new Color(0x44, 0x72, 0xC4);
            Color cnColor = new Color(0xC0, 0x00, 0x00);
            Color devColor = new Color(0x70, 0xAD, 0x47);

            DefaultCategoryDataset dataset = new DefaultCategoryDataset();
            Double[] curVals = new Double[12];
            Double[] cnVals = new Double[12];
            Double[] devVals = new Double[12];
            for (int i = 0; i < 12; i++) {
                String c = cats[i];
                Double cur = currentMap == null ? null : currentMap.get(c);
                Double cn = changNianMap == null ? null : changNianMap.get(c);
                curVals[i] = cur;
                cnVals[i] = cn;
                devVals[i] = (cur == null || cn == null || cn == 0) ? null : (cur - cn) / cn * 100;
                dataset.addValue(cur == null ? 0 : cur, yearLabel, c);
                dataset.addValue(cn == null ? 0 : cn, "常年降水量", c);
                dataset.addValue(devVals[i] == null ? 0 : devVals[i], "距平(%)", c);
            }
            JFreeChart chart = ChartFactory.createBarChart(
                    "", "", "降水量(mm)", dataset, PlotOrientation.VERTICAL, false, false, false);
            CategoryPlot plot = chart.getCategoryPlot();
            chart.setBackgroundPaint(Color.WHITE);
            plot.setBackgroundPaint(Color.WHITE);
            plot.setOutlineVisible(false);
            plot.setRangeGridlinesVisible(true);
            plot.setRangeGridlinePaint(new Color(192, 192, 192));
            plot.setDomainGridlinesVisible(false);

            BarRenderer renderer = (BarRenderer) plot.getRenderer();
            renderer.setSeriesPaint(0, curColor);
            renderer.setSeriesPaint(1, cnColor);
            renderer.setSeriesPaint(2, devColor);
            renderer.setDrawBarOutline(false);
            renderer.setShadowVisible(false);
            renderer.setBarPainter(new StandardBarPainter());
            renderer.setMaximumBarWidth(0.06);

            NumberAxis rangeAxis = (NumberAxis) plot.getRangeAxis();
            rangeAxis.setTickLabelFont(new Font("宋体", Font.PLAIN, 14));
            rangeAxis.setLabelFont(new Font("宋体", Font.PLAIN, 14));
            rangeAxis.setNumberFormatOverride(new java.text.DecimalFormat("0"));
            rangeAxis.setAutoRangeIncludesZero(true);

            CategoryAxis domainAxis = plot.getDomainAxis();
            domainAxis.setTickLabelsVisible(false);
            domainAxis.setTickMarksVisible(false);
            domainAxis.setAxisLinePaint(Color.BLACK);

            // 图 + 图下数据表合成一张 PNG
            int chartW = 1000;
            int chartH = 400;
            int rowH = 30;
            int rows = 4; // 表头 + 3 个系列
            int tableH = rowH * rows + 8;
            BufferedImage chartImg = chart.createBufferedImage(chartW, chartH);
            BufferedImage out = new BufferedImage(chartW, chartH + tableH, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = out.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, chartW, chartH + tableH);
            g.drawImage(chartImg, 0, 0, null);
            drawCategoryTable(g, 0, chartH, chartW, cats,
                    new String[] { yearLabel + "年降水量", "常年降水量", "距平(%)" },
                    new Color[] { curColor, cnColor, devColor },
                    new Double[][] { curVals, cnVals, devVals });
            g.dispose();

            String fileName = "annual_rain_compare_" + System.currentTimeMillis() + ".png";
            File file = new File(saveDir, fileName);
            if (!file.getParentFile().exists()) file.getParentFile().mkdirs();
            ImageIO.write(out, "png", file);
            return file.getAbsolutePath();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * 年报 图1-2：各级降水量笼罩面积占比（3D 饼图）。
     *
     * @param bandCounts 区间标签（如 "1400mm-1600mm"）→ 站点数；饼图按总数换算百分比
     */
    public static String generateCoveragePieChart(Map<String, Double> bandCounts, String saveDir) {
        try {
            if (bandCounts == null || bandCounts.isEmpty()) {
                return null;
            }
            StandardChartTheme theme = new StandardChartTheme("CN");
            theme.setExtraLargeFont(new Font("宋体", Font.BOLD, 16));
            theme.setLargeFont(new Font("宋体", Font.BOLD, 14));
            theme.setRegularFont(new Font("宋体", Font.PLAIN, 14));
            ChartFactory.setChartTheme(theme);

            DefaultPieDataset dataset = new DefaultPieDataset();
            for (Map.Entry<String, Double> e : bandCounts.entrySet()) {
                dataset.setValue(e.getKey(), e.getValue());
            }
            JFreeChart chart = ChartFactory.createPieChart3D("", dataset, true, false, false);
            chart.setBackgroundPaint(Color.WHITE);
            PiePlot3D plot = (PiePlot3D) chart.getPlot();
            plot.setBackgroundPaint(Color.WHITE);
            plot.setOutlineVisible(false);
            plot.setDepthFactor(0.30);
            plot.setCircular(true);
            plot.setLabelFont(new Font("宋体", Font.BOLD, 15));
            plot.setLabelBackgroundPaint(null);
            plot.setLabelOutlinePaint(null);
            plot.setLabelShadowPaint(null);
            plot.setLabelGenerator(new PieSectionLabelGenerator() {
                public String generateSectionLabel(PieDataset ds, Comparable key) {
                    double total = 0;
                    for (Object k : ds.getKeys()) {
                        Number v = ds.getValue((Comparable) k);
                        if (v != null) {
                            total += v.doubleValue();
                        }
                    }
                    Number v = ds.getValue(key);
                    if (v == null || total <= 0) {
                        return "";
                    }
                    return String.format("%.1f%%", v.doubleValue() / total * 100);
                }

                public java.text.AttributedString generateAttributedSectionLabel(PieDataset ds, Comparable key) {
                    return null;
                }
            });
            for (Map.Entry<String, Double> e : bandCounts.entrySet()) {
                plot.setSectionPaint(e.getKey(), bandColor(e.getKey()));
            }
            if (chart.getLegend() != null) {
                chart.getLegend().setPosition(RectangleEdge.BOTTOM);
                chart.getLegend().setItemFont(new Font("宋体", Font.PLAIN, 13));
            }
            BufferedImage image = chart.createBufferedImage(900, 520);
            String fileName = "annual_coverage_pie_" + System.currentTimeMillis() + ".png";
            File file = new File(saveDir, fileName);
            if (!file.getParentFile().exists()) {
                file.getParentFile().mkdirs();
            }
            ImageIO.write(image, "png", file);
            return file.getAbsolutePath();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /** 各级雨量区间的饼图配色（与客户样例一致） */
    private static Color bandColor(String label) {
        if (label == null) {
            return new Color(0x99, 0x99, 0x99);
        }
        if (label.contains("1600mm以上")) {
            return new Color(0x80, 0x01, 0x40);
        }
        if (label.contains("1400mm-1600mm")) {
            return new Color(0xFF, 0x00, 0xFF);
        }
        if (label.contains("1200mm-1400mm")) {
            return new Color(0x44, 0x72, 0xC4);
        }
        if (label.contains("1000mm-1200mm")) {
            return new Color(0x00, 0xFF, 0xFF);
        }
        if (label.contains("800mm-1000mm")) {
            return new Color(0x00, 0xA6, 0x00);
        }
        if (label.contains("600mm-800mm")) {
            return new Color(0x62, 0xFF, 0x62);
        }
        return new Color(0xA6, 0xA6, 0xA6);
    }

    /** 在图下方画「月份表头 + 各系列数值」的数据表 */
    private static void drawCategoryTable(Graphics2D g, int x0, int y0, int width,
            String[] cats, String[] rowNames, Color[] rowColors, Double[][] values) {
        int firstW = 130;
        int colW = (width - firstW) / cats.length;
        int rowH = 30;
        int rows = rowNames.length + 1;
        g.setFont(new Font("宋体", Font.PLAIN, 14));

        g.setColor(Color.WHITE);
        g.fillRect(x0, y0, width, rowH * rows);

        // 表头
        g.setColor(new Color(0xF2, 0xF2, 0xF2));
        g.fillRect(x0, y0, width, rowH);
        g.setColor(Color.BLACK);
        drawCentered(g, "时间", x0, y0, firstW, rowH);
        for (int i = 0; i < cats.length; i++) {
            drawCentered(g, cats[i], x0 + firstW + i * colW, y0, colW, rowH);
        }

        // 数据行
        for (int r = 0; r < rowNames.length; r++) {
            int ry = y0 + rowH * (r + 1);
            g.setColor(rowColors[r]);
            g.fillRect(x0, ry, firstW, rowH);
            g.setColor(Color.WHITE);
            drawCentered(g, rowNames[r], x0, ry, firstW, rowH);
            g.setColor(Color.BLACK);
            for (int i = 0; i < cats.length; i++) {
                Double v = values[r][i];
                String txt;
                if (v == null) {
                    txt = "-";
                } else if (r == rowNames.length - 1) {
                    txt = String.format("%.0f", v);
                } else {
                    txt = String.format("%.1f", v);
                }
                drawCentered(g, txt, x0 + firstW + i * colW, ry, colW, rowH);
            }
        }

        // 网格
        g.setColor(new Color(0xD9, 0xD9, 0xD9));
        for (int r = 0; r <= rows; r++) {
            g.drawLine(x0, y0 + r * rowH, x0 + width, y0 + r * rowH);
        }
        for (int c = 0; c <= cats.length + 1; c++) {
            int x = (c == 0) ? x0 : x0 + firstW + (c - 1) * colW;
            g.drawLine(x, y0, x, y0 + rowH * rows);
        }
        g.setColor(Color.GRAY);
        g.drawRect(x0, y0, width, rowH * rows);
    }

    private static void drawCentered(Graphics2D g, String text, int x, int y, int w, int h) {
        FontMetrics fm = g.getFontMetrics();
        int tx = x + (w - fm.stringWidth(text)) / 2;
        int ty = y + (h - fm.getHeight()) / 2 + fm.getAscent();
        g.drawString(text, tx, ty);
    }

    /**
     * 年报 图3-1 / 图3-3：平均流量分组柱状图（4 个时段 × 各站）。
     *
     * @param stationPeriodMap 站名 → （"全年"/"汛前"/"汛期"/"汛后" → 平均流量）
     * @param title            图内标题（如 "2026年平均流量对比图"）
     */
    public static String generatePeriodFlowBarChart(Map<String, Map<String, Double>> stationPeriodMap,
            String title, String saveDir) {
        try {
            if (stationPeriodMap == null || stationPeriodMap.isEmpty()) {
                return null;
            }
            StandardChartTheme theme = new StandardChartTheme("CN");
            theme.setExtraLargeFont(new Font("宋体", Font.BOLD, 16));
            theme.setLargeFont(new Font("宋体", Font.BOLD, 13));
            theme.setRegularFont(new Font("宋体", Font.PLAIN, 13));
            ChartFactory.setChartTheme(theme);

            String[] cats = { "全年", "汛前", "汛期", "汛后" };
            DefaultCategoryDataset dataset = new DefaultCategoryDataset();
            for (Map.Entry<String, Map<String, Double>> e : stationPeriodMap.entrySet()) {
                for (String c : cats) {
                    dataset.addValue(valOrZero(e.getValue(), c), e.getKey(), c);
                }
            }
            JFreeChart chart = ChartFactory.createBarChart(
                    title == null ? "" : title, "", "流量(m³/s)", dataset,
                    PlotOrientation.VERTICAL, true, false, false);
            if (chart.getTitle() != null) {
                chart.getTitle().setFont(new Font("宋体", Font.BOLD, 22));
            }
            CategoryPlot plot = chart.getCategoryPlot();
            chart.setBackgroundPaint(Color.WHITE);
            plot.setBackgroundPaint(Color.WHITE);
            plot.setOutlinePaint(new Color(0xBF, 0xBF, 0xBF));
            plot.setRangeGridlinesVisible(true);
            plot.setRangeGridlinePaint(new Color(0xD9, 0xD9, 0xD9));
            plot.setDomainGridlinesVisible(false);

            // 与客户样例一致的 5 站配色：蓝 / 红 / 绿 / 紫 / 青
            Color[] colors = {
                    new Color(0x44, 0x72, 0xC4),
                    new Color(0xC0, 0x00, 0x00),
                    new Color(0x70, 0xAD, 0x47),
                    new Color(0x70, 0x30, 0xA0),
                    new Color(0x00, 0xB0, 0xF0)
            };
            BarRenderer renderer = (BarRenderer) plot.getRenderer();
            for (int i = 0; i < dataset.getRowCount(); i++) {
                renderer.setSeriesPaint(i, colors[i % colors.length]);
            }
            renderer.setDrawBarOutline(false);
            renderer.setShadowVisible(false);
            renderer.setBarPainter(new StandardBarPainter());
            renderer.setMaximumBarWidth(0.14);
            renderer.setItemMargin(0.12);

            NumberAxis rangeAxis = (NumberAxis) plot.getRangeAxis();
            rangeAxis.setLowerBound(0);
            rangeAxis.setTickLabelFont(new Font("宋体", Font.PLAIN, 16));
            rangeAxis.setNumberFormatOverride(new java.text.DecimalFormat("0"));
            plot.getDomainAxis().setTickLabelFont(new Font("宋体", Font.PLAIN, 16));
            if (chart.getLegend() != null) {
                chart.getLegend().setPosition(RectangleEdge.BOTTOM);
                chart.getLegend().setItemFont(new Font("宋体", Font.PLAIN, 15));
            }

            BufferedImage image = chart.createBufferedImage(1000, 480);
            String fileName = "annual_flow_compare_" + System.currentTimeMillis() + ".png";
            File file = new File(saveDir, fileName);
            if (!file.getParentFile().exists()) file.getParentFile().mkdirs();
            ImageIO.write(image, "png", file);
            return file.getAbsolutePath();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * 年报 图3-2 / 图3-4：单站逐月平均流量柱状图。
     *
     * @param monthFlow 月份标签（"1月".."12月"）→ 平均流量
     */
    public static String generateMonthlyFlowBarChart(Map<String, Double> monthFlow, String stationName,
            String saveDir) {
        try {
            if (monthFlow == null || monthFlow.isEmpty()) {
                return null;
            }
            StandardChartTheme theme = new StandardChartTheme("CN");
            theme.setExtraLargeFont(new Font("宋体", Font.BOLD, 16));
            theme.setLargeFont(new Font("宋体", Font.BOLD, 13));
            theme.setRegularFont(new Font("宋体", Font.PLAIN, 13));
            ChartFactory.setChartTheme(theme);

            DefaultCategoryDataset dataset = new DefaultCategoryDataset();
            for (int i = 1; i <= 12; i++) {
                dataset.addValue(valOrZero(monthFlow, i + "月"), stationName, i + "月");
            }
            JFreeChart chart = ChartFactory.createBarChart(
                    "", "", "流量(m³/s)", dataset, PlotOrientation.VERTICAL, false, false, false);
            CategoryPlot plot = chart.getCategoryPlot();
            chart.setBackgroundPaint(Color.WHITE);
            plot.setBackgroundPaint(Color.WHITE);
            plot.setOutlineVisible(false);
            plot.setRangeGridlinesVisible(true);
            plot.setRangeGridlinePaint(new Color(192, 192, 192));

            BarRenderer renderer = (BarRenderer) plot.getRenderer();
            renderer.setSeriesPaint(0, new Color(0x44, 0x72, 0xC4));
            renderer.setDrawBarOutline(false);
            renderer.setShadowVisible(false);
            renderer.setBarPainter(new StandardBarPainter());
            renderer.setDefaultItemLabelsVisible(true);
            renderer.setDefaultItemLabelGenerator(
                    new StandardCategoryItemLabelGenerator("{2}", new DecimalFormat("0")));
            renderer.setDefaultItemLabelFont(new Font("宋体", Font.PLAIN, 12));
            renderer.setDefaultPositiveItemLabelPosition(
                    new ItemLabelPosition(ItemLabelAnchor.OUTSIDE12, TextAnchor.BOTTOM_CENTER));
            renderer.setMaximumBarWidth(0.18);

            NumberAxis rangeAxis = (NumberAxis) plot.getRangeAxis();
            rangeAxis.setLowerBound(0);
            rangeAxis.setTickLabelFont(new Font("宋体", Font.PLAIN, 14));
            rangeAxis.setNumberFormatOverride(new java.text.DecimalFormat("0"));
            plot.getDomainAxis().setTickLabelFont(new Font("宋体", Font.PLAIN, 14));

            BufferedImage image = chart.createBufferedImage(1000, 500);
            String fileName = "annual_month_flow_" + System.currentTimeMillis() + ".png";
            File file = new File(saveDir, fileName);
            if (!file.getParentFile().exists()) file.getParentFile().mkdirs();
            ImageIO.write(image, "png", file);
            return file.getAbsolutePath();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * 年报 图2-1 / 2-2 / 2-3：代表站全年逐日最高潮位过程线 + 警戒潮位水平虚线。
     *
     * <p>图例在顶部、横向排列（站1潮位、站1警戒潮位、站2潮位、站2警戒潮位…），
     * 与客户样例一致；X 轴刻度为「M-d」，轴标题「时间(月-日)」。
     *
     * @param stationDayMax 站名 → （"yyyy-MM-dd" → 当日最高潮位）
     * @param stationWarn   站名 → 警戒潮位（可空）
     */
    public static String generateAnnualTideProcessChart(Map<String, Map<String, Double>> stationDayMax,
            Map<String, Double> stationWarn, String saveDir) {
        try {
            if (stationDayMax == null || stationDayMax.isEmpty()) {
                return null;
            }
            StandardChartTheme theme = new StandardChartTheme("CN");
            theme.setExtraLargeFont(new Font("宋体", Font.BOLD, 16));
            theme.setLargeFont(new Font("宋体", Font.BOLD, 13));
            theme.setRegularFont(new Font("宋体", Font.PLAIN, 13));
            ChartFactory.setChartTheme(theme);

            Color[] solid = {
                    new Color(0x44, 0x72, 0xC4), // 蓝（Excel 默认）
                    new Color(0xED, 0x7D, 0x31), // 橙
                    new Color(0x70, 0x30, 0xA0), // 紫
                    new Color(0x70, 0xAD, 0x47), // 绿
                    new Color(0xC0, 0x00, 0x00)  // 红
            };
            TimeSeriesCollection dataset = new TimeSeriesCollection();
            List<Boolean> warnFlags = new ArrayList<>();
            List<Color> seriesColors = new ArrayList<>();
            SimpleDateFormat dayFmt = new SimpleDateFormat("yyyy-MM-dd");
            int idx = 0;
            for (Map.Entry<String, Map<String, Double>> e : stationDayMax.entrySet()) {
                String name = e.getKey();
                Color color = solid[idx % solid.length];
                TimeSeries tide = new TimeSeries(name + "潮位");
                String firstDay = null;
                for (Map.Entry<String, Double> d : e.getValue().entrySet()) {
                    if (d.getValue() == null || d.getKey() == null) {
                        continue;
                    }
                    if (firstDay == null || d.getKey().compareTo(firstDay) < 0) {
                        firstDay = d.getKey();
                    }
                    try {
                        tide.addOrUpdate(new Day(dayFmt.parse(d.getKey())), d.getValue());
                    } catch (Exception ignore) {
                    }
                }
                if (tide.getItemCount() > 0) {
                    dataset.addSeries(tide);
                    warnFlags.add(false);
                    seriesColors.add(color);
                }
                // 警戒潮位：整年水平虚线
                Double wrz = stationWarn == null ? null : stationWarn.get(name);
                if (wrz != null && firstDay != null && firstDay.length() >= 4) {
                    try {
                        String year = firstDay.substring(0, 4);
                        TimeSeries warn = new TimeSeries(name + "警戒潮位");
                        warn.add(new Day(dayFmt.parse(year + "-01-01")), wrz);
                        warn.add(new Day(dayFmt.parse(year + "-12-31")), wrz);
                        dataset.addSeries(warn);
                        warnFlags.add(true);
                        seriesColors.add(color);
                    } catch (Exception ignore) {
                    }
                }
                idx++;
            }
            if (dataset.getSeriesCount() == 0) {
                return null;
            }

            JFreeChart chart = ChartFactory.createTimeSeriesChart(
                    "", "", "水位(m)", dataset, true, false, false);
            chart.setBackgroundPaint(Color.WHITE);
            XYPlot plot = chart.getXYPlot();
            plot.setBackgroundPaint(Color.WHITE);
            plot.setDomainGridlinesVisible(false);
            plot.setRangeGridlinesVisible(true);
            plot.setRangeGridlinePaint(new Color(0xD9, 0xD9, 0xD9));
            plot.setOutlinePaint(new Color(0x80, 0x80, 0x80));

            XYLineAndShapeRenderer renderer = (XYLineAndShapeRenderer) plot.getRenderer();
            for (int i = 0; i < dataset.getSeriesCount(); i++) {
                renderer.setSeriesPaint(i, seriesColors.get(i));
                renderer.setSeriesShapesVisible(i, false);
                if (warnFlags.get(i)) {
                    renderer.setSeriesStroke(i, new BasicStroke(2.2f, BasicStroke.CAP_BUTT,
                            BasicStroke.JOIN_ROUND, 10.0f, new float[] { 4.0f, 3.0f }, 0.0f));
                } else {
                    renderer.setSeriesStroke(i, new BasicStroke(1.8f));
                }
            }

            DateAxis xAxis = (DateAxis) plot.getDomainAxis();
            xAxis.setDateFormatOverride(new SimpleDateFormat("M-d"));
            xAxis.setTickUnit(new DateTickUnit(DateTickUnitType.MONTH, 1, new SimpleDateFormat("M-d")));
            xAxis.setLabel("时间(月-日)");
            xAxis.setTickLabelFont(new Font("宋体", Font.PLAIN, 18));
            xAxis.setLabelFont(new Font("宋体", Font.PLAIN, 18));

            NumberAxis yAxis = (NumberAxis) plot.getRangeAxis();
            yAxis.setLabel("水位(m)");
            yAxis.setTickUnit(new NumberTickUnit(0.5));
            yAxis.setTickLabelFont(new Font("宋体", Font.PLAIN, 18));
            yAxis.setLabelFont(new Font("宋体", Font.PLAIN, 18));
            yAxis.setNumberFormatOverride(new java.text.DecimalFormat("0.00"));

            if (chart.getLegend() != null) {
                chart.getLegend().setPosition(RectangleEdge.TOP);
                chart.getLegend().setItemFont(new Font("宋体", Font.PLAIN, 16));
            }

            BufferedImage image = chart.createBufferedImage(1000, 410);
            String fileName = "annual_tide_process_" + System.currentTimeMillis() + ".png";
            File file = new File(saveDir, fileName);
            if (!file.getParentFile().exists()) file.getParentFile().mkdirs();
            ImageIO.write(image, "png", file);
            return file.getAbsolutePath();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * 年报 图3-2 / 图3-4：单站逐月平均流量柱状图 + 距平常年 / 距平上年 折线（双轴）。
     *
     * <p>与客户样例一致：蓝柱=当年月平均流量（左轴），红线=距平常年、绿线=距平上年（右轴 %），
     * 横轴 1~12 月 + 全年。
     *
     * @param curMonth      月份标签（"1月".."12月"/"全年"）→ 当年平均流量
     * @param cnMonth       月份标签 → 常年平均流量
     * @param lastYearMonth 月份标签 → 上年平均流量
     * @param yearLabel     当年标签（如 "2026"）
     * @param lastYearLabel 上年标签（如 "2025"）
     */
    public static String generateMonthlyFlowComboChart(Map<String, Double> curMonth,
            Map<String, Double> cnMonth, Map<String, Double> lastYearMonth,
            String yearLabel, String lastYearLabel, String saveDir) {
        try {
            if (curMonth == null || curMonth.isEmpty()) {
                return null;
            }
            StandardChartTheme theme = new StandardChartTheme("CN");
            theme.setExtraLargeFont(new Font("宋体", Font.BOLD, 16));
            theme.setLargeFont(new Font("宋体", Font.BOLD, 13));
            theme.setRegularFont(new Font("宋体", Font.PLAIN, 13));
            ChartFactory.setChartTheme(theme);

            String[] cats = new String[13];
            for (int i = 0; i < 12; i++) {
                cats[i] = (i + 1) + "月";
            }
            cats[12] = "全年";

            String barName = yearLabel + "年平均流量";
            DefaultCategoryDataset bar = new DefaultCategoryDataset();
            DefaultCategoryDataset line = new DefaultCategoryDataset();
            for (String c : cats) {
                Double cur = curMonth.get(c);
                Double cn = cnMonth == null ? null : cnMonth.get(c);
                Double ly = lastYearMonth == null ? null : lastYearMonth.get(c);
                bar.addValue(cur == null ? 0 : cur, barName, c);
                line.addValue((cur == null || cn == null || cn == 0) ? 0 : (cur - cn) / cn * 100,
                        "距平常年", c);
                line.addValue((cur == null || ly == null || ly == 0) ? 0 : (cur - ly) / ly * 100,
                        "距平" + lastYearLabel, c);
            }

            JFreeChart chart = ChartFactory.createBarChart(
                    "", "", "平均流量(m³/s)", bar, PlotOrientation.VERTICAL, true, false, false);
            CategoryPlot plot = chart.getCategoryPlot();
            chart.setBackgroundPaint(Color.WHITE);
            plot.setBackgroundPaint(Color.WHITE);
            plot.setOutlinePaint(new Color(0xBF, 0xBF, 0xBF));
            plot.setRangeGridlinesVisible(true);
            plot.setRangeGridlinePaint(new Color(0xD9, 0xD9, 0xD9));
            plot.setDomainGridlinesVisible(false);

            BarRenderer br = (BarRenderer) plot.getRenderer();
            br.setSeriesPaint(0, new Color(0x44, 0x72, 0xC4));
            br.setDrawBarOutline(false);
            br.setShadowVisible(false);
            br.setBarPainter(new StandardBarPainter());
            br.setMaximumBarWidth(0.10);

            NumberAxis left = (NumberAxis) plot.getRangeAxis();
            left.setLowerBound(0);
            left.setTickLabelFont(new Font("宋体", Font.PLAIN, 14));
            left.setNumberFormatOverride(new java.text.DecimalFormat("0"));

            plot.setDataset(1, line);
            plot.mapDatasetToRangeAxis(1, 1);
            LineAndShapeRenderer lr = new LineAndShapeRenderer(true, false);
            lr.setSeriesPaint(0, new Color(0xC0, 0x00, 0x00));
            lr.setSeriesPaint(1, new Color(0x70, 0xAD, 0x47));
            lr.setSeriesStroke(0, new BasicStroke(2.2f));
            lr.setSeriesStroke(1, new BasicStroke(2.2f));
            lr.setSeriesShapesVisible(0, false);
            lr.setSeriesShapesVisible(1, false);
            plot.setRenderer(1, lr);

            // 右轴范围：数据在 ±100% 内时保持 -100~100（与模板一致），超出则自适应
            double minDev = 0, maxDev = 0;
            for (int r = 0; r < line.getRowCount(); r++) {
                for (int c = 0; c < line.getColumnCount(); c++) {
                    Number n = line.getValue(r, c);
                    if (n != null) {
                        minDev = Math.min(minDev, n.doubleValue());
                        maxDev = Math.max(maxDev, n.doubleValue());
                    }
                }
            }
            double lo = Math.min(-100.0, Math.floor(minDev / 20.0) * 20.0);
            double hi = Math.max(100.0, Math.ceil(maxDev / 20.0) * 20.0);
            NumberAxis right = new NumberAxis("距平(%)");
            right.setRange(lo, hi);
            right.setTickUnit(new NumberTickUnit((hi - lo) / 10.0));
            right.setTickLabelFont(new Font("宋体", Font.PLAIN, 14));
            right.setNumberFormatOverride(new java.text.DecimalFormat("0.0'%'"));
            plot.setRangeAxis(1, right);
            plot.setRangeAxisLocation(1, AxisLocation.BOTTOM_OR_RIGHT);
            plot.setDatasetRenderingOrder(DatasetRenderingOrder.FORWARD);

            plot.getDomainAxis().setTickLabelFont(new Font("宋体", Font.PLAIN, 14));
            if (chart.getLegend() != null) {
                chart.getLegend().setPosition(RectangleEdge.BOTTOM);
                chart.getLegend().setItemFont(new Font("宋体", Font.PLAIN, 15));
            }

            BufferedImage image = chart.createBufferedImage(1000, 480);
            String fileName = "annual_month_flow_combo_" + System.currentTimeMillis() + ".png";
            File file = new File(saveDir, fileName);
            if (!file.getParentFile().exists()) {
                file.getParentFile().mkdirs();
            }
            ImageIO.write(image, "png", file);
            return file.getAbsolutePath();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * 年报 图3-3：三条支流堆叠柱 + 松浦大桥独立柱，按 4 个时段分组。
     *
     * @param branchPeriodMap 支流（堆叠顺序：泖港、夏字圩、三角渡）→（时段 → 流量）
     * @param songPeriodMap   松浦大桥 →（时段 → 流量）
     * @param title           图内标题（如 "2026年黄浦江上游干支流流量对比图"）
     */
    public static String generateFlowStackedChart(Map<String, Map<String, Double>> branchPeriodMap,
            Map<String, Double> songPeriodMap, String title, String saveDir) {
        try {
            if (branchPeriodMap == null || branchPeriodMap.isEmpty()) {
                return null;
            }
            StandardChartTheme theme = new StandardChartTheme("CN");
            theme.setExtraLargeFont(new Font("宋体", Font.BOLD, 16));
            theme.setLargeFont(new Font("宋体", Font.BOLD, 13));
            theme.setRegularFont(new Font("宋体", Font.PLAIN, 13));
            ChartFactory.setChartTheme(theme);

            String[] cats = { "全年", "汛前", "汛期", "汛后" };
            DefaultCategoryDataset dataset = new DefaultCategoryDataset();
            for (Map.Entry<String, Map<String, Double>> e : branchPeriodMap.entrySet()) {
                for (String c : cats) {
                    dataset.addValue(valOrZero(e.getValue(), c), e.getKey(), c);
                }
            }
            for (String c : cats) {
                dataset.addValue(valOrZero(songPeriodMap, c), "松浦大桥", c);
            }

            JFreeChart chart = ChartFactory.createBarChart(
                    title == null ? "" : title, "", "流量(m³/s)", dataset,
                    PlotOrientation.VERTICAL, true, false, false);
            if (chart.getTitle() != null) {
                chart.getTitle().setFont(new Font("宋体", Font.BOLD, 22));
            }
            CategoryPlot plot = chart.getCategoryPlot();
            chart.setBackgroundPaint(Color.WHITE);
            plot.setBackgroundPaint(Color.WHITE);
            plot.setOutlinePaint(new Color(0xBF, 0xBF, 0xBF));
            plot.setRangeGridlinesVisible(true);
            plot.setRangeGridlinePaint(new Color(0xD9, 0xD9, 0xD9));
            plot.setDomainGridlinesVisible(false);

            // 三条支流堆叠成一组，松浦大桥单独一组，两组并排
            GroupedStackedBarRenderer renderer = new GroupedStackedBarRenderer();
            KeyToGroupMap groupMap = new KeyToGroupMap("支流");
            groupMap.mapKeyToGroup("泖港（近似）", "支流");
            groupMap.mapKeyToGroup("三角渡", "支流");
            groupMap.mapKeyToGroup("夏字圩", "支流");
            groupMap.mapKeyToGroup("松浦大桥", "干流");
            renderer.setSeriesToGroupMap(groupMap);
            Color[] colors = {
                    new Color(0x70, 0xAD, 0x47), // 泖港 绿
                    new Color(0xED, 0x7D, 0x31), // 夏字圩 橙
                    new Color(0xFF, 0xC0, 0x00), // 三角渡 黄
                    new Color(0x44, 0x72, 0xC4)  // 松浦大桥 蓝
            };
            for (int i = 0; i < dataset.getRowCount(); i++) {
                renderer.setSeriesPaint(i, colors[i % colors.length]);
            }
            renderer.setDefaultItemLabelsVisible(true);
            renderer.setDefaultItemLabelGenerator(
                    new StandardCategoryItemLabelGenerator("{2}", new java.text.DecimalFormat("0.#")));
            renderer.setDefaultItemLabelFont(new Font("宋体", Font.PLAIN, 12));
            renderer.setDefaultItemLabelPaint(Color.WHITE);
            // 组间距极小、柱宽放到半格：让「三支流堆叠柱 + 松浦大桥柱」像模板一样紧挨着、占满分类宽度
            renderer.setItemMargin(0.0);
            renderer.setMaximumBarWidth(0.5);
            plot.setRenderer(renderer);

            // 纵轴：0 起，上限取整百（模板是 0~700，步长 100）
            double maxVal = 0;
            for (String c : cats) {
                double stack = 0;
                for (String k : branchPeriodMap.keySet()) {
                    stack += valOrZero(branchPeriodMap.get(k), c);
                }
                maxVal = Math.max(maxVal, Math.max(stack, valOrZero(songPeriodMap, c)));
            }
            NumberAxis rangeAxis = (NumberAxis) plot.getRangeAxis();
            rangeAxis.setLowerBound(0);
            rangeAxis.setUpperBound(maxVal <= 0 ? 100.0 : Math.ceil(maxVal / 100.0) * 100.0);
            rangeAxis.setTickUnit(new NumberTickUnit(100));
            rangeAxis.setLabel("");
            rangeAxis.setTickLabelFont(new Font("宋体", Font.PLAIN, 14));
            rangeAxis.setNumberFormatOverride(new java.text.DecimalFormat("0"));

            // 分类间距放宽一些，让「堆叠柱+蓝柱」这一对之间留白，和模板比例一致
            CategoryAxis domainAxis = plot.getDomainAxis();
            domainAxis.setCategoryMargin(0.45);
            domainAxis.setTickLabelFont(new Font("宋体", Font.PLAIN, 14));
            // 图例放右上角（与客户模板一致）
            if (chart.getLegend() != null) {
                chart.getLegend().setPosition(RectangleEdge.TOP);
                chart.getLegend().setHorizontalAlignment(HorizontalAlignment.RIGHT);
                chart.getLegend().setItemFont(new Font("宋体", Font.PLAIN, 15));
            }

            BufferedImage image = chart.createBufferedImage(1000, 480);
            String fileName = "annual_flow_stacked_" + System.currentTimeMillis() + ".png";
            File file = new File(saveDir, fileName);
            if (!file.getParentFile().exists()) {
                file.getParentFile().mkdirs();
            }
            ImageIO.write(image, "png", file);
            return file.getAbsolutePath();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
}
