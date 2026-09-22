# C# SWZZSqlService → Java SWZZServiceSzh 接口对应清单

生成时间：2026-09-08（第①②层 CRUD 已完成）

状态：✅ 已迁移（有独立 Controller）；⬜ 待迁移（含「表已迁但无CRUD接口」）

## DATA

| C# 服务 | Java Controller | 状态 |
|---|---|---|
| EMPLOYEE | EmployeeController | ✅ |
| MENUS | — | ⬜ |
| MENUS_CUSTOM | — | ⬜ |
| MENU_LOG | Menu_logController | ✅ |
| MYICON | MyiconController | ✅ |
| QX_ENABLE | Qx_enableController | ✅ |
| QX_GROUP | Qx_groupController | ✅ |
| QX_KEY | Qx_keyController | ✅ |
| QX_MAIN | Qx_mainController | ✅ |
| SMS | SmsController | ✅ |
| ST_AREATIDE_RYB | St_areatide_rybController | ✅ |
| ST_FORMULA_B | St_formula_bController | ✅ |
| ST_FORMULA_R | St_formula_rController | ✅ |
| ST_RNFL_F | ST_RNFL_FController | ✅ |
| ST_TIDE_RYB | St_tide_rybController | ✅ |
| ST_WINDYWEATER_R | St_windyweater_rController | ✅ |
| SYS_LOG | Sys_logController | ✅ |
| SYS_REPORTLOG | Sys_reportlogController | ✅ |
| TBA_WEACONTENT | Tba_weacontentController | ✅ |
| THHW_NEW | — | ⬜ |
| THMN | — | ⬜ |
| Token | — | ⬜ |

## FloodTideData

| C# 服务 | Java Controller | 状态 |
|---|---|---|
| ARainfallfrequency | — | ⬜ |
| DataIntegration | — | ⬜ |
| DataRainPattern | — | ⬜ |
| HY_DP_C | HY_DP_CController | ✅ |
| MY_FLOOD | MY_FLOODController | ✅ |
| ND_PPTN_R | ND_PPTN_RController | ✅ |
| ND_PPTN_RDAY | ND_PPTN_RDAYController | ✅ |
| SN_TARGETCONFIG | — | ⬜ |
| SN_TARGETDATA | SN_TARGETDATAController | ✅ |
| SN_TARGETDATASUB | SN_TARGETDATASUBController | ✅ |
| ST_AREACWSTATION_B | — | ⬜ |
| ST_AREASTATION_B | — | ⬜ |
| ST_AREASURFACERAINSTORM_R | ST_AREASURFACERAINSTORM_RController | ✅ |
| ST_AREA_B | — | ⬜ |
| ST_BYTZ_S | ST_BYTZ_SController | ✅ |
| ST_INTERPOLATIONSCHEME_B | ST_INTERPOLATIONSCHEME_BController | ✅ |
| ST_KP_R | ST_KP_RController | ✅ |
| ST_MONTHAVG_R | ST_MONTHAVG_RController | ✅ |
| ST_PPTNDAY_R | ST_PPTNDAY_RController | ✅ |
| ST_PPTNDAY_R_SQTZ | ST_PPTNDAY_R_SQTZController | ✅ |
| ST_PPTNYEAR_R | ST_PPTNYEAR_RController | ✅ |
| ST_PPTN_R | ST_PPTN_RController | ✅ |
| ST_RAINFALL | ST_RAINFALLController | ✅ |
| ST_RAINFALLPATTERN_B | ST_RAINFALLPATTERN_BController | ✅ |
| ST_RAINFALL_TREE | ST_RAINFALL_TREEController | ✅ |
| ST_RAINFREQUENCY_R | — | ⬜ |
| ST_RAININNEWEST_R | ST_RAININNEWEST_RController | ✅ |
| ST_RAINORIGINAL_R | ST_RAINORIGINAL_RController | ✅ |
| ST_RAINSTORMFREQUENCY_R | ST_RAINSTORMFREQUENCY_RController | ✅ |
| ST_RAINSTORMFREQUENCY_R2HOUR | ST_RAINSTORMFREQUENCY_R2HOURController | ✅ |
| ST_RAINSTORMFREQUENCY_RDBZSWZF | ST_RAINSTORMFREQUENCY_RDBZSWZFController | ✅ |
| ST_RAINSTORMVALUE_S | — | ⬜ |
| ST_RAINTOP100_R | ST_RAINTOP100_RController | ✅ |
| ST_RAINYDAY_R | ST_RAINYDAY_RController | ✅ |
| ST_RIVER_R | ST_RIVER_RController | ✅ |
| ST_STATIONDISTANCE_B | ST_STATIONDISTANCE_BController | ✅ |
| ST_STATIONNETWORK_B | ST_STATIONNETWORK_BController | ✅ |
| ST_STBPRP_B | ST_STBPRP_BController | ✅ |
| ST_STBPRP_B_QU | ST_STBPRP_B_QUController | ✅ |
| ST_STBPRP_B_QU_TREE | St_stbprp_b_qu_treeController | ✅ |
| ST_STBPRP_B_STCD | ST_STBPRP_B_STCDController | ✅ |
| ST_STBPRP_B_STTP | ST_STBPRP_B_STTPController | ✅ |
| ST_TIDEHHL_R | ST_TIDEHHL_RController | ✅ |
| ST_TIDEHL_R | ST_TIDEHL_RController | ✅ |
| ST_TIDEH_R | ST_TIDEH_RController | ✅ |
| ST_TIDE_R | ST_TIDE_RController | ✅ |
| XQKB_BPRP_B | XQKB_BPRP_BController | ✅ |
| XQKB_LIST | XQKB_LISTController | ✅ |
| ZHUANTI | ZhuanTIController | ✅ |
| ZHUANTI_TYPE | ZHUANTI_TYPEController | ✅ |
| ZHUANTI_TZ | Zhuanti_tzController | ✅ |

