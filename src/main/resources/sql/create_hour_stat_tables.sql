-- =====================================================================
-- 小时统计表（达梦 DM）
-- 源：Oracle wds.hourdb（小时级统计，1978~今）
-- 映射：雨量 V→ACCP；潮位/流量 MAXV/MINV→极值、AVGV→均值
-- 主键 (STCD, IDTM)，不分区（当前仅灌 2025/2026，后续扩容再议）
-- =====================================================================

-- 雨量小时统计表
CREATE TABLE "ST_PSTAT_R_H" (
  "STCD"  VARCHAR(8)   NOT NULL,   -- 站码
  "IDTM"  DATETIME     NOT NULL,   -- 小时标志时间
  "ACCP"  DECIMAL(6,1),            -- 小时累计雨量(mm)
  PRIMARY KEY ("STCD", "IDTM")
);
COMMENT ON TABLE "ST_PSTAT_R_H" IS '雨量小时统计表';

-- 水情极值小时统计表
CREATE TABLE "ST_RVEVS_R_H" (
  "STCD"  VARCHAR(8)   NOT NULL,   -- 站码
  "IDTM"  DATETIME     NOT NULL,   -- 小时标志时间
  "HTZ"   DECIMAL(7,3),            -- 最高水位(m)
  "LTZ"   DECIMAL(7,3),            -- 最低水位(m)
  "MXQ"   DECIMAL(9,3),            -- 最大流量(m³/s)
  "MNQ"   DECIMAL(9,3),            -- 最小流量(m³/s)
  "HTZTM" DATETIME,                -- 最高水位出现时间
  "LTZTM" DATETIME,                -- 最低水位出现时间
  "MXQTM" DATETIME,                -- 最大流量出现时间
  "MNQTM" DATETIME,                -- 最小流量出现时间
  PRIMARY KEY ("STCD", "IDTM")
);
COMMENT ON TABLE "ST_RVEVS_R_H" IS '水情极值小时统计表';

-- 水情均值小时统计表
CREATE TABLE "ST_RVAV_R_H" (
  "STCD"  VARCHAR(8)   NOT NULL,   -- 站码
  "IDTM"  DATETIME     NOT NULL,   -- 小时标志时间
  "AVZ"   DECIMAL(7,3),            -- 平均水位(m)
  "AVQ"   DECIMAL(9,3),            -- 平均流量(m³/s)
  PRIMARY KEY ("STCD", "IDTM")
);
COMMENT ON TABLE "ST_RVAV_R_H" IS '水情均值小时统计表';
