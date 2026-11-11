-- ============================================================
-- ES_PUMP_R 按模型预报时间(RLSTM)聚合查询性能优化脚本
-- 数据库：达梦 DM8   用户：SWZZ_MODE
--
-- 背景：
--   SWZZ_MODE_ES_PUMP_R/findStAvByRlstm 接口执行：
--     SELECT b.ZHANID, b.STNM, b.LGTD, b.LTTD,
--            AVG(r.PMPQ), MAX(r.PMPQ)
--     FROM ES_PUMP_R r
--     INNER JOIN ES_PUMP_B b ON r.STCD = b.ZHANID
--     WHERE r.RLSTM = ?
--     GROUP BY b.ZHANID, b.STNM, b.LGTD, b.LTTD;
--   ES_PUMP_R 由 getFangjiangOverflow 每次按「站点数 × 5分钟时段」大量插入，
--   表只增不减。查询 WHERE r.RLSTM = ? 走整表扫描，越慢越明显。
--
-- 现状（已确认）：
--   表上已有两个索引，但 RLSTM 都排在最后一列、不是前缀，帮不上 WHERE RLSTM = ?：
--     - INDEX33558472      UNIQUE    (STCD, TM, RLSTM)  ← 联合主键，STCD 打头
--     - IDX_ES_PUMP_R_TM_STCD_RLSTM  NONUNIQUE (TM, STCD, RLSTM)  ← TM 打头
--   达梦 B+ 树只能对前缀列做 seek，RLSTM 在末列 → 等值过滤仍退化为全表扫。
--
-- 目标：
--   新增覆盖索引 (RLSTM, STCD, PMPQ)，RLSTM 打头：
--     - RLSTM 等值定位，避免全表扫；
--     - STCD 供 JOIN/GROUP BY 使用；
--     - PMPQ 供 AVG/MAX 聚合直接在索引内完成，零回表(BLKUP)。
--
-- 注意事项：
--   1. 请在业务低峰期执行；大表建索引需数分钟，属正常现象，勿中途中断。
--   2. 旧索引（主键 + TM 前缀索引）保留不动：主键是约束底层索引不能删，
--      TM 前缀索引仍服务 selectListNew 里 TM 范围/分组查询。
-- ============================================================

-- 0) 【执行前再确认一次 RLSTM 列类型】—— 上一步已确认索引，这里补列类型
--    若 RLSTM 是 DATE/TIMESTAMP 而业务传的是字符串，注意下方「格式」说明。
SELECT column_name, data_type
FROM all_tab_columns
WHERE owner='SWZZ_MODE' AND table_name='ES_PUMP_R';

-- 1) 新建覆盖索引（含 PMPQ，供 AVG/MAX 聚合零回表）
CREATE INDEX IDX_ES_PUMP_R_RLSTM_STCD_PMPQ
  ON SWZZ_MODE.ES_PUMP_R(RLSTM, STCD, PMPQ);

-- ============================================================
-- 验证
-- ============================================================

-- 查看执行计划（应出现 IDX_ES_PUMP_R_RLSTM_STCD_PMPQ，且不再有 BLKUP 回表）
-- 把 '<rlstm>' 替换成真实模型预报时间后再执行
EXPLAIN
SELECT b.ZHANID AS STCD, b.STNM, b.LGTD, b.LTTD,
       AVG(r.PMPQ) AS AVG_PMPQ, MAX(r.PMPQ) AS MAX_PMPQ
FROM SWZZ_MODE.ES_PUMP_R r
INNER JOIN SWZZ_MODE.ES_PUMP_B b ON r.STCD = b.ZHANID
WHERE r.RLSTM = '<rlstm>'
GROUP BY b.ZHANID, b.STNM, b.LGTD, b.LTTD
ORDER BY b.ZHANID;
