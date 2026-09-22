package swzzmodeserver.workserver.controller.swzzrtsq;

import swzzmodeserver.tools.ResultUtils;
import swzzmodeserver.workserver.data.swzzrtsq.ST_STBPRP_B_TREEData;
import swzzmodeserver.workserver.data.swzzrtsq.ST_STBPRP_B_QUData;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_STBPRP_B_TREEPojo;
import swzzmodeserver.workserver.pojo.swzzrtsq.ST_STBPRP_B_QUPojo;
import swzzmodeserver.workserver.server.swzzrtsq.ST_STBPRP_B_TREEServer;
import swzzmodeserver.tools.ColumnName;
import org.apache.commons.lang3.time.StopWatch;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 菜单测试接口
 */

@RestController
@RequestMapping("/SWZZ_RTSQ_ST_STBPRP_B_TREE")
public class ST_STBPRP_B_TREEController {
    @Autowired
    private ST_STBPRP_B_TREEServer stStbprpBTreeServer;
    @Autowired
    private ST_STBPRP_B_TREEData data;
    @Autowired
    private ST_STBPRP_B_QUData quData;

    @RequestMapping("/selectMenu")
    public ResultUtils selectMenu(@RequestBody ColumnName param){
        StopWatch watch = new StopWatch();
        watch.start();
        String pid = "-1",pathname = "";
        if(null != param.getPid()){
            pid = param.getPid();
        }
        if(null != param.getPathname()){
            pathname = param.getPathname();
        }
//        List<ST_STBPRP_B_TREEPojo> treeList = stStbprpBTreeServer.selectMenu(pathname);
        List<ST_STBPRP_B_TREEPojo> treeList = stStbprpBTreeServer.selectMenu(pathname,pid);
        watch.stop();

        if(treeList.size() > 0){
            return new ResultUtils<>(treeList, "操作成功",true ,treeList.size(),watch.getTime());
        }else {
            return new ResultUtils<>(treeList, "操作成功",false,treeList.size(),watch.getTime());
        }
    }
    //传 pid -> 查一层 TREE 节点（父）+ 其下 ST_STBPRP_B_QU 站点（子），平铺返回
    @RequestMapping("/selectMenuWithStation")
    public ResultUtils selectMenuWithStation(@RequestBody ColumnName param){
        StopWatch watch = new StopWatch();
        watch.start();
        String pid = "";
        if(null != param.getPid()){
            pid = param.getPid();
        }

        List<ST_STBPRP_B_TREEPojo> result = new ArrayList<>();
        if(!"".equals(pid)){
            // 1. 一层树节点（父）
            ST_STBPRP_B_TREEPojo tParam = new ST_STBPRP_B_TREEPojo();
            tParam.setPID(pid);
            List<ST_STBPRP_B_TREEPojo> treeList = data.selectList(tParam);

            // 2. 这些节点下的站点（子）
            List<String> ids = new ArrayList<>();
            for(ST_STBPRP_B_TREEPojo t : treeList){
                if(null != t.getID()){
                    ids.add(t.getID());
                }
            }
            List<ST_STBPRP_B_QUPojo> quList = new ArrayList<>();
            if(ids.size() > 0){
                quList = quData.queryList(null, null, null, ids);
            }

            // 3. 组装平铺：父节点 + 其下站点
            for(ST_STBPRP_B_TREEPojo t : treeList){
                result.add(t);
                for(ST_STBPRP_B_QUPojo qu : quList){
                    if(t.getID().equals(qu.getPID())){
                        ST_STBPRP_B_TREEPojo node = new ST_STBPRP_B_TREEPojo();
                        node.setID(qu.getSTCD());
                        node.setPID(qu.getPID());
                        node.setTITLE(qu.getSTNM());
                        node.setORDERBYID(qu.getORDERBYID());
                        result.add(node);
                    }
                }
            }
        }
        watch.stop();

        if(result.size() > 0){
            return new ResultUtils<>(result, "操作成功",true ,result.size(),watch.getTime());
        }else {
            return new ResultUtils<>(result, "操作成功",false,result.size(),watch.getTime());
        }
    }