## MODE

| C# 服务 | Java Controller | 状态 |
|---|---|---|
| BDMS_PREDICT | BDMS_PREDICTController | ✅ |
| COMPUTELIST | COMPUTELISTController | ✅ |
| DD_AUTOMATIC | DD_AUTOMATICController | ✅ |
| DD_SOLUTION | DD_SOLUTIONController | ✅ |
| DD_SOLUTION_AUTO | DD_SOLUTION_AUTOController | ✅ |
| DD_SOLUTION_YS | DD_SOLUTION_YSController | ✅ |
| DataBasic | — | ⬜ |
| ES_FEATURES | ES_FEATURESController | ✅ |
| ES_JISUANZHAN | ES_JISUANZHANController | ✅ |
| ES_JISUANZHANPX | ES_JISUANZHANPXController | ✅ |
| ES_MBMANAGE | ES_MBMANAGEController | ✅ |
| ES_MODELFANGAN | ES_MODELFANGANController | ✅ |
| ES_MODELFANGANZHAN | ES_MODELFANGANZHANController | ✅ |
| ES_MODELGUANLIAN | ES_MODELGUANLIANController | ✅ |
| ES_MODELUSER | ES_MODELUSERController | ✅ |
| ES_PROFILE | ES_PROFILEController | ✅ |
| ES_QXSJZHAN | ES_QXSJZHANController | ✅ |
| ES_RAINFALL | ES_RAINFALLController | ✅ |
| ES_RAINFALL_TREE | ES_RAINFALL_TREEController | ✅ |
| ES_SLTONGJI | ES_SLTONGJIController | ✅ |
| ES_ZHANDIAN | ES_ZHANDIANController | ✅ |
| ES_ZHANDIANDATA | ES_ZHANDIANDATAController | ✅ |
| ES_ZHANDIANDATA_MODE | ES_ZHANDIANDATA_MODEController | ✅ |
| ES_ZHANDIANPX | ES_ZHANDIANPXController | ✅ |
| ES_ZHANDIANXS | ES_ZHANDIANXSController | ✅ |
| ES_ZHANGUANLIAN | ES_ZHANGUANLIANController | ✅ |
| HD_FLOWLINE | HD_FLOWLINEController | ✅ |
| MXDATA | — | ⬜ |
| MXDATAApi | — | ⬜ |
| PRO_WARNINGINFO | PRO_WarningInfoController | ✅ |
| SCHEME_TYPE | SCHEME_TYPEController | ✅ |
| SDE_AREA | SDE_AREAController | ✅ |
| SDE_AREA6HOUR | SDE_AREA6HOURController | ✅ |
| SDE_HDDM | SDE_HDDMController | ✅ |
| ST_ASTRONOMICALTIDE_B | St_AstronomicalTide_BController | ✅ |
| ST_ASTRONOMICALTIDE_R | ST_ASTRONOMICALTIDE_RController | ✅ |
| ST_HIGHLOWTIDE_R | ST_HIGHLOWTIDE_RController | ✅ |
| ST_RVFCCH_B | ST_RVFCCH_BController | ✅ |
| ST_STBPRP_B | ST_STBPRP_BController | ✅ |
| ST_STBPRP_B_STCD | ST_STBPRP_B_STCDController | ✅ |
| ST_STRVFCCH_SKB | ST_STRVFCCH_SKBController | ✅ |
| SYSDATA | — | ⬜ |

