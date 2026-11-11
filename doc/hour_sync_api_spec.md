# 小时统计同步接口说明

## 一、任务信息

| 项 | 值 |
|---|---|
| 任务名称 | 小时统计同步（wds.hourdb → 本地小时统计表） |
| 请求地址 | `http://<服务IP>:8808/Tongji/syncHourData` |
| 请求方式 | `GET`（也支持 `POST`） |
| 频率 | 每小时一次，建议 cron：`5 * * * *`（每小时第 5 分钟） |
| 超时 | 建议 ≥ 5 分钟 |

## 二、前置条件

本地达梦库需先建好 3 张小时表：`ST_PSTAT_R_H`、`ST_RVEVS_R_H`、`ST_RVAV_R_H`
（见 `src/main/resources/sql/create_hour_stat_tables.sql`）。表未建前调用会报错。

## 三、请求参数（定时器调度时：全部不传即可）

| 参数 | 必填 | 说明 | 默认值 |
|---|---|---|---|
| stime | 否 | 开始时间 `yyyy-MM-dd HH:mm:ss` | 当前时间往前 24 小时 |
| etime | 否 | 结束时间 `yyyy-MM-dd HH:mm:ss` | 当前时间 |
| stcd | 否 | 站点列表，逗号分隔 | 全部站点 |
| element | 否 | `PPTN`=仅雨量 / `TIDE`=仅潮位+流量 / 不传=全部要素 | 全部要素 |

## 四、返回示例

```json
{
  "data": {
    "period": "HOUR",
    "fetchedCount": 14400,
    "affectedCount": 14380,
    "pptnCount": 6100,
    "tideExtCount": 4000,
    "tideAvgCount": 4280,
    "unmatchedCount": 20
  },
  "Message": "HOUR 统计同步完成",
  "IsSuccess": true,
  "total": 14380,
  "ElapseTime": 12000
}
```

## 五、成功判断

- HTTP 返回 **200** 即视为成功。

## 六、幂等性说明

- 接口幂等（MERGE upsert），**可重复调用，重复跑不产生重复数据**。
- 漏跑一次没关系：默认回看最近 24 小时，下一次跑会自动补齐。

## 七、历史回灌（一次性操作，不挂定时器）

手动调用两次即可（跑完即止）：

```
GET /Tongji/repairHourData?stime=2025-01-01 00:00:00&etime=2025-12-31 23:59:59
GET /Tongji/repairHourData?stime=2026-01-01 00:00:00&etime=2026-12-31 23:59:59
```

## 八、验证命令

```bash
curl "http://<服务IP>:8808/Tongji/syncHourData"
```
