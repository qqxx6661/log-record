package cn.monitor4all.logRecord.springboot.test;


import cn.monitor4all.logRecord.annotation.OperationLog;
import cn.monitor4all.logRecord.bean.DiffFieldDTO;
import cn.monitor4all.logRecord.bean.LogDTO;
import cn.monitor4all.logRecord.bean.LogRequest;
import cn.monitor4all.logRecord.context.LogRecordContext;
import cn.monitor4all.logRecord.springboot.LogRecordAutoConfiguration;
import cn.monitor4all.logRecord.springboot.test.bean.TestUser;
import cn.monitor4all.logRecord.springboot.test.bean.diff.nested.TestDiffUserParam;
import cn.monitor4all.logRecord.springboot.test.service.OperationLogCustomLogGetService;
import cn.monitor4all.logRecord.springboot.test.service.OperatorIdGetService;
import cn.monitor4all.logRecord.springboot.test.service.TestService;
import cn.monitor4all.logRecord.springboot.test.utils.TestHelper;
import cn.monitor4all.logRecord.util.OperationLogUtil;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.context.annotation.PropertySource;
import org.springframework.test.context.ContextConfiguration;

import java.util.Date;
import java.util.Map;
import java.util.stream.Collectors;

import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;

/**
 * 集成测试：手动日志与注解日志
 */
@Slf4j
@SpringBootTest
@ContextConfiguration(classes = {
        LogRecordAutoConfiguration.class,
        OperatorIdGetService.class,
        TestService.class,
        OperationLogCustomLogTest.OuterService.class})
@PropertySource("classpath:testCustomLog.properties")
@EnableAspectJAutoProxy(proxyTargetClass = true)
public class OperationLogCustomLogTest {

    @Autowired
    private OuterService outerService;

    @SpyBean
    private OperationLogCustomLogGetService receiver;

    @Test
    public void manualLogAndNestedProxyKeepOuterVariables() throws Exception {
        Assertions.assertEquals("outer", outerService.call());
        Assertions.assertNull(LogRecordContext.getVariable("outerKey"));

        Map<String, LogDTO> logs = receivedLogs(3);
        Assertions.assertEquals("\"returnStr\"", logs.get("testRecordReturnValueTrue").getReturnStr());
        Assertions.assertEquals("1", logs.get("manual").getBizId());
        Assertions.assertEquals("outer", logs.get("outer").getMsg());
    }

    @Test
    public void diffThroughSpelUsesAliasFromNewTypeOnly() throws Exception {
        TestDiffUserParam previous = new TestDiffUserParam();
        previous.setId(1);
        outerService.update(previous, new TestUser(2, null));

        LogDTO log = receivedLogs(1).get("update");
        Assertions.assertEquals("【用户工号】从【1】变成了【2】", log.getMsg());
        Assertions.assertEquals(1, log.getDiffDTOList().size());
        Assertions.assertEquals(1, log.getDiffDTOList().get(0).getDiffFieldDTOList().size());
        DiffFieldDTO field = log.getDiffDTOList().get(0).getDiffFieldDTOList().get(0);
        Assertions.assertEquals("id", field.getFieldName());
        Assertions.assertNull(field.getOldFieldAlias());
        Assertions.assertEquals("用户工号", field.getNewFieldAlias());
    }

    private Map<String, LogDTO> receivedLogs(int count) throws Exception {
        // 异步回调顺序不固定，按业务类型核对实际收到的日志。
        ArgumentCaptor<LogDTO> logs = ArgumentCaptor.forClass(LogDTO.class);
        verify(receiver, timeout(5000).times(count)).createLog(logs.capture());
        return logs.getAllValues().stream().collect(Collectors.toMap(LogDTO::getBizType, dto -> dto));
    }

    public static class OuterService {
        @Autowired
        private TestService innerService;

        @OperationLog(bizId = "'1'", bizType = "'update'", msg = "#_DIFF(#previous, #updated)")
        public void update(TestDiffUserParam previous, TestUser updated) {
        }

        @OperationLog(bizId = "'1'", bizType = "'outer'", msg = "#outerKey")
        public Object call() {
            LogRecordContext.putVariable("outerKey", "outer");
            innerService.testRecordReturnValueTrue();
            OperationLogUtil.log(LogRequest.builder().bizId("1").bizType("manual").build());
            return LogRecordContext.getVariable("outerKey");
        }
    }

    @Test
    public void testBuildLogRequest() {
        TestHelper.addLock("testBuildLogRequest");
        Date date = new Date();
        LogRequest logRequest = LogRequest.builder()
                .bizId("testBizId")
                .bizType("testBuildLogRequest")
                .exception("testException")
                .operateDate(date)
                .success(true)
                .msg("testMsg")
                .tag("testTag")
                .returnStr("testReturnStr")
                .executionTime(0L)
                .extra("testExtra")
                .operatorId("testOperatorId")
                .build();
        OperationLogUtil.log(logRequest);
        TestHelper.await("testBuildLogRequest");
        LogDTO logDTO = TestHelper.getLogDTO("testBuildLogRequest");

        Assertions.assertEquals("testBizId", logDTO.getBizId());
        Assertions.assertEquals("testBuildLogRequest", logDTO.getBizType());
        Assertions.assertEquals("testException", logDTO.getException());
        Assertions.assertEquals(date, logDTO.getOperateDate());
        Assertions.assertEquals(true, logDTO.getSuccess());
        Assertions.assertEquals("testMsg", logDTO.getMsg());
        Assertions.assertEquals("testTag", logDTO.getTag());
        Assertions.assertEquals("testReturnStr", logDTO.getReturnStr());
        Assertions.assertEquals(0L, logDTO.getExecutionTime());
        Assertions.assertEquals("testExtra", logDTO.getExtra());
        Assertions.assertEquals("testOperatorId", logDTO.getOperatorId());
    }

}
