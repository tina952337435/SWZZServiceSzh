-- =====================================================================
-- MY_FLOOD 表（达梦 DM）
-- 对应 C# 实体 Model/Types/FloodTideData/MY_FLOOD.cs
-- =====================================================================
CREATE TABLE "MY_FLOOD" (
  "ID"  VARCHAR(20)  NOT NULL  COMMENT '主键',
  "STM"  TIMESTAMP      COMMENT '开始时间',
  "ETM"  TIMESTAMP      COMMENT '结束时间',
  "NOTE"  VARCHAR(200)   COMMENT '备注',
  "TYPEID"  VARCHAR(20)    COMMENT '类型编号',
  "YEAR"  VARCHAR(200)   COMMENT '年份',
  PRIMARY KEY ("ID")
);

COMMENT ON TABLE "MY_FLOOD" IS 'MY_FLOOD';

-- =====================================================================
-- SN_TARGETDATA 表（达梦 DM）
-- 对应 C# 实体 Model/Types/FloodTideData/SN_TARGETDATA.cs
-- =====================================================================
CREATE TABLE "SN_TARGETDATA" (
  "SID"  VARCHAR(20)  NOT NULL  COMMENT '编号',
  "FILENAME"  VARCHAR(200)   COMMENT '文件名称',
  "PATHNAME"  VARCHAR(200)   COMMENT '所属分类',
  "OWEN"  VARCHAR(200)   COMMENT '上报人员',
  "FILESIZE"  DECIMAL(7,3)   COMMENT '文件大小',
  "TIME"  TIMESTAMP      COMMENT 'TCD',
  "FILEPATH"  VARCHAR(200)   COMMENT '文件路径',
  PRIMARY KEY ("SID")
);

COMMENT ON TABLE "SN_TARGETDATA" IS 'SN_TARGETDATA';

-- =====================================================================
-- SN_TARGETDATASUB 表（达梦 DM）
-- 对应 C# 实体 Model/Types/FloodTideData/SN_TARGETDATASUB.cs
-- =====================================================================
CREATE TABLE "SN_TARGETDATASUB" (
  "SNID"  VARCHAR(20)  NOT NULL  COMMENT '数据编号',
  "STCD"  VARCHAR(20)    COMMENT '站码',
  "SID"  VARCHAR(20)    COMMENT '主记录编号',
  "TCD"  VARCHAR(20)    COMMENT '指标配置编号',
  "TNAME"  VARCHAR(200)   COMMENT '指标配置名称',
  "SCORE"  DECIMAL(7,3)   COMMENT '分值',
  "TM"  TIMESTAMP      COMMENT '时间',
  PRIMARY KEY ("SNID")
);

COMMENT ON TABLE "SN_TARGETDATASUB" IS 'SN_TARGETDATASUB';

-- =====================================================================
-- ST_AREASURFACERAINSTORM_R 表（达梦 DM）
-- 对应 C# 实体 Model/Types/FloodTideData/ST_AREASURFACERAINSTORM_R.cs
-- =====================================================================
CREATE TABLE "ST_AREASURFACERAINSTORM_R" (
  "STCD"  VARCHAR(20)  NOT NULL  COMMENT '区域编号，此表记录全市各区面暴雨总量',
  "TM"  TIMESTAMP    NOT NULL  COMMENT 'BGTM',
  "SDRP"  DECIMAL(5,1)   COMMENT '面暴雨总量',
  "TYPE"  VARCHAR(20)  NOT NULL  COMMENT 'TYPE',
  PRIMARY KEY ("STCD", "TM", "TYPE")
);

COMMENT ON TABLE "ST_AREASURFACERAINSTORM_R" IS 'ST_AREASURFACERAINSTORM_R';

