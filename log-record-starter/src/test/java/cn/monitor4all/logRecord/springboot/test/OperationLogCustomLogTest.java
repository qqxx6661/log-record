package cn.monitor4all.logRecord.springboot.test;

import cn.monitor4all.logRecord.annotation.OperationLog;
import cn.monitor4all.logRecord.bean.DiffFieldDTO;
import cn.monitor4all.logRecord.bean.LogDTO;
import cn.monitor4all.logRecord.bean.LogRequest;
import cn.monitor4all.logRecord.context.LogRecordContext;
import cn.monitor4all.logRecord.springboot.LogRecordAutoConfiguration;
import cn.monitor4all.logRecord.springboot.test.bean.TestUser;
import cn.monitor4all.logRecord.springboot.test.bean.diff.nested.TestDiffUserParam;
import cn.monitor4all.logRecord.springboot.test.service.OperatorIdGetService;
import cn.monitor4all.logRecord.springboot.test.service.TestService;
import cn.monitor4all.logRecord.springboot.test.utils.TestLogReceiver;
import cn.monitor4all.logRecord.util.OperationLogUtil;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.context.annotation.PropertySource;
import org.springframework.test.context.ContextConfiguration;

import java.util.Date;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 集成测试：手动日志与注解日志
 */
@Slf4j
@SpringBootTest
@ContextConfiguration(classes = {
        LogRecordAutoConfiguration.class,
        TestLogReceiver.class,
        OperatorIdGetService.class,
        TestService.class,
        OperationLogCustomLogTest.OuterService.class})
@PropertySource("classpath:testCustomLog.properties")
@EnableAspectJAutoProxy(proxyTargetClass = true)
public class OperationLogCustomLogTest {

    @Autowired
    private OuterService outerService;

    @Autowired
    private TestLogReceiver receiver;

    @Test
    public void manualLogAndNestedProxyKeepOuterVariables() {
        Map<String, LogDTO> logs = receiver.awaitLogs(() -> Assertions.assertEquals("outer", outerService.call()),
                        "testRecordReturnValueTrue", "manual", "outer").stream()
                .collect(Collectors.toMap(LogDTO::getBizType, dto -> dto));
        Assertions.assertNull(LogRecordContext.getVariable("outerKey"));
        Assertions.assertEquals("\"returnStr\"", logs.get("testRecordReturnValueTrue").getReturnStr());
        Assertions.assertEquals("1", logs.get("manual").getBizId());
        Assertions.assertEquals("outer", logs.get("outer").getMsg());
    }

    @Test
    public void diffThroughSpelUsesAliasFromNewTypeOnly() {
        TestDiffUserParam previous = new TestDiffUserParam();
        previous.setId(1);
        LogDTO log = receiver.awaitLog("update", () -> outerService.update(previous, new TestUser(2, null)));
        Assertions.assertEquals("【用户工号】从【1】变成了【2】", log.getMsg());
        Assertions.assertEquals(1, log.getDiffDTOList().size());
        Assertions.assertEquals(1, log.getDiffDTOList().get(0).getDiffFieldDTOList().size());
        DiffFieldDTO field = log.getDiffDTOList().get(0).getDiffFieldDTOList().get(0);
        Assertions.assertEquals("id", field.getFieldName());
        Assertions.assertNull(field.getOldFieldAlias());
        Assertions.assertEquals("用户工号", field.getNewFieldAlias());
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
        LogDTO logDTO = receiver.awaitLog("testBuildLogRequest", () -> OperationLogUtil.log(logRequest));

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
