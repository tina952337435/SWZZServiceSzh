-- =====================================================================
-- ND_PPTN_R 表（达梦 DM）
-- 对应 C# 实体 Model/Types/FloodTideData/ND_PPTN_R.cs
-- =====================================================================
CREATE TABLE "ND_PPTN_R" (
  "STCD"  VARCHAR(20)  NOT NULL  COMMENT 'STCD',
  "TM"  TIMESTAMP    NOT NULL  COMMENT 'TM',
  "DRP"  DECIMAL(5,1)   COMMENT 'DRP',
  "INTV"  DECIMAL(5,1)   COMMENT '1代表有日雨量，用最近的同比例缩放，2表示无合并，用距离算法',
  "PDR"  DECIMAL(5,1)   COMMENT 'INTV等于1时，代表的是合并降雨量，INTV等于2时，两个站的比例雨量',
  "DYP"  DECIMAL(5,1)   COMMENT 'INTV等于1时，代表的是同比例站的累计雨量，INTV等于2时，两个站的距离比例和',
  "WTH"  VARCHAR(20)    COMMENT '天气现象',
  "ISIN"  VARCHAR(20)    COMMENT '是否插补，1表示插补',
  "INSTCD"  VARCHAR(20)    COMMENT '插补用到的站码',
  PRIMARY KEY ("STCD", "TM")
);

COMMENT ON TABLE "ND_PPTN_R" IS 'ND_PPTN_R';

-- =====================================================================
-- ND_PPTN_RDAY 表（达梦 DM）
-- 对应 C# 实体 Model/Types/FloodTideData/ND_PPTN_RDAY.cs
-- =====================================================================
CREATE TABLE "ND_PPTN_RDAY" (
  "STCD"  VARCHAR(20)  NOT NULL  COMMENT 'STCD',
  "TM"  TIMESTAMP    NOT NULL  COMMENT 'TM',
  "DRP"  DECIMAL(5,1)   COMMENT 'DRP',
  PRIMARY KEY ("STCD", "TM")
);

COMMENT ON TABLE "ND_PPTN_RDAY" IS 'ND_PPTN_RDAY';

-- =====================================================================
-- ND_PPTN_RDAY2025 表（达梦 DM）
-- 对应 C# 实体 Model/Types/FloodTideData/ND_PPTN_RDAY2025.cs
-- =====================================================================
CREATE TABLE "ND_PPTN_RDAY2025" (
  "STCD"  VARCHAR(20)  NOT NULL  COMMENT 'STCD',
  "TM"  TIMESTAMP    NOT NULL  COMMENT 'TM',
  "DRP"  DECIMAL(5,1)   COMMENT 'DRP',
  PRIMARY KEY ("STCD", "TM")
);

COMMENT ON TABLE "ND_PPTN_RDAY2025" IS 'ND_PPTN_RDAY2025';

-- =====================================================================
-- ND_PPTN_RHOUR 表（达梦 DM）
-- 对应 C# 实体 Model/Types/FloodTideData/ND_PPTN_RHOUR.cs
-- =====================================================================
CREATE TABLE "ND_PPTN_RHOUR" (
  "STCD"  VARCHAR(20)  NOT NULL  COMMENT 'STCD',
  "TM"  TIMESTAMP    NOT NULL  COMMENT 'TM',
  "DRP"  DECIMAL(5,1)   COMMENT 'DRP',
  "INTV"  DECIMAL(5,1)   COMMENT '1代表有日雨量，用最近的同比例缩放，2表示无合并，用距离算法',
  "PDR"  DECIMAL(5,1)   COMMENT 'INTV等于1时，代表的是合并降雨量，INTV等于2时，两个站的比例雨量',
  "DYP"  DECIMAL(5,1)   COMMENT 'INTV等于1时，代表的是同比例站的累计雨量，INTV等于2时，两个站的距离比例和',
  "WTH"  VARCHAR(20)    COMMENT '天气现象',
  "ISIN"  VARCHAR(20)    COMMENT '是否插补，1表示插补',
  "INSTCD"  VARCHAR(20)    COMMENT '插补用到的站码',
  PRIMARY KEY ("STCD", "TM")
);

COMMENT ON TABLE "ND_PPTN_RHOUR" IS 'ND_PPTN_RHOUR';