-- =====================================================================
-- ST_BYTZ_S 表（达梦 DM）
-- 对应 C# 实体 Model/Types/FloodTideData/ST_BYTZ_S.cs
-- =====================================================================
CREATE TABLE "ST_BYTZ_S" (
  "BYID"  VARCHAR(20)  NOT NULL  COMMENT '主键，表中如果使用联合主键太多列了',
  "STCD"  VARCHAR(20)    COMMENT '测站编码',
  "MNTH"  DECIMAL(7,3)   COMMENT '年份',
  "DRP"  DECIMAL(5,1)   COMMENT '降雨量',
  "MYDAVW"  DECIMAL(5,1)   COMMENT '历时时长',
  "BGYR"  TIMESTAMP      COMMENT '开始时间',
  "TYPE"  DECIMAL(7,3)   COMMENT '统计类型',
  "STYPE"  DECIMAL(7,3)   COMMENT '统计时段',
  "BYZX"  VARCHAR(200)   COMMENT '暴雨中心',
  "RTYPE"  VARCHAR(20)    COMMENT '暴雨类型',
  "RLEVEL"  DECIMAL(5,1)   COMMENT '暴雨级别',
  "COMMENTS"  VARCHAR(200)   COMMENT '备注',
  "MODITIME"  TIMESTAMP      COMMENT '时间戳',
  PRIMARY KEY ("BYID")
);

COMMENT ON TABLE "ST_BYTZ_S" IS 'ST_BYTZ_S';

-- =====================================================================
-- ST_INTERPOLATIONSCHEME_B 表（达梦 DM）
-- 对应 C# 实体 Model/Types/FloodTideData/ST_INTERPOLATIONSCHEME_B.cs
-- =====================================================================
CREATE TABLE "ST_INTERPOLATIONSCHEME_B" (
  "CID"  VARCHAR(20)  NOT NULL  COMMENT '主键',
  "STCD"  VARCHAR(20)    COMMENT '站码',
  "STNM"  VARCHAR(200)   COMMENT '站名',
  "QUEDATE"  VARCHAR(200)   COMMENT '所缺日降水量资料年份',
  "ZHAIQUEDATE"  VARCHAR(200)   COMMENT '摘录表所缺年份',
  "FANGAN"  VARCHAR(200)   COMMENT '暴雨日降水总量和过程插补方案',
  "NOTE"  VARCHAR(200)   COMMENT '备注',
  "STARTYEAR"  INT            COMMENT '插补开始年份',
  "ENDYEAR"  INT            COMMENT '插补结束年份',
  "CSTCD"  VARCHAR(20)    COMMENT '才有站点数据：插补数据',
  "ISDAITI"  VARCHAR(200)   COMMENT '是代替还是插补 1 插补，2代替',
  "SPECIALYEAR"  VARCHAR(200)   COMMENT '特殊年份，比如泖甸1986年用的其他站点',
  PRIMARY KEY ("CID")
);

COMMENT ON TABLE "ST_INTERPOLATIONSCHEME_B" IS 'ST_INTERPOLATIONSCHEME_B';

-- =====================================================================
-- ST_KP_R 表（达梦 DM）
-- 对应 C# 实体 Model/Types/FloodTideData/ST_KP_R.cs
-- =====================================================================
CREATE TABLE "ST_KP_R" (
  "KPID"  VARCHAR(20)  NOT NULL  COMMENT 'KPID',
  "P"  VARCHAR(200)   COMMENT '频率',
  "CV"  DECIMAL(7,3)   COMMENT 'CV值',
  "KP"  DECIMAL(7,3)   COMMENT 'Kp值',
  "CS"  DECIMAL(7,3)   COMMENT 'CS值',
  PRIMARY KEY ("KPID")
);

COMMENT ON TABLE "ST_KP_R" IS 'ST_KP_R';

-- =====================================================================
-- ST_PPTNDAY_R 表（达梦 DM）
-- 对应 C# 实体 Model/Types/FloodTideData/ST_PPTNDAY_R.cs
-- =====================================================================
CREATE TABLE "ST_PPTNDAY_R" (
  "STCD"  VARCHAR(20)  NOT NULL  COMMENT 'STCD',
  "TM"  TIMESTAMP    NOT NULL  COMMENT 'TM',
  "DRP"  DECIMAL(5,1)   COMMENT '水文日降雨量   8时到8时',
  "DTYPE"  VARCHAR(20)  NOT NULL  COMMENT '日降雨量极值类型:1每年，2汛前，3汛期，4汛后',
  PRIMARY KEY ("STCD", "TM", "DTYPE")
);

COMMENT ON TABLE "ST_PPTNDAY_R" IS 'ST_PPTNDAY_R';