    //传 pid（逗号分隔）：以第一个 pid 为主，取同时存在于其它 pid 下的站点（交集），平铺返回
    @RequestMapping("/selectMenuWithStationDuo")
    public ResultUtils selectMenuWithStationDuo(@RequestBody ColumnName param){
        StopWatch watch = new StopWatch();
        watch.start();
        String pid = "";
        if(null != param.getPid()){
            pid = param.getPid();
        }

        List<ST_STBPRP_B_TREEPojo> result = new ArrayList<>();
        if(!"".equals(pid)){
            List<String> pidArr = Arrays.asList(pid.split(","));
            String mainPid = pidArr.get(0);

            // 主 pid 的子树节点 + 站点
            List<ST_STBPRP_B_TREEPojo> treeList = stStbprpBTreeServer.selectSubtreeFlat(mainPid);
            List<String> ids = new ArrayList<>();
            for(ST_STBPRP_B_TREEPojo t : treeList){
                if(null != t.getID()){
                    ids.add(t.getID());
                }
            }
            List<ST_STBPRP_B_QUPojo> quList = ids.isEmpty() ? new ArrayList<>() : quData.queryList(null, null, null, ids);

            // 站点必须同时存在于其它 pid 下（取交集）
            for(int i = 1; i < pidArr.size(); i++){
                List<ST_STBPRP_B_TREEPojo> sub = stStbprpBTreeServer.selectSubtreeFlat(pidArr.get(i));
                List<String> subIds = new ArrayList<>();
                for(ST_STBPRP_B_TREEPojo t : sub){
                    if(null != t.getID()){
                        subIds.add(t.getID());
                    }
                }
                List<ST_STBPRP_B_QUPojo> subQu = subIds.isEmpty() ? new ArrayList<>() : quData.queryList(null, null, null, subIds);
                Set<String> stcdSet = new HashSet<>();
                for(ST_STBPRP_B_QUPojo q : subQu){
                    if(null != q.getSTCD()){
                        stcdSet.add(q.getSTCD());
                    }
                }
                List<ST_STBPRP_B_QUPojo> filtered = new ArrayList<>();
                for(ST_STBPRP_B_QUPojo q : quList){
                    if(stcdSet.contains(q.getSTCD())){
                        filtered.add(q);
                    }
                }
                quList = filtered;
            }

            // 平铺：有站点的节点 + 其下站点
            for(ST_STBPRP_B_TREEPojo t : treeList){
                List<ST_STBPRP_B_QUPojo> matched = new ArrayList<>();
                for(ST_STBPRP_B_QUPojo qu : quList){
                    if(t.getID().equals(qu.getPID())){
                        matched.add(qu);
                    }
                }
                if(matched.size() > 0){
                    result.add(t);
                    for(ST_STBPRP_B_QUPojo qu : matched){
                        ST_STBPRP_B_TREEPojo node = new ST_STBPRP_B_TREEPojo();
                        node.setID(qu.getSTCD());
                        node.setPID(qu.getPID());
                        node.setTITLE(qu.getSTNM());
                        node.setORDERBYID(qu.getORDERBYID());
                        result.add(node);
                    }
                }
            }
        }
        watch.stop();

        if(result.size() > 0){
            return new ResultUtils<>(result, "操作成功",true ,result.size(),watch.getTime());
        }else {
            return new ResultUtils<>(result, "操作成功",false,result.size(),watch.getTime());
        }
    }

    @RequestMapping("/findResult")
    public ResultUtils selectList(@RequestBody ST_STBPRP_B_TREEPojo param){
        StopWatch watch = new StopWatch();
        watch.start();
        List<ST_STBPRP_B_TREEPojo> treeList = data.selectList(param);
        watch.stop();
        if(treeList.size() > 0){
            return new ResultUtils<>(treeList, "操作成功",true ,treeList.size(),watch.getTime());
        }else {
            return new ResultUtils<>(treeList, "操作成功",false,treeList.size(),watch.getTime());
        }
    }
    @RequestMapping("/add")
    public ResultUtils insertOne(@RequestBody ST_STBPRP_B_TREEPojo stStbprpBTreePojo){
        StopWatch watch = new StopWatch();
        watch.start();
        Integer integer = data.insertOne(stStbprpBTreePojo);
        watch.stop();
        if(integer > 0){
            return new ResultUtils<>(integer, "操作成功",true, integer,watch.getTime());
        }else {
            return new ResultUtils<>(integer, "操作成功",false, integer,watch.getTime());
        }
    }
    @RequestMapping("/modify")
    public ResultUtils upDateOne(@RequestBody ST_STBPRP_B_TREEPojo stStbprpBTreePojo){
        StopWatch watch = new StopWatch();
        watch.start();
        Integer integer = data.upDateOne(stStbprpBTreePojo);
        watch.stop();
        if(integer > 0){
            return new ResultUtils<>(integer, "操作成功",true, integer,watch.getTime());
        }else {
            return new ResultUtils<>(integer, "操作成功",false, integer,watch.getTime());
        }
    }
    @RequestMapping("/remove")
    public ResultUtils deleteOne(@RequestBody ColumnName param){
        StopWatch watch = new StopWatch();
        watch.start();
        String id = "";
        Integer integer = 0;
        if(null != param.getStcd() && "" != param.getId()){
            id = param.getStcd();
            integer = data.deleteOne(id);
        }

        watch.stop();
        if(integer > 0){
            return new ResultUtils<>(integer, "操作成功",true, integer,watch.getTime());
        }else {
            return new ResultUtils<>(integer, "操作成功",false, integer,watch.getTime());
        }
    }
}
