package cn.monitor4all.logRecord.springboot3.test;


import cn.monitor4all.logRecord.bean.LogDTO;
import cn.monitor4all.logRecord.springboot3.test.service.OperatorIdGetService;
import cn.monitor4all.logRecord.springboot3.test.service.TestService;
import cn.monitor4all.logRecord.springboot3.LogRecordAutoConfiguration;
import cn.monitor4all.logRecord.springboot3.test.utils.TestLogReceiver;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.context.annotation.PropertySource;
import org.springframework.test.context.ContextConfiguration;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 单元测试：自定义线程池
 */
@SpringBootTest
@ContextConfiguration(classes = {
        LogRecordAutoConfiguration.class,
        TestLogReceiver.class,
        OperatorIdGetService.class,
        TestService.class,})
@PropertySource("classpath:testCustomThreadPool.properties")
@EnableAspectJAutoProxy(proxyTargetClass = true)
public class OperationLogCustomThreadPoolTest {

    @Autowired
    private TestService testService;

    @Autowired
    private TestLogReceiver receiver;

    /**
     * 测试：用户传入自定义线程池
     */
    @Test
    public void testCustomThreadPool() {
        String type = "testCustomThreadPool";
        List<LogDTO> logs = receiver.awaitLogs(testService::testCustomThreadPool, type, type, type, type, type);
        assertThat(logs).extracting(LogDTO::getBizId).containsExactlyInAnyOrder("1", "2", "3", "4", "5");
    }
}