-- =====================================================================
-- ST_PPTNDAY_R_SQTZ 表（达梦 DM）
-- 对应 C# 实体 Model/Types/FloodTideData/ST_PPTNDAY_R_SQTZ.cs
-- =====================================================================
CREATE TABLE "ST_PPTNDAY_R_SQTZ" (
  "STCD"  VARCHAR(20)  NOT NULL  COMMENT 'STCD',
  "TM"  TIMESTAMP    NOT NULL  COMMENT 'TM',
  "DRP"  DECIMAL(5,1)   COMMENT 'DRP',
  "INTV"  DECIMAL(5,1)   COMMENT 'INTV',
  "PDR"  DECIMAL(5,1)   COMMENT 'PDR',
  "DYP"  DECIMAL(5,1)   COMMENT 'DYP',
  "WTH"  VARCHAR(20)    COMMENT 'WTH',
  PRIMARY KEY ("STCD", "TM")
);

COMMENT ON TABLE "ST_PPTNDAY_R_SQTZ" IS 'ST_PPTNDAY_R_SQTZ';

-- =====================================================================
-- ST_PPTNYEAR_R 表（达梦 DM）
-- 对应 C# 实体 Model/Types/FloodTideData/ST_PPTNYEAR_R.cs
-- =====================================================================
CREATE TABLE "ST_PPTNYEAR_R" (
  "STCD"  VARCHAR(20)  NOT NULL  COMMENT '站码或者区域码，此表记录年累计雨量和全市各区年累计面雨量',
  "TM"  TIMESTAMP    NOT NULL  COMMENT 'TM',
  "DRP"  DECIMAL(5,1)   COMMENT 'DRP',
  "TYPE"  VARCHAR(20)  NOT NULL  COMMENT '类型',
  "ISIN"  VARCHAR(20)    COMMENT '是否插补，1表示插补',
  "INSTCD"  VARCHAR(20)    COMMENT '插补用到的站',
  PRIMARY KEY ("STCD", "TM", "TYPE")
);

COMMENT ON TABLE "ST_PPTNYEAR_R" IS 'ST_PPTNYEAR_R';

-- =====================================================================
-- ST_RAINFALL 表（达梦 DM）
-- 对应 C# 实体 Model/Types/FloodTideData/ST_RAINFALL.cs
-- =====================================================================
CREATE TABLE "ST_RAINFALL" (
  "ID"  VARCHAR(20)  NOT NULL  COMMENT 'ID',
  "HOUR"  DECIMAL(7,3)   COMMENT 'HOUR',
  "TYPE"  VARCHAR(20)    COMMENT 'TYPE',
  "DRP"  DECIMAL(5,1)   COMMENT 'DRP',
  "TM"  TIMESTAMP      COMMENT 'TM',
  "ZHANID"  VARCHAR(20)    COMMENT 'ZHANID',
  PRIMARY KEY ("ID")
);

COMMENT ON TABLE "ST_RAINFALL" IS 'ST_RAINFALL';

-- =====================================================================
-- ST_RAINFALLPATTERN_B 表（达梦 DM）
-- 对应 C# 实体 Model/Types/FloodTideData/ST_RAINFALLPATTERN_B.cs
-- =====================================================================
CREATE TABLE "ST_RAINFALLPATTERN_B" (
  "TYPE"  VARCHAR(20)  NOT NULL  COMMENT '模式编号',
  "TYPENAME"  VARCHAR(200)   COMMENT '模式名称',
  "VALUEONE"  INT            COMMENT '值1',
  "VALUETWO"  INT            COMMENT 'VALUETWO',
  "VALUETHREE"  INT            COMMENT 'VALUETHREE',
  "VALUEFOUR"  INT            COMMENT 'VALUEFOUR',
  "VALUEFIVE"  INT            COMMENT 'VALUEFIVE',
  "VALUESIX"  INT            COMMENT 'VALUESIX',
  "TOTALVALUE"  INT            COMMENT 'TOTALVALUE',
  PRIMARY KEY ("TYPE")
);

COMMENT ON TABLE "ST_RAINFALLPATTERN_B" IS 'ST_RAINFALLPATTERN_B';

