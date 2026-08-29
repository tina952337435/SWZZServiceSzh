-- =====================================================================
-- 旬月降水量均值表（达梦 DM）
-- 存储各测站多年平均旬月降水量，用于水情通报（月报）表1的"多年平均面雨量"计算
-- =====================================================================
CREATE TABLE "ST_PDMMYAV_S" (
  "STCD"      VARCHAR(8)    NOT NULL,   -- 测站编码
  "MNTH"      DECIMAL(2,0)  NOT NULL,   -- 月份（1-12）
  "PRDTP"     DECIMAL(1,0)  NOT NULL,   -- 旬月标示（1=上旬 2=中旬 3=下旬 4=全月）
  "MYMAVP"    DECIMAL(5,1),             -- 多年平均旬月降水量（mm）
  "BGYR"      DECIMAL(4,0),             -- 开始年份
  "EDYR"      DECIMAL(4,0),             -- 结束年份
  "STTYRNUM"  DECIMAL(4,0),             -- 统计年数
  "COMMENTS"  VARCHAR(200),             -- 备注
  "MODITIME"  TIMESTAMP,                -- 时间戳
  PRIMARY KEY ("STCD", "MNTH", "PRDTP")
);

-- 表注释
COMMENT ON TABLE "ST_PDMMYAV_S" IS '旬月降水量均值表';

-- 字段注释
COMMENT ON COLUMN "ST_PDMMYAV_S"."STCD"      IS '测站编码';
COMMENT ON COLUMN "ST_PDMMYAV_S"."MNTH"      IS '月份（1-12）';
COMMENT ON COLUMN "ST_PDMMYAV_S"."PRDTP"     IS '旬月标示：1=上旬 2=中旬 3=下旬 4=全月';
COMMENT ON COLUMN "ST_PDMMYAV_S"."MYMAVP"    IS '多年平均旬月降水量（mm）';
COMMENT ON COLUMN "ST_PDMMYAV_S"."BGYR"      IS '开始年份';
COMMENT ON COLUMN "ST_PDMMYAV_S"."EDYR"      IS '结束年份';
COMMENT ON COLUMN "ST_PDMMYAV_S"."STTYRNUM"  IS '统计年数';
COMMENT ON COLUMN "ST_PDMMYAV_S"."COMMENTS"  IS '备注';
COMMENT ON COLUMN "ST_PDMMYAV_S"."MODITIME"  IS '时间戳';
