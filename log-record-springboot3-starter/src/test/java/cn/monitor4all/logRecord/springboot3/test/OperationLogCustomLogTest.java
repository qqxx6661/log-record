package cn.monitor4all.logRecord.springboot3.test;


import cn.monitor4all.logRecord.annotation.OperationLog;
import cn.monitor4all.logRecord.bean.LogDTO;
import cn.monitor4all.logRecord.bean.LogRequest;
import cn.monitor4all.logRecord.context.LogRecordContext;
import cn.monitor4all.logRecord.springboot3.LogRecordAutoConfiguration;
import cn.monitor4all.logRecord.springboot3.test.service.OperatorIdGetService;
import cn.monitor4all.logRecord.springboot3.test.service.TestService;
import cn.monitor4all.logRecord.springboot3.test.utils.TestHelper;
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

/**
 * 单元测试：自定义线程池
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

    @Test
    public void manualLogAndNestedProxyKeepOuterVariables() {
        Assertions.assertEquals("outer", outerService.call());
        Assertions.assertNull(LogRecordContext.getVariable("outerKey"));
    }

    public static class OuterService {
        @Autowired
        private TestService innerService;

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