-- =====================================================================
-- ST_RAINFALL_TREE 表（达梦 DM）
-- 对应 C# 实体 Model/Types/FloodTideData/ST_RAINFALL_TREE.cs
-- =====================================================================
CREATE TABLE "ST_RAINFALL_TREE" (
  "ID"  VARCHAR(20)  NOT NULL  COMMENT 'ID',
  "PID"  VARCHAR(20)    COMMENT 'PID',
  "TITLE"  VARCHAR(200)   COMMENT 'TITLE',
  "TM"  TIMESTAMP      COMMENT 'TM',
  "ORDERBYID"  INT            COMMENT 'ORDERBYID',
  "PATHNAME"  VARCHAR(200)   COMMENT 'PATHNAME',
  PRIMARY KEY ("ID")
);

COMMENT ON TABLE "ST_RAINFALL_TREE" IS 'ST_RAINFALL_TREE';

-- =====================================================================
-- ST_RAININNEWEST_R 表（达梦 DM）
-- 对应 C# 实体 Model/Types/FloodTideData/ST_RAININNEWEST_R.cs
-- =====================================================================
CREATE TABLE "ST_RAININNEWEST_R" (
  "ID"  VARCHAR(20)  NOT NULL  COMMENT 'ID',
  "TM"  TIMESTAMP      COMMENT '最新插补时间，每次都从这个时间往后进行降雨量插补',
  "TYPE"  VARCHAR(20)    COMMENT '插补类型：场次雨量插补(HOUR)、逐时雨量插补(NUMBER)',
  PRIMARY KEY ("ID")
);

COMMENT ON TABLE "ST_RAININNEWEST_R" IS 'ST_RAININNEWEST_R';

-- =====================================================================
-- ST_RAINORIGINAL_R 表（达梦 DM）
-- 对应 C# 实体 Model/Types/FloodTideData/ST_RAINORIGINAL_R.cs
-- =====================================================================
CREATE TABLE "ST_RAINORIGINAL_R" (
  "STCD"  VARCHAR(20)  NOT NULL  COMMENT '站码',
  "BGTM"  TIMESTAMP    NOT NULL  COMMENT '开始时间',
  "ENDTM"  TIMESTAMP    NOT NULL  COMMENT '结束时间',
  "DRP"  DECIMAL(5,1)   COMMENT '时间降雨量mm',
  "DATATYPE"  VARCHAR(20)    COMMENT '数据类型',
  PRIMARY KEY ("STCD", "BGTM", "ENDTM")
);

COMMENT ON TABLE "ST_RAINORIGINAL_R" IS 'ST_RAINORIGINAL_R';

-- =====================================================================
-- ST_RAINSTORMFREQUENCY_R2HOUR 表（达梦 DM）
-- 对应 C# 实体 Model/Types/FloodTideData/ST_RAINSTORMFREQUENCY_R2HOUR.cs
-- =====================================================================
CREATE TABLE "ST_RAINSTORMFREQUENCY_R2HOUR" (
  "STCD"  VARCHAR(20)  NOT NULL  COMMENT '站码',
  "BGTM"  TIMESTAMP    NOT NULL  COMMENT '场次开始时间',
  "ENDTM"  TIMESTAMP    NOT NULL  COMMENT '场次结束时间',
  "DRP"  DECIMAL(5,1)   COMMENT '场次累计降雨量',
  "ISIN"  VARCHAR(20)    COMMENT '是否是插补值，1表示插补',
  "RTYPE"  VARCHAR(20)    COMMENT '雨型',
  "HOUR"  INT            COMMENT '暴雨历时',
  "BYCENTER"  VARCHAR(200)   COMMENT '暴雨中心',
  "AVGDRP"  DECIMAL(5,1)   COMMENT '平均雨量',
  "AREA"  DECIMAL(5,1)   COMMENT '笼罩范围',
  "MAXHOURDRP"  DECIMAL(5,1)   COMMENT '场次内最大点暴雨最大小时雨量',
  "DRP24"  DECIMAL(5,1)   COMMENT '最大24小时降雨',
  "BGTM24"  TIMESTAMP      COMMENT '最大24小时雨量开始时间',
  "ENDTM24"  TIMESTAMP      COMMENT '最大24小时雨量结束时间',
  "SHIDRP"  DECIMAL(5,1)   COMMENT '全市平均雨量',
  "DRP3"  DECIMAL(5,1)   COMMENT '最大3h雨量',
  "DRP6"  DECIMAL(5,1)   COMMENT '最大6h雨量',
  "DRP12"  DECIMAL(5,1)   COMMENT '最大12h雨量',
  "COUNTYDRP"  DECIMAL(5,1)   COMMENT '所在行政分区平均雨量',
  "AREADRP"  DECIMAL(5,1)   COMMENT '所在水利片区平均雨量',
  "UPZCHA"  DECIMAL(7,3)   COMMENT '水位涨幅',
  "AREADRPBEFORE24"  DECIMAL(5,1)   COMMENT '场次前24小时的水利片区累计降雨量',
  "COUNTYDRPBEFORE24"  DECIMAL(5,1)   COMMENT '场次前24小时的行政分区累计降雨量',
  PRIMARY KEY ("STCD", "BGTM", "ENDTM")
);

