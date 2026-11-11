-- =============================================================
-- 应急响应同步（SyncDataYJXY）本地/可达库仿真测试脚本
-- 目的：真库（10.91.7.102:36521 / SWYWSK / ZONGZHAN_GAOQI）不可达、
--       且当前无应急响应数据时，验证「取数 → 映射 → 入库」全链路正确。
--
-- 用法：
--   1. 在可达的达梦库（如主库 DM1）用有建视图权限的账号执行下面两段 DDL，
--      建两个「同名同列」的仿真视图，数据用 dual 写死一条「启动」记录，无需基表。
--   2. 临时把 application.properties 里 spring.datasource.zongzhan 的
--      jdbc-url / username / password 指向该可达库（测完改回 10.91.7.102:36521）。
--      若视图建在非 SWYWSK 模式下，需临时去掉 mapper XML 里的 SWYWSK. 前缀。
--   3. 触发同步：
--      curl -X POST http://localhost:8808/SWZZ_DATA_emergency_response/SyncDataYJXY \
--           -H "Content-Type: application/json" -d "{}"
--   4. 用文末验证 SQL 检查入库结果，再用清理 SQL 删除测试数据。
-- =============================================================

-- -------------------------------------------------------------
-- 1. 市级当前防汛响应仿真视图（造一条「启动」记录）
--    列名、大小写与真实视图 V_SJYJXY_CURRENT_V2 完全一致
-- -------------------------------------------------------------
CREATE OR REPLACE VIEW V_SJYJXY_CURRENT_V2 AS
SELECT
    'TEST_SJ_001'        AS ID,
    'SJ-2026-001'        AS YJD_NUMBER,
    SYSDATE              AS START_TIME,
    '启动'               AS SIGNAL_STAGE,
    'Ⅱ级'                AS SIGNAL_LEVEL,
    '2'                  AS SIGNAL_LEVEL_ARABIC,
    '橙色'               AS SIGNAL_CATEGORY,
    1                    AS EARLY_WARNING_NUM,
    '测试市级响应标题'   AS TITLE,
    '测试市级响应内容'   AS CONTENT,
    SYSDATE              AS QXTYJ_DATE,
    '2026'               AS EARLY_WARNING_YEAR,
    '0'                  AS IS_YANLIAN,
    'icon_sj_1'          AS ICON_ID
FROM dual;

-- -------------------------------------------------------------
-- 2. 区级当前防汛响应仿真视图（造一条「启动」记录）
--    注意：真实视图 V_QJYJXY_CURRENT_V2 本身没有 EARLY_WARNING_NUM 和 FBSJ 两列，
--    这里也不造，正好验证入库不会因为这两个字段为 NULL 而报错。
-- -------------------------------------------------------------
CREATE OR REPLACE VIEW V_QJYJXY_CURRENT_V2 AS
SELECT
    'TEST_QJ_001'        AS ID,
    'QJ-2026-001'        AS QYJ_NUMBER,
    'SJ-2026-001'        AS SYJ_NUMBER,
    '浦东新区防汛办'     AS XY_DW,
    SYSDATE              AS RESPONSETIME,
    '启动'               AS XY_TYPE,
    '浦东新区'           AS DEPTWX,
    '防汛预警'           AS ST_NAME,
    'Ⅲ级'                AS SIGNAL_LEVEL,
    '3'                  AS SIGNAL_LEVEL_ARABIC,
    '黄色'               AS SIGNAL_CATEGORY,
    '测试区级响应内容'   AS FB_DETAIL,
    '2026'               AS YEAR,
    'icon_qj_1'          AS ICON_ID
FROM dual;

-- -------------------------------------------------------------
-- 3.（可选）先测「空视图 → 0 行、不报错」：
--    把上面两段 DDL 的结尾 FROM dual 改成 FROM dual WHERE 1=0 即可，
--    列结构不变、返回 0 行，用来验证当前「无应急响应」场景不报错。
-- -------------------------------------------------------------

-- -------------------------------------------------------------
-- 4. 验证入库结果
-- -------------------------------------------------------------
SELECT ID, START_TIME, YJD_NUMBER, SIGNAL_STAGE, SIGNAL_LEVEL, SIGNAL_CATEGORY,
       TITLE, CONTENT, QXTYJ_DATE, DEPTWX, XY_DW, EARLY_WARNING_NUM
FROM EMERGENCY_RESPONSE_INFO
WHERE ID IN ('TEST_SJ_001', 'TEST_QJ_001');

-- 期望：
--   市级 TEST_SJ_001：DEPTWX='市级'、XY_DW='市防汛办'、QXTYJ_DATE 有值、EARLY_WARNING_NUM=1
--   区级 TEST_QJ_001：START_TIME=RESPONSETIME、DEPTWX='浦东新区'、XY_DW='浦东新区防汛办'、
--                    QXTYJ_DATE=NULL、EARLY_WARNING_NUM=NULL
--   若 EMERGENCY_RESPONSE_INFO.EARLY_WARNING_NUM 为 NOT NULL，区级入库会失败（num 只返回 1），
--   需与 DBA 确认该列是否允许为空。

-- -------------------------------------------------------------
-- 5. 清理测试数据
-- -------------------------------------------------------------
-- DELETE FROM EMERGENCY_RESPONSE_INFO WHERE ID IN ('TEST_SJ_001', 'TEST_QJ_001');
