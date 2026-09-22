package swzzmodeserver.workserver.controller.swzzflood;

import swzzmodeserver.tools.ResultUtils;
import swzzmodeserver.tools.ParamField;
import swzzmodeserver.tools.FieldIsValid;
import swzzmodeserver.tools.CommonUtills;
import swzzmodeserver.tools.FittingUtils;
import swzzmodeserver.workserver.data.swzzflood.ST_RAINSTORMFREQUENCY_RDBZSWZFData;
import swzzmodeserver.workserver.pojo.swzzflood.MultiplicationBYZSParam;
import swzzmodeserver.workserver.pojo.swzzflood.ST_RAINSTORMFREQUENCY_RDBZSWZFPojo;
import swzzmodeserver.workserver.pojo.swzzflood.ST_RAINSTORMFREQUENCY_RDBZSWZFSelParam;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import org.apache.commons.lang3.time.StopWatch;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;

@RestController("FloodST_RAINSTORMFREQUENCY_RDBZSWZFController")
@RequestMapping("/SWZZ_FLOOD_ST_RAINSTORMFREQUENCY_RDBZSWZF")
public class ST_RAINSTORMFREQUENCY_RDBZSWZFController {

    @Autowired
    private ST_RAINSTORMFREQUENCY_RDBZSWZFData data;

    @RequestMapping("/findResult")
    public ResultUtils selectList(@RequestBody ST_RAINSTORMFREQUENCY_RDBZSWZFSelParam param) {
        StopWatch watch = new StopWatch();
        watch.start();
        if (param.getPageIndex() != null && param.getPageSize() != null) {
            PageHelper.startPage(param.getPageIndex(), param.getPageSize());
            List<ST_RAINSTORMFREQUENCY_RDBZSWZFPojo> list = data.selectList(param);
            PageInfo<ST_RAINSTORMFREQUENCY_RDBZSWZFPojo> pageInfo = new PageInfo<>(list);
            watch.stop();
            if (pageInfo.getList().size() > 0) {
                return new ResultUtils<>(pageInfo.getList(), "操作成功", true, pageInfo.getTotal(), watch.getTime());
            } else {
                return new ResultUtils<>(pageInfo.getList(), "操作成功", false, pageInfo.getTotal(), watch.getTime());
            }
        }
        List<ST_RAINSTORMFREQUENCY_RDBZSWZFPojo> list = data.selectList(param);
        watch.stop();
        if (list.size() > 0) {
            return new ResultUtils<>(list, "操作成功", true, list.size(), watch.getTime());
        } else {
            return new ResultUtils<>(list, "操作成功", false, list.size(), watch.getTime());
        }
    }

    @RequestMapping("/add")
    public ResultUtils insertOne(@RequestBody ST_RAINSTORMFREQUENCY_RDBZSWZFPojo pojo) {
        StopWatch watch = new StopWatch();
        watch.start();
        Integer result = data.insertOne(pojo);
        watch.stop();
        if (result > 0) {
            return new ResultUtils<>(result, "操作成功", true, result, watch.getTime());
        } else {
            return new ResultUtils<>(result, "操作成功", false, result, watch.getTime());
        }
    }

    @RequestMapping("/modify")
    public ResultUtils upDateOne(@RequestBody ST_RAINSTORMFREQUENCY_RDBZSWZFPojo pojo) {
        StopWatch watch = new StopWatch();
        watch.start();
        Integer result = data.upDateOne(pojo);
        watch.stop();
        if (result > 0) {
            return new ResultUtils<>(result, "操作成功", true, result, watch.getTime());
        } else {
            return new ResultUtils<>(result, "操作成功", false, result, watch.getTime());
        }
    }

    @RequestMapping("/remove")
    public ResultUtils deleteOne(@RequestBody ST_RAINSTORMFREQUENCY_RDBZSWZFPojo pojo) {
        StopWatch watch = new StopWatch();
        watch.start();
        Integer result = data.deleteOne(pojo.getBYSTCD(), pojo.getBGTM(), pojo.getENDTM(), pojo.getSTCD());
        watch.stop();
        if (result > 0) {
            return new ResultUtils<>(result, "操作成功", true, result, watch.getTime());
        } else {
            return new ResultUtils<>(result, "操作成功", false, result, watch.getTime());
        }
    }