## PTZS

| C# 服务 | Java Controller | 状态 |
|---|---|---|
| PTZ | — | ⬜ |

## QXSJ

| C# 服务 | Java Controller | 状态 |
|---|---|---|
| TZGRIDDATA | TzgriddataController | ✅ |
| TZ_GRID | Tz_gridController | ✅ |
| TZ_NCFILE | Tz_ncfileController | ✅ |
| TZ_NCFILELIST | Tz_ncfilelistController | ✅ |
| TZ_WATERSHED | Tz_watershedController | ✅ |
| TZ_WATERSHEDDATA | Tz_watersheddataController | ✅ |
| TZ_WATERSHEDWG | Tz_watershedwgController | ✅ |

## SQTZ

| C# 服务 | Java Controller | 状态 |
|---|---|---|
| HY_STSC_A | — | ⬜ |

## STORAGE

| C# 服务 | Java Controller | 状态 |
|---|---|---|
| ST_ABILITYTOABSORBRAINFALL_B | — | ⬜ |
| ST_ABILITYTOABSORBRAINFALL_R | — | ⬜ |
| ST_WATERSTORAGE_B | ST_WATERSTORAGE_BController | ✅ |

## Typhoon

| C# 服务 | Java Controller | 状态 |
|---|---|---|
| SQLMAPOUTPUT | — | ⬜ |
| USER | ES_MODELUSERController | ✅ |
| ZJ_LAND | ZJ_LANDController | ✅ |
| ZJ_TF | ZJ_TFController | ✅ |
| ZJ_TFFL | ZJ_TFFLController | ✅ |
| ZJ_TFLSLJ | ZJ_TFLSLJController | ✅ |
| ZJ_TFPIC | ZJ_TFPICController | ✅ |
| ZJ_TFTH | ZJ_TFTHController | ✅ |
| ZJ_TFYBLJ | ZJ_TFYBLJController | ✅ |
| ZJ_XS | ZJ_XSController | ✅ |
| ZJ_XSYB | ZJ_XSYBController | ✅ |

## WATER

| C# 服务 | Java Controller | 状态 |
|---|---|---|
| DAYDB | — | ⬜ |
| HOURDB | — | ⬜ |
| JIANKONG | — | ⬜ |
| MONTHDB | — | ⬜ |
| P0GDATA | — | ⬜ |
| RTSQ | RTSQController | ✅ |
| ST_GATE_R | ST_GATE_RController | ✅ |
| ST_GATE_RNEW | ST_GATE_RNEWController | ✅ |
| ST_PPTN_R | ST_PPTN_RController | ✅ |
| ST_PSTAT_R | ST_PSTAT_RController | ✅ |
| ST_RVFCCH_B | ST_RVFCCH_BController | ✅ |
| ST_STBPRP_B | ST_STBPRP_BController | ✅ |
| ST_STBPRP_BDBZ | — | ⬜ |
| ST_STBPRP_B_STCD | ST_STBPRP_B_STCDController | ✅ |
| ST_TIDE_R | ST_TIDE_RController | ✅ |
| SYSDATA | — | ⬜ |

## iWebHW

| C# 服务 | Java Controller | 状态 |
|---|---|---|
| APP_STATION | — | ⬜ |
| APP_STPREV | — | ⬜ |
| APP_STVALUE | — | ⬜ |
| APP_USERRIGHT | — | ⬜ |

