-- ============================================================
-- ST_PPTN_R 累计雨量(SUM)查询性能优化脚本
-- 数据库：达梦 DM8   用户：SWZZ_RTSQ
--
-- 背景：
--   querySUMDRPList 等 8 个接口共用同一查询，此前统计信息缺失(num_rows=NULL)，
--   优化器选错索引(IDX_ST_PPTN_R_TM 单列索引)并产生大量回表(BLKUP)随机IO。
--   原 (STCD,TM) 索引不含 DRP 列，SUM(DRP) 必须回表取数，大表(约4000万行)下极慢。
--
-- 目标：
--   新增覆盖索引 (STCD,TM,DRP)，让 SUM(DRP) GROUP BY STCD 走纯索引扫描、零回表。
--
-- 注意事项：
--   1. 请在业务低峰期执行；4000万行建索引需数分钟，属正常现象，勿中途中断。
--   2. 先建新索引、后删旧索引，避免出现无 (STCD,TM) 索引的空窗期。
--   3. 主键索引(INDEX33556003)必须保留，不能删！它是主键约束的底层索引。
--   4. IDX_ST_PPTN_R_TM(TM 单列索引)也保留：纯时间范围查询仍会用到它。
-- ============================================================

-- 0) 【执行前先确认】哪个索引是主键（uniqueness=UNIQUE 的即主键索引，保留）
SELECT index_name, uniqueness
FROM all_indexes
WHERE table_owner='SWZZ_RTSQ' AND table_name='ST_PPTN_R';

-- 1) 新建覆盖索引（含 DRP，供 SUM 聚合零回表）
CREATE INDEX IDX_ST_PPTN_R_STCD_TM_DRP2
  ON SWZZ_RTSQ.ST_PPTN_R(STCD, TM, DRP);

-- 2) 删除一个重复的「普通二级索引」IDX_ST_PPTN_R_STCD_TM_DRP（STCD,TM）
--    它与主键索引重复、又不含 DRP，功能已被上面的覆盖索引取代。
--    注意：不要删主键索引 INDEX33556003，也不要删 IDX_ST_PPTN_R_TM。
DROP INDEX SWZZ_RTSQ.IDX_ST_PPTN_R_STCD_TM_DRP;

-- ============================================================
-- 验证
-- ============================================================

-- 查看 ST_PPTN_R 现在的索引
-- （应保留：INDEX33556003 主键、IDX_ST_PPTN_R_TM、以及新的 IDX_ST_PPTN_R_STCD_TM_DRP2）
SELECT index_name, uniqueness, column_name, column_position
FROM all_indexes i, all_ind_columns c
WHERE i.table_owner='SWZZ_RTSQ' AND i.table_name='ST_PPTN_R'
  AND i.owner=c.index_owner AND i.index_name=c.index_name
ORDER BY i.index_name, c.column_position;

-- 查看执行计划（应出现 IDX_ST_PPTN_R_STCD_TM_DRP2，且不再有 BLKUP2 回表）
-- 提示：把 '<站码1>','<站码2>' 替换成真实站码后再执行
EXPLAIN
SELECT STCD, SUM(DRP) DRP, MAX(TM) TM
FROM SWZZ_RTSQ.ST_PPTN_R
WHERE TM >  TO_DATE('2026-08-09 08:00:00','YYYY-MM-DD HH24:MI:SS')
  AND TM <= TO_DATE('2026-08-10 14:00:00','YYYY-MM-DD HH24:MI:SS')
  AND STCD IN ('<站码1>','<站码2>')
GROUP BY STCD;
