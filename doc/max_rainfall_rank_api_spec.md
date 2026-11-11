# 最大雨量排名（前端对接说明）

## 一、功能命名

| 场景 | 建议名称 |
|------|----------|
| 菜单 / 导航 | 最大雨量排名 |
| 页面标题 | 各站最大雨量排名 |
| 所属分组 | 雨量分析（或「雨量统计」） |

功能含义：选定时间范围 + 水利片/分区 + 数据尺度（日/小时）后，列出该片区内每个站点的**最大雨量**，并按雨量从大到小排序。

## 二、接口

- 地址：`POST /SWZZ_RTSQ_ST_PSTAT_R/StationMaxRainfall`
- 请求方式：`POST`，`Content-Type: application/json`

### 请求参数（JSON body）

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| `stime` | String | 是 | 开始时间 `yyyy-MM-dd HH:mm:ss` |
| `etime` | String | 是 | 结束时间 `yyyy-MM-dd HH:mm:ss` |
| `pid` | String | 是 | 水利片/分区 ID（用于解析片区下的站点） |
| `pathname` | String | 是 | 数据尺度：`DAY` 日数据 / `HOUR` 小时数据 |
| `sttp` | String | 否 | 站类筛选，逗号分隔多个：`基本站` / `一般站` / `专用站` |

> `pathname` 取值兼容别名：日 = `DAY` / `日` / `1`；小时 = `HOUR` / `小时` / `h`（不区分大小写）。
> `sttp` 不传或传空 = 不过滤站类（返回片区内全部站点）。

请求示例：

```json
{
  "stime": "2026-09-01 00:00:00",
  "etime": "2026-09-30 23:59:59",
  "pid": "某片区ID",
  "pathname": "DAY",
  "sttp": "基本站,一般站"
}
```

### 响应结构

```json
{
  "IsSuccess": true,
  "Message": "操作成功",
  "total": 12,
  "data": [
    {
      "STCD": "60123456",
      "STNM": "某雨量站",
      "ACCP": 87.5,
      "IDTM": "2026-09-15 08:00:00",
      "SLP": "苏州河片",
      "ADDVNM": "普陀区"
    }
  ]
}
```

| 字段 | 类型 | 说明 |
|------|------|------|
| `IsSuccess` | boolean | 是否有数据（`data` 非空为 true） |
| `Message` | String | 固定「操作成功」 |
| `total` | number | 返回条数 |
| `data` | Array | 结果列表，已按雨量降序 |

### data 元素字段

| 字段 | 类型 | 说明 |
|------|------|------|
| `STCD` | String | 站码 |
| `STNM` | String | 站名 |
| `ACCP` | number | 最大雨量（mm） |
| `IDTM` | String | 发生时间 `yyyy-MM-dd HH:mm:ss` |
| `SLP` | String | 水利片名称 |
| `ADDVNM` | String | 行政分区名称 |

> 说明：`STNM`/`SLP`/`ADDVNM` 来自基础站信息表，若该站查不到基础信息则这几个字段不返回（`null` 被省略）。

## 三、时间口径（前端展示相关）

- **日数据**：发生时间按水文日 08:00 返回（例 `2026-09-15 08:00:00` 表示 9 月 15 日这一天）。
- **小时数据**：`ST_PSTAT_R_H.IDTM` 是截止时间，已做 `-1h` 平移，返回的是小时起始时间（例 `2026-09-15 14:00:00` 表示 14 时）。

## 四、前端交互建议

1. **查询条件区**
   - 时间范围选择器（起止）
   - 水利片/分区下拉（值传给 `pid`）
   - 站类下拉/多选：基本站 / 一般站 / 专用站（值传给 `sttp`，多选用逗号拼接）
   - 数据尺度分段控件：`日` / `小时`（映射到 `pathname` 的 `DAY` / `HOUR`）
2. **结果表格**（列顺序）
   - 序号、站名（`STNM`）、站码（`STCD`）、最大雨量（`ACCP`）、发生时间（`IDTM`）、水利片（`SLP`）、行政分区（`ADDVNM`）
3. **排序**：接口已按 `ACCP` 降序返回，前端无需再排；如需改升序可在前端二次排序。
4. **空态**：`data` 为空数组时展示「暂无数据」。

## 五、后端实现位置（供后续维护）

- 控制器：`ST_PSTAT_RController.StationMaxRainfall`
- 日数据查询：`ST_PSTAT_RData.selectMaxAccpDay` → `ST_PSTAT_RMapper.xml`
- 小时数据查询：`ST_PSTAT_R_HData.selectMaxAccpHour` → `ST_PSTAT_R_HMapper.xml`
