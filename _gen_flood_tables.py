# -*- coding: utf-8 -*-
import re, os

TABLES = [
 'ST_RAINFREQUENCY_R',
]

C_BASE = r'D:/项目/上海水文/Project/SWZZSqlService/Model/Types/FloodTideData'
J_MAIN = r'd:/项目/上海水文/苏州河/Web/SWZZServiceSzh/src/main'
PKG_POJO = 'swzzmodeserver.workserver.pojo.swzzflood'
PKG_DATA = 'swzzmodeserver.workserver.data.swzzflood'
PKG_CTRL = 'swzzmodeserver.workserver.controller.swzzflood'

CODE_STR = {'FLAG','TYPE','RTYPE','DTYPE','DATATYPE','ISIN','WTH','STTP','IDENT','ZHANID','TCD','STYPE','TYPEID'}

EXTRA_DESC = {
    'MY_FLOOD': {'ID':'主键','STM':'开始时间','ETM':'结束时间','NOTE':'备注','TYPEID':'类型编号','YEAR':'年份'},
    'ZHUANTI_TYPE': {'FZID':'分组编号','FZNAME':'分组名称','FLAG':'标志','NOTE':'备注','IDENT':'标识'},
    'ND_PPTN_R': {'WTH':'天气现象','ISIN':'是否插补，1表示插补','INSTCD':'插补用到的站码'},
    'ND_PPTN_RHOUR': {'WTH':'天气现象','ISIN':'是否插补，1表示插补','INSTCD':'插补用到的站码'},
    'ST_RAINFREQUENCY_R': {'STNM':'站名','EX':'均值','CV':'变差系数','CVCS':'Cs/Cv 比值'},
}

def java_type(t):
    return {'string':'String','System.DateTime':'String','System.Decimal':'Double','System.Int32':'Integer'}[t]

RAIN_FIELDS = {'PDR','DYP','INTV','MYDAVW','SDRP','RLEVEL','AREA'}

def dm_type(name, t):
    if t == 'string':
        if 'STCD' in name or name.endswith('ID') or name in CODE_STR:
            return 'VARCHAR(20)'
        return 'VARCHAR(200)'
    if t == 'System.DateTime':
        return 'TIMESTAMP'
    if t == 'System.Decimal':
        if name in ('LGTD','LTTD'):
            return 'DECIMAL(9,6)'
        if 'DRP' in name or name in RAIN_FIELDS:
            return 'DECIMAL(5,1)'
        return 'DECIMAL(7,3)'
    if t == 'System.Int32':
        return 'INT'
    return 'VARCHAR(200)'

def parse(path):
    raw = open(path, 'rb').read()
    text = None
    for enc in ('utf-8-sig', 'gbk', 'utf-8'):
        try:
            text = raw.decode(enc)
            break
        except UnicodeDecodeError:
            continue
    if text is None:
        text = raw.decode('utf-8', errors='ignore')
    fields = []
    for m in re.finditer(r'public\s+(?:Nullable<([^>]+)>|(\w+))\s+(\w+)\s*\{\s*get;\s*set;\s*\}', text):
        t = m.group(1) or m.group(2)
        name = m.group(3)
        before = text[:m.start()]
        dm = re.findall(r'\[Description\("([^"]*)"\)\]', before)
        desc = dm[-1] if dm else ''
        seg = before.rsplit('{ get; set; }', 1)[-1]
        key = '[Key]' in seg
        fields.append({'name':name, 'type':t, 'desc':desc, 'key':key})
    return fields

def gen_pojo(t, fields):
    L = [f'package {PKG_POJO};', '', 'import lombok.Data;', 'import org.springframework.stereotype.Component;', '',
         '@Component', '@Data', f'public class {t}Pojo {{']
    for f in fields:
        c = f['desc'] if f['desc'] else f['name']
        L.append(f'    private {java_type(f["type"])} {f["name"]};  // {c}')
    L.append('}')
    return '\n'.join(L) + '\n'

