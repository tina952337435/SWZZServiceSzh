-- =============================================================================
-- 水利片水位/库容查询提速：SWZZ_SLP_FORECAST/query、SWZZ_CSXSL/query
-- 库：SWZZ_MODE（达梦 DM8，用户名 SWZZ_MODE，无 schema 前缀）
-- 背景：这两个接口每次请求都调 queryForecastMax，其 selectLatestPlan 对
--       BDMS_PREDICT 做「DATA_TYPE=19 + STCD IN + group by PLAN_N」全历史扫描，
--       表越大越慢，是共有的头号慢点。
-- 执行方式：用 SWZZ_MODE 账号登录 DM 后，整段执行即可（幂等，重复执行会报
--           已存在，可先 DROP 再执行，或按需只执行未建的索引）。
-- =============================================================================

-- 1) 加速 selectLatestPlan（按 DATA_TYPE=19 + STCD 过滤 + YMDHM 窗口，再 group by PLAN_N）
--    覆盖 WHERE 的等值/范围条件，避免全表扫 + 排序。
CREATE INDEX IDX_BDMS_PREDICT_DT_STCD_TM ON BDMS_PREDICT (DATA_TYPE, STCD, YMDHM);

-- 2) 加速按方案号取整条方案（selectList：PLAN_N=? + DATA_TYPE=19 + STCD IN，order by YMDHM）
CREATE INDEX IDX_BDMS_PREDICT_PLAN_DT_TM ON BDMS_PREDICT (PLAN_N, DATA_TYPE, YMDHM);

-- 说明：ES_SLP_MODEL_PROCESS 已有 IDX_SLP_MP_BATCH (BATCH_ID) 索引，
--       selectListByBatch 按 BATCH_ID 过滤 + order by SLP_NAME, TM，数据仅保留
--       最新一批（约几千行），无需再建索引。
