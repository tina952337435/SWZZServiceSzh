-- =====================================================================
-- ST_RAINFREQUENCY_R 表（达梦 DM）
-- 对应 C# 实体 Model/Types/FloodTideData/ST_RAINFREQUENCY_R.cs
-- =====================================================================
CREATE TABLE "ST_RAINFREQUENCY_R" (
  "STCD"  VARCHAR(20)  NOT NULL  COMMENT '站码',
  "STNM"  VARCHAR(200)   COMMENT '站名',
  "TYPE"  VARCHAR(20)  NOT NULL  COMMENT '类型，时段 ',
  "EX"  DECIMAL(7,3)   COMMENT '均值',
  "CV"  DECIMAL(7,3)   COMMENT '雨量均值',
  "CVCS"  DECIMAL(7,3)   COMMENT 'Cs/Cv 比值',
  PRIMARY KEY ("STCD", "TYPE")
);

COMMENT ON TABLE "ST_RAINFREQUENCY_R" IS 'ST_RAINFREQUENCY_R';