def gen_data(t, fields):
    keys = [f for f in fields if f['key']]
    L = [f'package {PKG_DATA};', '', f'import {PKG_POJO}.{t}Pojo;', 'import swzzmodeserver.tools.ParamField;',
         'import org.apache.ibatis.annotations.Mapper;', 'import org.apache.ibatis.annotations.Param;', '',
         'import java.util.List;', '', '@Mapper', f'public interface {t}Data {{', '']
    L.append('    List<%sPojo> selectList(@Param(value = "key") String key);' % t)
    L.append('')
    args = ', '.join(f'@Param(value = "{f["name"]}") {java_type(f["type"])} {f["name"]}' for f in keys)
    L.append(f'    {t}Pojo selectOne({args});')
    L.append('')
    L.append(f'    Integer insertOne({t}Pojo pojo);')
    L.append('')
    L.append(f'    Integer upDateOne({t}Pojo pojo);')
    L.append('')
    L.append(f'    Integer deleteOne({args});')
    L.append('')
    L.append(f'    Integer insertALL(@Param(value = "bpPojo") List<{t}Pojo> bpPojo);')
    L.append('')
    L.append(f'    Integer updateALL(@Param(value = "bpPojo") List<{t}Pojo> bpPojo);')
    L.append('')
    L.append('    Integer deleteALL(@Param(value = "bpPojo") List<ParamField> bpPojo);')
    L.append('}')
    return '\n'.join(L) + '\n'

def gen_mapper(t, fields):
    keys = [f for f in fields if f['key']]
    nonkeys = [f for f in fields if not f['key']]
    strs = [f for f in fields if f['type'] == 'string']
    rt = f'{PKG_POJO}.{t}Pojo'
    L = ['<?xml version="1.0" encoding="UTF-8" ?>',
         '<!DOCTYPE mapper PUBLIC "-//mybatis.org//DTD Mapper 3.0//EN" "http://mybatis.org/dtd/mybatis-3-mapper.dtd" >',
         f'<mapper namespace="{PKG_DATA}.{t}Data">']
    # selectList
    L.append(f'    <select id="selectList" resultType="{rt}">')
    L.append(f'        select * from {t}')
    L.append('        <where>')
    L.append('            <if test="key != null and key != \'\'">')
    if strs:
        like = ' or '.join(f"{f['name']} like '%' || #{{key}} || '%'" for f in strs)
        L.append(f'                and ({like})')
    L.append('            </if>')
    L.append('        </where>')
    L.append('    </select>')
    # selectOne
    L.append(f'    <select id="selectOne" resultType="{rt}">')
    L.append(f'        select * from {t}')
    L.append('        where ' + ' and '.join(f'{f["name"]} = #{{{f["name"]}}}' for f in keys))
    L.append('    </select>')
    # insertOne
    L.append('    <insert id="insertOne">')
    L.append(f'        insert into {t}')
    L.append('        <trim prefix="(" suffix=")" suffixOverrides=",">')
    for f in fields:
        if f['type'] == 'string':
            L.append(f'            <if test="{f["name"]} != null and {f["name"]} != \'\'">')
        else:
            L.append(f'            <if test="{f["name"]} != null">')
        L.append(f'                {f["name"]},')
        L.append('            </if>')
    L.append('        </trim>')
    L.append('        <trim prefix="values (" suffix=")" suffixOverrides=",">')
    for f in fields:
        if f['type'] == 'string':
            L.append(f'            <if test="{f["name"]} != null and {f["name"]} != \'\'">')
        else:
            L.append(f'            <if test="{f["name"]} != null">')
        L.append(f'                #{{{f["name"]}}},')
        L.append('            </if>')
    L.append('        </trim>')
    L.append('    </insert>')
    # upDateOne
    L.append('    <update id="upDateOne">')
    L.append(f'        update {t}')
    L.append('        <set>')
    for f in nonkeys:
        if f['type'] == 'string':
            L.append(f'            <if test="{f["name"]} != null and {f["name"]} != \'\'">')
        else:
            L.append(f'            <if test="{f["name"]} != null">')
        L.append(f'                {f["name"]} = #{{{f["name"]}}},')
        L.append('            </if>')
    L.append('        </set>')
    L.append('        where ' + ' and '.join(f'{f["name"]} = #{{{f["name"]}}}' for f in keys))
    L.append('    </update>')
    # deleteOne
    L.append('    <delete id="deleteOne">')
    L.append(f'        delete from {t} where ' + ' and '.join(f'{f["name"]} = #{{{f["name"]}}}' for f in keys))
    L.append('    </delete>')
    # insertALL
    L.append(f'    <insert id="insertALL" parameterType="{rt}">')
    L.append(f'        insert into {t}(')
    L.append('            ' + ',\n            '.join(f['name'] for f in fields))
    L.append('            ) values')
    L.append('        <foreach collection="bpPojo" item="obj" separator=",">')
    L.append('            (')
    L.append('            ' + ',\n            '.join(f'#{{obj.{f["name"]}}}' for f in fields))
    L.append('            )')
    L.append('        </foreach>')
    L.append('    </insert>')
    # updateALL
    L.append('    <update id="updateALL" parameterType="list">')
    L.append('        <foreach collection="bpPojo" open="begin" close=";end;" item="obj" separator=";">')
    L.append(f'            update {t}')
    L.append('            <set>')
    for f in nonkeys:
        if f['type'] == 'string':
            L.append(f'                <if test="obj.{f["name"]} != null and obj.{f["name"]} != \'\'">')
        else:
            L.append(f'                <if test="obj.{f["name"]} != null">')
        L.append(f'                    {f["name"]} = #{{obj.{f["name"]}}},')
        L.append('                </if>')
    L.append('            </set>')
    L.append('            where ' + ' and '.join(f'{f["name"]} = #{{obj.{f["name"]}}}' for f in keys))
    L.append('        </foreach>')
    L.append('    </update>')
    # deleteALL
    L.append('    <delete id="deleteALL" parameterType="list">')
    L.append(f'        delete from {t} where')
    L.append('        <foreach collection="bpPojo" item="item" separator="or">')
    conds = []
    kid = 0
    for f in keys:
        if f['name'] == 'STCD':
            p = 'stcd'
        else:
            kid += 1
            p = f'kID{kid}'
        conds.append(f'{f["name"]} = #{{item.{p}}}')
    L.append('            (' + ' and '.join(conds) + ')')
    L.append('        </foreach>')
    L.append('    </delete>')
    L.append('</mapper>')
    return '\n'.join(L) + '\n'

