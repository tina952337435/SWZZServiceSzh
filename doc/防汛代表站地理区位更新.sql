-- =====================================================================
-- 防汛代表站点：地理区位（水利片区）更新脚本
-- 表：ST_STBPRP_B    站码字段：STCD    地理区位字段：BSNM
-- 数据来源：《防汛代表站点超警水位分析报表20260828170644.xlsx》
-- 说明：
--   1. Excel 中地理区位仅在每个片区第一行有值，已按合并单元格向下填充；
--   2. 站名与接口返回名有 3 处差异，已按同一站处理：
--      吴淞→吴淞口、三甲港→三甲港闸(外)、虹桥→虹桥新桥；
--   3. Excel 中的「南汇咀」接口未返回，未纳入本脚本。
-- 数据库：达梦(DM)
-- =====================================================================

-- 黄浦江干流段（4站）
UPDATE ST_STBPRP_B SET BSNM = '黄浦江干流段' WHERE STCD IN ('63401500','63401100','63401750','63404400');

-- 杭州湾（2站）
UPDATE ST_STBPRP_B SET BSNM = '杭州湾' WHERE STCD IN ('63405800','63405900');

-- 长江口（5站）
UPDATE ST_STBPRP_B SET BSNM = '长江口' WHERE STCD IN ('62701710','63404572','HS020006','62701500','60117550');

-- 片界河道（4站）
UPDATE ST_STBPRP_B SET BSNM = '片界河道' WHERE STCD IN ('63405150','63405200','63405000','63405100');

-- 黄浦江上游支流（7站）
UPDATE ST_STBPRP_B SET BSNM = '黄浦江上游支流' WHERE STCD IN ('63403800','63403100','63403200','63402910','63402500','63402460','63402300');

-- 嘉宝北片（2站）
UPDATE ST_STBPRP_B SET BSNM = '嘉宝北片' WHERE STCD IN ('63405480','63405460');

-- 蕰南片（3站）
UPDATE ST_STBPRP_B SET BSNM = '蕰南片' WHERE STCD IN ('63404710','63404770','63404740');

-- 淀北片（3站）
UPDATE ST_STBPRP_B SET BSNM = '淀北片' WHERE STCD IN ('63404700','63404750','63404730');

-- 淀南片（1站）
UPDATE ST_STBPRP_B SET BSNM = '淀南片' WHERE STCD IN ('63425120');

-- 青松片（2站）
UPDATE ST_STBPRP_B SET BSNM = '青松片' WHERE STCD IN ('63404000','63404100');

-- 浦东片（6站）
UPDATE ST_STBPRP_B SET BSNM = '浦东片' WHERE STCD IN ('63404830','63425700','63404970','63404565','63404500','63404902');

-- 浦南东片（1站）
UPDATE ST_STBPRP_B SET BSNM = '浦南东片' WHERE STCD IN ('63401900');

-- 太北片（1站）
UPDATE ST_STBPRP_B SET BSNM = '太北片' WHERE STCD IN ('63403130');

-- 太南片（1站）
UPDATE ST_STBPRP_B SET BSNM = '太南片' WHERE STCD IN ('63422860');

-- 崇明岛片（1站）
UPDATE ST_STBPRP_B SET BSNM = '崇明岛片' WHERE STCD IN ('62724645');

-- 长兴岛片（1站）
UPDATE ST_STBPRP_B SET BSNM = '长兴岛片' WHERE STCD IN ('62701560');

-- 横沙岛片（1站）
UPDATE ST_STBPRP_B SET BSNM = '横沙岛片' WHERE STCD IN ('62701620');
