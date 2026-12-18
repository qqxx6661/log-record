package cn.monitor4all.logRecord.util;

import cn.monitor4all.logRecord.bean.LogDTO;
import cn.monitor4all.logRecord.bean.LogRequest;
import cn.monitor4all.logRecord.configuration.LogRecordProperties;
import cn.monitor4all.logRecord.context.LogRecordContext;
import cn.monitor4all.logRecord.handler.OperationLogHandler;
import cn.monitor4all.logRecord.thread.LogRecordThreadPool;
import cn.monitor4all.logRecord.thread.ThreadPoolProvider;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.GenericApplicationContext;

import java.util.Date;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class OperationLogLifecycleTest {

    @AfterEach
    void clearContext() {
        LogRecordContext.clearContext();
        LogRecordContext.clearDiffDTOList();
    }

    @Test
    void manualLoggingUsesCurrentContextAndNeverSendsToClosedHandlers() {
        RecordingHandler first = new RecordingHandler();
        RecordingHandler second = new RecordingHandler();
        try (GenericApplicationContext old = start(first, false)) {
            OperationLogUtil.log(request("first"));
            assertEquals("first", first.logs.remove().getBizId());

            try (GenericApplicationContext current = start(second, false)) {
                old.close();
                assertSame(second, SpringContextUtil.getBean(OperationLogHandler.class));
                assertNull(SpringContextUtil.getBean(LogRecordThreadPool.class));
                OperationLogUtil.log(request("second"));
                assertEquals("second", second.logs.remove().getBizId());
            }
            assertNull(SpringContextUtil.getBean(OperationLogHandler.class));
            LogRecordContext.putVariable("order", "closed");
            OperationLogUtil.log(request("closed"));
            assertNull(LogRecordContext.getVariable("order"));
            assertTrue(first.logs.isEmpty());
            assertTrue(second.logs.isEmpty());
        }
    }

    @Test
    void loggingBeforeStartupDoesNotPoisonSubsequentCalls() {
        assertDoesNotThrow(() -> OperationLogUtil.log(request("early")));
        RecordingHandler handler = new RecordingHandler();
        try (GenericApplicationContext context = start(handler, false)) {
            OperationLogUtil.log(request("ready"));
            assertEquals("ready", handler.logs.remove().getBizId());
        }
    }

    @Test
    void workerReceivesOnlySubmittedContextAndShutsDownWithSpring() throws Exception {
        RecordingHandler handler = new RecordingHandler();
        ThreadPoolExecutor worker;
        try (GenericApplicationContext context = start(handler, true)) {
            worker = context.getBean(LogRecordThreadPool.class).getLogRecordPoolExecutor();
            LogRecordContext.putVariable("order", "first");
            OperationLogUtil.log(request("async"));
            LogDTO delivered = handler.logs.poll(5, TimeUnit.SECONDS);
            assertNotNull(delivered);
            assertEquals("first", delivered.getMsg());
            assertNull(worker.submit(() -> LogRecordContext.getVariable("order")).get(5, TimeUnit.SECONDS));
        }
        assertTrue(worker.awaitTermination(5, TimeUnit.SECONDS));
    }

    @Test
    void rejectedManualLogDoesNotFailBusinessCodeOrLeakRequestVariables() {
        RecordingHandler handler = new RecordingHandler();
        try (GenericApplicationContext context = start(handler, true)) {
            context.getBean(LogRecordThreadPool.class).getLogRecordPoolExecutor().shutdown();
            LogRecordContext.putVariable("order", "rejected");
            assertDoesNotThrow(() -> OperationLogUtil.log(request("rejected")));
            assertNull(LogRecordContext.getVariable("order"));
            assertTrue(handler.logs.isEmpty());
        }
    }

    @Test
    void queuedLogKeepsOriginalValuesAndCustomPoolRemainsCallerOwned() throws Exception {
        ThreadPoolExecutor shared = new ThreadPoolExecutor(1, 1, 0, TimeUnit.SECONDS, new LinkedBlockingQueue<>());
        CountDownLatch release = new CountDownLatch(1);
        RecordingHandler handler = new RecordingHandler();
        try {
            shared.execute(() -> {
                try {
                    release.await();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
            try (GenericApplicationContext context = new GenericApplicationContext()) {
                context.registerBean(ThreadPoolProvider.class, () -> () -> shared);
                register(context, handler, true);
                LogRequest request = request("queued");
                request.setOperateDate(new Date(1234L));
                OperationLogUtil.log(request);
                request.setExecutionTime(999L);
                request.getOperateDate().setTime(5678L);
                release.countDown();
                LogDTO delivered = handler.logs.poll(5, TimeUnit.SECONDS);
                assertNotNull(delivered);
                assertEquals(42L, delivered.getExecutionTime());
                assertEquals(new Date(1234L), delivered.getOperateDate());
            }
            assertFalse(shared.isShutdown());
        } finally {
            release.countDown();
            shared.shutdownNow();
        }
    }

    private static LogRequest request(String id) {
        return LogRequest.builder().bizId(id).bizType("manual").executionTime(42L).build();
    }

    private static GenericApplicationContext start(RecordingHandler handler, boolean async) {
        GenericApplicationContext context = new GenericApplicationContext();
        register(context, handler, async);
        return context;
    }

    private static void register(GenericApplicationContext context, RecordingHandler handler, boolean async) {
        context.registerBean(SpringContextUtil.class);
        context.registerBean(OperationLogHandler.class, () -> handler);
        if (async) {
            LogRecordProperties properties = new LogRecordProperties();
            properties.getThreadPool().setPoolSize(1);
            context.registerBean(LogRecordThreadPool.class, () -> new LogRecordThreadPool(properties, context));
        }
        context.refresh();
    }

    private static class RecordingHandler extends OperationLogHandler {
        final BlockingQueue<LogDTO> logs = new LinkedBlockingQueue<>();

        @Override
        public void createLog(LogDTO log, Long executionTime) {
            log.setExecutionTime(executionTime);
            log.setMsg((String) LogRecordContext.getVariable("order"));
            logs.add(log);
        }
    }
}