COMMENT ON TABLE "ST_RAINSTORMFREQUENCY_R2HOUR" IS 'ST_RAINSTORMFREQUENCY_R2HOUR';

-- =====================================================================
-- ST_RAINSTORMFREQUENCY_RDBZSWZF 表（达梦 DM）
-- 对应 C# 实体 Model/Types/FloodTideData/ST_RAINSTORMFREQUENCY_RDBZSWZF.cs
-- =====================================================================
CREATE TABLE "ST_RAINSTORMFREQUENCY_RDBZSWZF" (
  "BYSTCD"  VARCHAR(20)  NOT NULL  COMMENT '暴雨发生站点跟区域',
  "BGTM"  TIMESTAMP    NOT NULL  COMMENT '暴雨开始时间',
  "ENDTM"  TIMESTAMP    NOT NULL  COMMENT '暴雨结束时间',
  "STCD"  VARCHAR(20)  NOT NULL  COMMENT '水位站站码',
  "BGUPZ"  DECIMAL(7,3)   COMMENT '期初水位',
  "ENDUPZ"  DECIMAL(7,3)   COMMENT '期末水位',
  "MAXUPZ"  DECIMAL(7,3)   COMMENT '最高水位',
  "MAXUPZTM"  TIMESTAMP      COMMENT '最高水位发生时间',
  "UPZZF"  DECIMAL(7,3)   COMMENT '水位涨幅：最高水位跟初期水位差',
  "UPZAVG"  DECIMAL(7,3)   COMMENT '平均水位',
  PRIMARY KEY ("BYSTCD", "BGTM", "ENDTM", "STCD")
);

COMMENT ON TABLE "ST_RAINSTORMFREQUENCY_RDBZSWZF" IS 'ST_RAINSTORMFREQUENCY_RDBZSWZF';

-- =====================================================================
-- ST_RAINTOP100_R 表（达梦 DM）
-- 对应 C# 实体 Model/Types/FloodTideData/ST_RAINTOP100_R.cs
-- =====================================================================
CREATE TABLE "ST_RAINTOP100_R" (
  "STCD"  VARCHAR(20)  NOT NULL  COMMENT '站码',
  "ORDERNO"  INT          NOT NULL  COMMENT '排名，排位，排序号',
  "DRP"  DECIMAL(5,1)   COMMENT '雨量',
  "TM"  TIMESTAMP      COMMENT '时间',
  "TYPE"  VARCHAR(20)  NOT NULL  COMMENT '类型:1小时雨量,2日累计雨量',
  PRIMARY KEY ("STCD", "ORDERNO", "TYPE")
);

COMMENT ON TABLE "ST_RAINTOP100_R" IS 'ST_RAINTOP100_R';

-- =====================================================================
-- ST_RAINYDAY_R 表（达梦 DM）
-- 对应 C# 实体 Model/Types/FloodTideData/ST_RAINYDAY_R.cs
-- =====================================================================
CREATE TABLE "ST_RAINYDAY_R" (
  "STCD"  VARCHAR(20)  NOT NULL  COMMENT '站码',
  "TM"  TIMESTAMP    NOT NULL  COMMENT '时间',
  "DAYS"  INT            COMMENT '雨日数量',
  "DRP"  DECIMAL(5,1)   COMMENT '月累计雨量',
  "YEAR"  INT            COMMENT '年份',
  "MONTH"  INT            COMMENT '月份',
  PRIMARY KEY ("STCD", "TM")
);

COMMENT ON TABLE "ST_RAINYDAY_R" IS 'ST_RAINYDAY_R';