    @RequestMapping("/batchResult/{pattem}")
    public ResultUtils batchResult(@PathVariable("pattem") String pattem, @RequestBody List<ST_RAINSTORMFREQUENCY_RDBZSWZFPojo> bpPojo) {
        StopWatch watch = new StopWatch();
        watch.start();
        if (CommonUtills.isEmpty(FieldIsValid.getListColumnName(bpPojo, ST_RAINSTORMFREQUENCY_RDBZSWZFPojo.class)) || !FieldIsValid.isValid(pattem)) {
            watch.stop();
            return new ResultUtils<>(null, "存在非法字符", false, -1, watch.getTime());
        }
        Integer num = 0;
        int count = 80;
        int number = bpPojo.size() / count;
        if (bpPojo.size() % count != 0) {
            number = number + 1;
        }
        List<ST_RAINSTORMFREQUENCY_RDBZSWZFPojo> list = new ArrayList<>();
        for (int i = 0; i < number; i++) {
            if (i == number - 1) {
                list = bpPojo.subList(count * i, bpPojo.size());
            } else {
                list = bpPojo.subList(count * i, count * (i + 1));
            }
            if ("true".equals(pattem)) {
                num += data.updateALL(list);
            } else {
                num += data.insertALL(list);
            }
        }
        watch.stop();
        if (num > 0) {
            return new ResultUtils<>(num, "操作成功", true, num, watch.getTime());
        } else {
            return new ResultUtils<>(num, "操作成功", false, num, watch.getTime());
        }
    }

    @RequestMapping("/batchRemove")
    public ResultUtils batchRemove(@RequestBody List<ParamField> bpPojo) {
        StopWatch watch = new StopWatch();
        watch.start();
        if (CommonUtills.isEmpty(FieldIsValid.getListColumnName(bpPojo, ParamField.class))) {
            watch.stop();
            return new ResultUtils<>(null, "存在非法字符", false, -1, watch.getTime());
        }
        Integer num = 0;
        int count = 80;
        int number = bpPojo.size() / count;
        if (bpPojo.size() % count != 0) {
            number = number + 1;
        }
        List<ParamField> list = new ArrayList<>();
        for (int i = 0; i < number; i++) {
            if (i == number - 1) {
                list = bpPojo.subList(count * i, bpPojo.size());
            } else {
                list = bpPojo.subList(count * i, count * (i + 1));
            }
            num += data.deleteALL(list);
        }
        watch.stop();
        if (num > 0) {
            return new ResultUtils<>(num, "操作成功", true, num, watch.getTime());
        } else {
            return new ResultUtils<>(num, "操作成功", false, num, watch.getTime());
        }
    }

    /**
     * 矩阵乘法：最小二乘拟合二元多次曲线 + 二次拟合 R²
     * 返回 [a0, a1, ..., a[dimension], R2]
     */
    @RequestMapping("/MultiplicationBYZS")
    public ResultUtils multiplicationBYZS(@RequestBody MultiplicationBYZSParam param) {
        StopWatch watch = new StopWatch();
        watch.start();
        try {
            double[] arrX = param.getXSTR();
            double[] arrY = param.getYSTR();
            int length = param.getDATALENGTH();
            int dimension = param.getDIMENSION();
            double[] temp = FittingUtils.multiLine(arrX, arrY, length, dimension);
            double r2 = FittingUtils.quadraticR2(arrX, arrY);
            double[] temp2 = new double[temp.length + 1];
            System.arraycopy(temp, 0, temp2, 0, temp.length);
            temp2[temp.length] = r2;
            watch.stop();
            return new ResultUtils<>(temp2, "操作成功", true, temp2.length, watch.getTime());
        } catch (Exception e) {
            watch.stop();
            return new ResultUtils<>(null, "操作失败：" + e.getMessage(), false, -1, watch.getTime());
        }
    }
}
