-- =====================================================================
-- 月平均潮位表（达梦 DM）
-- 存储各站多年月平均高潮位、多年平均月最高潮位
-- 对应 C# 实体 Model/Types/FloodTideData/ST_MONTHAVG_R.cs（表 ST_MONTHAVG_R）
-- =====================================================================
CREATE TABLE "ST_MONTHAVG_R" (
  "STCD"      VARCHAR(20)   NOT NULL COMMENT '站码',
  "MONTH"     DECIMAL(2,0)  NOT NULL COMMENT '月份（1-12）',
  "AVGZ"      DECIMAL(7,3)          COMMENT '平均潮位',
  "TYPE"      VARCHAR(200)  NOT NULL COMMENT '类型：多年月平均高潮位，多年平均月最高潮位',
  PRIMARY KEY ("STCD", "MONTH", "TYPE")
);

-- 表注释
COMMENT ON TABLE "ST_MONTHAVG_R" IS '月平均潮位表';