-- =====================================================================
-- ST_STATIONDISTANCE_B 表（达梦 DM）
-- 对应 C# 实体 Model/Types/FloodTideData/ST_STATIONDISTANCE_B.cs
-- =====================================================================
CREATE TABLE "ST_STATIONDISTANCE_B" (
  "GID"  VARCHAR(20)  NOT NULL  COMMENT '主键',
  "STCD"  VARCHAR(20)    COMMENT '站码',
  "GSTCD"  VARCHAR(20)    COMMENT '关联站站码',
  "DISTANCE"  DECIMAL(7,3)   COMMENT '关联站与站点距离，单位km',
  "SORTNUM"  INT            COMMENT '按距离排序',
  PRIMARY KEY ("GID")
);

COMMENT ON TABLE "ST_STATIONDISTANCE_B" IS 'ST_STATIONDISTANCE_B';

-- =====================================================================
-- ST_STATIONNETWORK_B 表（达梦 DM）
-- 对应 C# 实体 Model/Types/FloodTideData/ST_STATIONNETWORK_B.cs
-- =====================================================================
CREATE TABLE "ST_STATIONNETWORK_B" (
  "STCD"  VARCHAR(20)  NOT NULL  COMMENT 'STCD',
  "STNM"  VARCHAR(200)   COMMENT 'STNM',
  "RVNM"  VARCHAR(200)   COMMENT 'RVNM',
  "HNNM"  VARCHAR(200)   COMMENT 'HNNM',
  "BSNM"  VARCHAR(200)   COMMENT 'BSNM',
  "LGTD"  DECIMAL(9,6)   COMMENT 'LGTD',
  "LTTD"  DECIMAL(9,6)   COMMENT 'LTTD',
  "STLC"  VARCHAR(200)   COMMENT 'STLC',
  "ADDVCD"  VARCHAR(200)   COMMENT 'ADDVCD',
  "DTMNM"  VARCHAR(200)   COMMENT 'DTMNM',
  "DTMEL"  DECIMAL(7,3)   COMMENT 'DTMEL',
  "DTPR"  DECIMAL(7,3)   COMMENT 'DTPR',
  "STTP"  VARCHAR(20)    COMMENT '1水位，2流量',
  "FRGRD"  VARCHAR(200)   COMMENT 'FRGRD',
  "ESSTYM"  VARCHAR(200)   COMMENT 'ESSTYM',
  "BGFRYM"  VARCHAR(200)   COMMENT 'BGFRYM',
  "ATCUNIT"  VARCHAR(200)   COMMENT 'ATCUNIT',
  "ADMAUTH"  VARCHAR(200)   COMMENT 'ADMAUTH',
  "LOCALITY"  VARCHAR(200)   COMMENT 'LOCALITY',
  "STBK"  VARCHAR(200)   COMMENT 'STBK',
  "STAZT"  DECIMAL(7,3)   COMMENT 'STAZT',
  "DSTRVM"  DECIMAL(7,3)   COMMENT 'DSTRVM',
  "DRNA"  DECIMAL(7,3)   COMMENT 'DRNA',
  "PHCD"  VARCHAR(200)   COMMENT 'PHCD',
  "USFL"  VARCHAR(200)   COMMENT 'USFL',
  "COMMENTS"  VARCHAR(200)   COMMENT 'COMMENTS',
  "MODITIME"  TIMESTAMP      COMMENT 'MODITIME',
  "SFLAG"  VARCHAR(200)   COMMENT 'SFLAG',
  "YFLAG"  VARCHAR(200)   COMMENT 'YFLAG',
  "AFLAG"  VARCHAR(200)   COMMENT 'AFLAG',
  "FRITM"  VARCHAR(200)   COMMENT 'FRITM',
  "HNNMBK"  VARCHAR(200)   COMMENT 'HNNMBK',
  "MBDZ"  DECIMAL(7,3)   COMMENT 'MBDZ',
  "MDPR"  DECIMAL(7,3)   COMMENT 'MDPR',
  "BSNMBK"  VARCHAR(200)   COMMENT 'BSNMBK',
  "SHOW"  VARCHAR(200)   COMMENT 'SHOW',
  "XZDZ"  DECIMAL(7,3)   COMMENT 'XZDZ',
  PRIMARY KEY ("STCD")
);

COMMENT ON TABLE "ST_STATIONNETWORK_B" IS 'ST_STATIONNETWORK_B';

