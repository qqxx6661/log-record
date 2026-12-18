package cn.monitor4all.logRecord.springboot3.test;

import cn.monitor4all.logRecord.bean.LogDTO;
import cn.monitor4all.logRecord.springboot3.LogRecordAutoConfiguration;
import cn.monitor4all.logRecord.springboot3.test.bean.TestUser;
import cn.monitor4all.logRecord.springboot3.test.service.LogRecordErrorHandlerServiceImpl;
import cn.monitor4all.logRecord.springboot3.test.service.OperationLogExceptionGetService;
import cn.monitor4all.logRecord.springboot3.test.service.TestService;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.context.annotation.PropertySource;
import org.springframework.test.context.ContextConfiguration;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** 同步投递使方法返回成为确定的断言时机，避免靠等待超时判断没有日志。 */
@SpringBootTest(properties = "log-record.thread-pool.enabled=false")
@ContextConfiguration(classes = {LogRecordAutoConfiguration.class, TestService.class})
@PropertySource("classpath:testException.properties")
@EnableAspectJAutoProxy(proxyTargetClass = true)
public class OperationLogSynchronousTest {

    @Autowired
    private TestService testService;

    @SpyBean
    private OperationLogExceptionGetService receiver;

    @SpyBean
    private LogRecordErrorHandlerServiceImpl errorHandler;

    @Test
    public void testConditionFalse() {
        testService.testConditionFalse(new TestUser(2, "张三"));
        verifyNoInteractions(receiver, errorHandler);
    }

    @Test
    public void retryStopsAfterFirstSuccess() throws Exception {
        doReturn(false, true).when(receiver).createLog(any(LogDTO.class));

        testService.testRetryTimesAndOperationLogGetErrorHandler();

        verify(receiver, times(2)).createLog(any(LogDTO.class));
        verifyNoInteractions(errorHandler);
    }

    @Test
    public void testRetryTimesAndOperationLogGetErrorHandler() throws Exception {
        testService.testRetryTimesAndOperationLogGetErrorHandler();

        // 首次投递失败后按 testException.properties 重试三次，再执行一次兜底。
        InOrder order = inOrder(receiver, errorHandler);
        order.verify(receiver, times(4)).createLog(any(LogDTO.class));
        order.verify(errorHandler).operationLogGetErrorHandler();
        verifyNoMoreInteractions(receiver, errorHandler);
    }
}
