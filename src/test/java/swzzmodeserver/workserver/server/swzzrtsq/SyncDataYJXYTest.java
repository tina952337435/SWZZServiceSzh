package swzzmodeserver.workserver.server.swzzrtsq;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.test.util.ReflectionTestUtils;
import swzzmodeserver.workserver.data.swzzdata.EmergencyResponseInfoData;
import swzzmodeserver.workserver.data.zongzhan.ZongzhanYjxyData;
import swzzmodeserver.workserver.pojo.swzzdata.EmergencyResponseInfoPojo;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 应急响应同步（SyncDataYJXY）映射逻辑单测。
 * 不依赖任何数据库，只验证「视图 Map → EmergencyResponseInfoPojo」字段映射正确，
 * 特别覆盖区级 START_TIME←RESPONSETIME、以及 FBSJ/EARLY_WARNING_NUM 缺失为 NULL 的场景。
 *
 * <p>注：项目 Spring Boot 2.1.7 的 starter-test 仅含 mockito-core，无 mockito-junit-jupiter，
 * 故不用 {@code @ExtendWith(MockitoExtension.class)}，改用手动 initMocks。</p>
 */
class SyncDataYJXYTest {

    @InjectMocks
    TongbuServer tongbuServer;

    @Mock
    ZongzhanYjxyData zongzhanYjxyData;

    @Mock
    EmergencyResponseInfoData emergencyResponseInfoData;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.initMocks(this);
        // 避免 javalog 写日志时 filePathName 为 null 产生脏目录
        ReflectionTestUtils.setField(tongbuServer, "filePathName", "target/test-log");
    }

    @Test
    void mappingIsCorrect() {
        // 市级视图数据（字段齐全）
        Map<String, Object> sj = new LinkedHashMap<>();
        sj.put("ID", "TEST_SJ_001");
        sj.put("START_TIME", "2026-09-24 10:00:00");
        sj.put("YJD_NUMBER", "SJ-2026-001");
        sj.put("SIGNAL_STAGE", "启动");
        sj.put("SIGNAL_LEVEL", "Ⅱ级");
        sj.put("SIGNAL_CATEGORY", "橙色");
        sj.put("EARLY_WARNING_NUM", 1);
        sj.put("TITLE", "测试市级标题");
        sj.put("CONTENT", "测试市级内容");
        sj.put("QXTYJ_DATE", "2026-09-24 09:00:00");

        // 区级视图数据（真实视图没有 EARLY_WARNING_NUM 和 FBSJ）
        Map<String, Object> qj = new LinkedHashMap<>();
        qj.put("ID", "TEST_QJ_001");
        qj.put("RESPONSETIME", "2026-09-24 10:05:00");
        qj.put("SYJ_NUMBER", "SJ-2026-001");
        qj.put("XY_TYPE", "启动");
        qj.put("SIGNAL_LEVEL", "Ⅲ级");
        qj.put("SIGNAL_CATEGORY", "黄色");
        qj.put("QYJ_NUMBER", "QJ-2026-001");
        qj.put("FB_DETAIL", "测试区级内容");
        qj.put("DEPTWX", "浦东新区");
        qj.put("XY_DW", "浦东新区防汛办");

        when(zongzhanYjxyData.selectSJYJXYCurrent()).thenReturn(Arrays.asList(sj));
        when(zongzhanYjxyData.selectQJYJXYCurrent()).thenReturn(Arrays.asList(qj));
        // 库中不存在 → 全部加入
        when(emergencyResponseInfoData.selectList(any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(new ArrayList<>());
        when(emergencyResponseInfoData.insertAll(anyList())).thenReturn(2);

        tongbuServer.SyncDataYJXY();

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<EmergencyResponseInfoPojo>> captor =
                ArgumentCaptor.forClass(List.class);
        verify(emergencyResponseInfoData, times(2)).insertAll(captor.capture());
        List<EmergencyResponseInfoPojo> inserted = captor.getAllValues().stream()
                .flatMap(List::stream)
                .collect(Collectors.toList());
        assertEquals(2, inserted.size());

        EmergencyResponseInfoPojo s = inserted.stream()
                .filter(p -> "TEST_SJ_001".equals(p.getID())).findFirst().get();
        assertEquals("2026-09-24 10:00:00", s.getSTART_TIME());
        assertEquals("市级", s.getDEPTWX());
        assertEquals("市防汛办", s.getXY_DW());
        assertEquals("SJ-2026-001", s.getYJD_NUMBER());
        assertEquals(Integer.valueOf(1), s.getEARLY_WARNING_NUM());
        assertEquals("测试市级标题", s.getTITLE());
        assertEquals("测试市级内容", s.getCONTENT());
        assertEquals("2026-09-24 09:00:00", s.getQXTYJ_DATE());

        EmergencyResponseInfoPojo q = inserted.stream()
                .filter(p -> "TEST_QJ_001".equals(p.getID())).findFirst().get();
        assertEquals("2026-09-24 10:05:00", q.getSTART_TIME()); // RESPONSETIME → START_TIME
        assertEquals("浦东新区", q.getDEPTWX());
        assertEquals("浦东新区防汛办", q.getXY_DW());
        assertEquals("QJ-2026-001", q.getTITLE());              // QYJ_NUMBER → TITLE
        assertEquals("测试区级内容", q.getCONTENT());            // FB_DETAIL → CONTENT
        assertNull(q.getQXTYJ_DATE());        // 视图无 FBSJ
        assertNull(q.getEARLY_WARNING_NUM()); // 视图无 EARLY_WARNING_NUM
    }
}