def gen_ctrl(t, fields):
    keys = [f for f in fields if f['key']]
    # remove 取主键字段：第一个主键若 STCD 用 stcd，否则用 kID 映射
    L = [f'package {PKG_CTRL};', '',
         'import swzzmodeserver.tools.ColumnName;', 'import swzzmodeserver.tools.ResultUtils;',
         'import swzzmodeserver.tools.ParamField;', 'import swzzmodeserver.tools.FieldIsValid;',
         'import swzzmodeserver.tools.CommonUtills;',
         f'import {PKG_DATA}.{t}Data;', f'import {PKG_POJO}.{t}Pojo;',
         'import org.apache.commons.lang3.time.StopWatch;', 'import org.springframework.beans.factory.annotation.Autowired;',
         'import org.springframework.web.bind.annotation.PathVariable;', 'import org.springframework.web.bind.annotation.RequestBody;',
         'import org.springframework.web.bind.annotation.RequestMapping;', 'import org.springframework.web.bind.annotation.RestController;',
         '', 'import java.util.ArrayList;', 'import java.util.List;', '',
         f'@RestController("Flood{t}Controller")', f'@RequestMapping("/SWZZ_FLOOD_{t}")',
         f'public class {t}Controller {{', '',
         '    @Autowired', f'    private {t}Data data;', '']
    # findResult
    L.append('    @RequestMapping("/findResult")')
    L.append('    public ResultUtils selectList(@RequestBody ColumnName param) {')
    L.append('        StopWatch watch = new StopWatch();')
    L.append('        watch.start();')
    L.append('        String key = param.getKey();')
    L.append(f'        List<{t}Pojo> list = data.selectList(key);')
    L.append('        watch.stop();')
    L.append('        if (list.size() > 0) {')
    L.append('            return new ResultUtils<>(list, "操作成功", true, list.size(), watch.getTime());')
    L.append('        } else {')
    L.append('            return new ResultUtils<>(list, "操作成功", false, list.size(), watch.getTime());')
    L.append('        }')
    L.append('    }')
    # add
    L.append('')
    L.append('    @RequestMapping("/add")')
    L.append(f'    public ResultUtils insertOne(@RequestBody {t}Pojo pojo) {{')
    L.append('        StopWatch watch = new StopWatch();')
    L.append('        watch.start();')
    L.append('        Integer result = data.insertOne(pojo);')
    L.append('        watch.stop();')
    L.append('        if (result > 0) {')
    L.append('            return new ResultUtils<>(result, "操作成功", true, result, watch.getTime());')
    L.append('        } else {')
    L.append('            return new ResultUtils<>(result, "操作成功", false, result, watch.getTime());')
    L.append('        }')
    L.append('    }')
    # modify
    L.append('')
    L.append('    @RequestMapping("/modify")')
    L.append(f'    public ResultUtils upDateOne(@RequestBody {t}Pojo pojo) {{')
    L.append('        StopWatch watch = new StopWatch();')
    L.append('        watch.start();')
    L.append('        Integer result = data.upDateOne(pojo);')
    L.append('        watch.stop();')
    L.append('        if (result > 0) {')
    L.append('            return new ResultUtils<>(result, "操作成功", true, result, watch.getTime());')
    L.append('        } else {')
    L.append('            return new ResultUtils<>(result, "操作成功", false, result, watch.getTime());')
    L.append('        }')
    L.append('    }')
    # remove
    L.append('')
    L.append('    @RequestMapping("/remove")')
    L.append(f'    public ResultUtils deleteOne(@RequestBody {t}Pojo pojo) {{')
    L.append('        StopWatch watch = new StopWatch();')
    L.append('        watch.start();')
    getters = ', '.join(f'pojo.get{f["name"]}()' for f in keys)
    L.append(f'        Integer result = data.deleteOne({getters});')
    L.append('        watch.stop();')
    L.append('        if (result > 0) {')
    L.append('            return new ResultUtils<>(result, "操作成功", true, result, watch.getTime());')
    L.append('        } else {')
    L.append('            return new ResultUtils<>(result, "操作成功", false, result, watch.getTime());')
    L.append('        }')
    L.append('    }')
    # batchResult
    L.append('')
    L.append('    @RequestMapping("/batchResult/{pattem}")')
    L.append(f'    public ResultUtils batchResult(@PathVariable("pattem") String pattem, @RequestBody List<{t}Pojo> bpPojo) {{')
    L.append('        StopWatch watch = new StopWatch();')
    L.append('        watch.start();')
    L.append(f'        if (CommonUtills.isEmpty(FieldIsValid.getListColumnName(bpPojo, {t}Pojo.class)) || !FieldIsValid.isValid(pattem)) {{')
    L.append('            watch.stop();')
    L.append('            return new ResultUtils<>(null, "存在非法字符", false, -1, watch.getTime());')
    L.append('        }')
    L.append('        Integer num = 0;')
    L.append('        int count = 80;')
    L.append('        int number = bpPojo.size() / count;')
    L.append('        if (bpPojo.size() % count != 0) {')
    L.append('            number = number + 1;')
    L.append('        }')
    L.append(f'        List<{t}Pojo> list = new ArrayList<>();')
    L.append('        for (int i = 0; i < number; i++) {')
    L.append('            if (i == number - 1) {')
    L.append('                list = bpPojo.subList(count * i, bpPojo.size());')
    L.append('            } else {')
    L.append('                list = bpPojo.subList(count * i, count * (i + 1));')
    L.append('            }')
    L.append('            if ("true".equals(pattem)) {')
    L.append('                num += data.updateALL(list);')
    L.append('            } else {')
    L.append('                num += data.insertALL(list);')
    L.append('            }')
    L.append('        }')
    L.append('        watch.stop();')
    L.append('        if (num > 0) {')
    L.append('            return new ResultUtils<>(num, "操作成功", true, num, watch.getTime());')
    L.append('        } else {')
    L.append('            return new ResultUtils<>(num, "操作成功", false, num, watch.getTime());')
    L.append('        }')
    L.append('    }')
    # batchRemove
    L.append('')
    L.append('    @RequestMapping("/batchRemove")')
    L.append('    public ResultUtils batchRemove(@RequestBody List<ParamField> bpPojo) {')
    L.append('        StopWatch watch = new StopWatch();')
    L.append('        watch.start();')
    L.append('        if (CommonUtills.isEmpty(FieldIsValid.getListColumnName(bpPojo, ParamField.class))) {')
    L.append('            watch.stop();')
    L.append('            return new ResultUtils<>(null, "存在非法字符", false, -1, watch.getTime());')
    L.append('        }')
    L.append('        Integer num = 0;')
    L.append('        int count = 80;')
    L.append('        int number = bpPojo.size() / count;')
    L.append('        if (bpPojo.size() % count != 0) {')
    L.append('            number = number + 1;')
    L.append('        }')
    L.append('        List<ParamField> list = new ArrayList<>();')
    L.append('        for (int i = 0; i < number; i++) {')
    L.append('            if (i == number - 1) {')
    L.append('                list = bpPojo.subList(count * i, bpPojo.size());')
    L.append('            } else {')
    L.append('                list = bpPojo.subList(count * i, count * (i + 1));')
    L.append('            }')
    L.append('            num += data.deleteALL(list);')
    L.append('        }')
    L.append('        watch.stop();')
    L.append('        if (num > 0) {')
    L.append('            return new ResultUtils<>(num, "操作成功", true, num, watch.getTime());')
    L.append('        } else {')
    L.append('            return new ResultUtils<>(num, "操作成功", false, num, watch.getTime());')
    L.append('        }')
    L.append('    }')
    L.append('}')
    return '\n'.join(L) + '\n'