-- =====================================================================
-- XQKB_BPRP_B 表（达梦 DM）
-- 对应 C# 实体 Model/Types/FloodTideData/XQKB_BPRP_B.cs
-- =====================================================================
CREATE TABLE "XQKB_BPRP_B" (
  "STCD"  VARCHAR(20)  NOT NULL  COMMENT 'STCD',
  "STNM"  VARCHAR(200)   COMMENT 'STNM',
  "RVNM"  VARCHAR(200)   COMMENT 'RVNM',
  "HNNM"  VARCHAR(200)   COMMENT 'HNNM',
  "BSNM"  VARCHAR(200)   COMMENT 'BSNM',
  "LGTD"  DECIMAL(9,6)   COMMENT 'LGTD',
  "LTTD"  DECIMAL(9,6)   COMMENT 'LTTD',
  "STLC"  VARCHAR(200)   COMMENT 'STLC',
  "ADDVCD"  VARCHAR(200)   COMMENT 'ADDVCD',
  "DTMNM"  VARCHAR(200)   COMMENT 'DTMNM',
  "DTMEL"  DECIMAL(7,3)   COMMENT 'DTMEL',
  "DTPR"  DECIMAL(7,3)   COMMENT 'DTPR',
  "STTP"  VARCHAR(20)    COMMENT 'STTP',
  "FRGRD"  VARCHAR(200)   COMMENT 'FRGRD',
  "ESSTYM"  VARCHAR(200)   COMMENT 'ESSTYM',
  "BGFRYM"  VARCHAR(200)   COMMENT 'BGFRYM',
  "ATCUNIT"  VARCHAR(200)   COMMENT 'ATCUNIT',
  "ADMAUTH"  VARCHAR(200)   COMMENT 'ADMAUTH',
  "LOCALITY"  VARCHAR(200)   COMMENT 'LOCALITY',
  "STBK"  VARCHAR(200)   COMMENT 'STBK',
  "STAZT"  DECIMAL(7,3)   COMMENT 'STAZT',
  "DSTRVM"  DECIMAL(7,3)   COMMENT 'DSTRVM',
  "DRNA"  DECIMAL(7,3)   COMMENT 'DRNA',
  "PHCD"  VARCHAR(200)   COMMENT 'PHCD',
  "USFL"  VARCHAR(200)   COMMENT 'USFL',
  "COMMENTS"  VARCHAR(200)   COMMENT 'COMMENTS',
  "MODITIME"  TIMESTAMP      COMMENT 'MODITIME',
  "SFLAG"  VARCHAR(200)   COMMENT 'SFLAG',
  "YFLAG"  VARCHAR(200)   COMMENT 'YFLAG',
  "AFLAG"  VARCHAR(200)   COMMENT 'AFLAG',
  "FRITM"  VARCHAR(200)   COMMENT 'FRITM',
  "HNNMBK"  VARCHAR(200)   COMMENT 'HNNMBK',
  "MBDZ"  DECIMAL(7,3)   COMMENT 'MBDZ',
  "MDPR"  DECIMAL(7,3)   COMMENT 'MDPR',
  "BSNMBK"  VARCHAR(200)   COMMENT 'BSNMBK',
  "SHOW"  VARCHAR(200)   COMMENT 'SHOW',
  "XZDZ"  DECIMAL(7,3)   COMMENT 'XZDZ',
  PRIMARY KEY ("STCD")
);

COMMENT ON TABLE "XQKB_BPRP_B" IS 'XQKB_BPRP_B';

-- =====================================================================
-- ZHUANTI_TYPE 表（达梦 DM）
-- 对应 C# 实体 Model/Types/FloodTideData/ZHUANTI_TYPE.cs
-- =====================================================================
CREATE TABLE "ZHUANTI_TYPE" (
  "FZID"  VARCHAR(20)  NOT NULL  COMMENT '分组编号',
  "FZNAME"  VARCHAR(200)   COMMENT '分组名称',
  "FLAG"  VARCHAR(20)    COMMENT '标志',
  "NOTE"  VARCHAR(200)   COMMENT '备注',
  "IDENT"  VARCHAR(20)    COMMENT '标识',
  PRIMARY KEY ("FZID")
);

COMMENT ON TABLE "ZHUANTI_TYPE" IS 'ZHUANTI_TYPE';