def gen_sql(t, fields):
    L = [f'-- =====================================================================',
         f'-- {t} 表（达梦 DM）',
         f'-- 对应 C# 实体 Model/Types/FloodTideData/{t}.cs',
         f'-- =====================================================================',
         f'CREATE TABLE "{t}" (']
    rows = []
    for f in fields:
        null = 'NOT NULL' if f['key'] else ''
        d = f['desc'] if f['desc'] else f['name']
        rows.append(f'  "{f["name"]}"  {dm_type(f["name"], f["type"]):<12} {null}  COMMENT \'{d}\'')
    keys = [f['name'] for f in fields if f['key']]
    body = ',\n'.join(rows)
    if keys:
        body += ',\n  PRIMARY KEY (' + ', '.join(f'"{k}"' for k in keys) + ')'
    L.append(body)
    L.append(');')
    L.append('')
    L.append(f'COMMENT ON TABLE "{t}" IS \'{t}\';')
    return '\n'.join(L) + '\n'

count = 0
sql_parts = []
for t in TABLES:
    path = f'{C_BASE}/{t}.cs'
    if not os.path.exists(path):
        print(f'[跳过] 缺文件 {path}')
        continue
    fields = parse(path)
    if not fields:
        print(f'[跳过] 解析为空 {t}')
        continue
    if t in EXTRA_DESC:
        for f in fields:
            if not f['desc'] or f['desc'] == f['name']:
                f['desc'] = EXTRA_DESC[t].get(f['name'], f['desc'])
    pojo = os.path.join(J_MAIN, 'java/swzzmodeserver/workserver/pojo/swzzflood', f'{t}Pojo.java')
    data = os.path.join(J_MAIN, 'java/swzzmodeserver/workserver/data/swzzflood', f'{t}Data.java')
    mapper = os.path.join(J_MAIN, 'resources/mapper/work/swzzflood', f'{t}Mapper.xml')
    ctrl = os.path.join(J_MAIN, 'java/swzzmodeserver/workserver/controller/swzzflood', f'{t}Controller.java')
    open(pojo, 'w', encoding='utf-8').write(gen_pojo(t, fields))
    open(data, 'w', encoding='utf-8').write(gen_data(t, fields))
    open(mapper, 'w', encoding='utf-8').write(gen_mapper(t, fields))
    open(ctrl, 'w', encoding='utf-8').write(gen_ctrl(t, fields))
    sql_parts.append(gen_sql(t, fields))
    count += 1
    print(f'[OK] {t} ({len(fields)}字段)')

merged_sql = os.path.join(J_MAIN, 'resources/sql', 'flood_rainfrequency_tables.sql')
open(merged_sql, 'w', encoding='utf-8').write('\n'.join(sql_parts))
print(f'\n完成：{count} 张表，四件套 {count*4} 个文件 + 建表SQL合并为 1 个文件')
