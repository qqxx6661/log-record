package cn.monitor4all.logRecord.aop;

import cn.monitor4all.logRecord.annotation.OperationLog;
import cn.monitor4all.logRecord.bean.DiffDTO;
import cn.monitor4all.logRecord.bean.LogDTO;
import cn.monitor4all.logRecord.configuration.LogRecordProperties;
import cn.monitor4all.logRecord.context.LogRecordContext;
import cn.monitor4all.logRecord.handler.OperationLogHandler;
import cn.monitor4all.logRecord.thread.LogRecordThreadPool;
import com.alibaba.ttl.TtlRunnable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class NestedOperationLogTest {

    private final GenericApplicationContext application = new GenericApplicationContext();
    private final SystemLogAspect aspect = new SystemLogAspect();
    private final Map<String, LogDTO> logs = new ConcurrentHashMap<>();
    private final Map<String, String> contextAtDelivery = new ConcurrentHashMap<>();
    private ThreadPoolExecutor executor;
    private Service service;

    @BeforeEach
    void setUp() {
        application.refresh();
        aspect.setApplicationContext(application);
        ReflectionTestUtils.setField(aspect, "operationLogHandler", new OperationLogHandler() {
            @Override
            public void createLog(LogDTO dto, Long executionTime) {
                contextAtDelivery.put(dto.getBizType(), String.valueOf(LogRecordContext.getVariable("order")));
                logs.put(dto.getBizType(), dto);
            }
        });
        AspectJProxyFactory factory = new AspectJProxyFactory(new Service());
        factory.addAspect(aspect);
        service = factory.getProxy();
    }

    @AfterEach
    void tearDown() {
        if (executor != null) {
            executor.shutdownNow();
        }
        application.close();
        LogRecordContext.clearContext();
        LogRecordContext.clearDiffDTOList();
    }

    private void enableAsync() {
        LogRecordThreadPool pool = new LogRecordThreadPool(new LogRecordProperties(), application);
        executor = pool.getLogRecordPoolExecutor();
        ReflectionTestUtils.setField(aspect, "logRecordThreadPool", pool);
    }

    @Test
    void nestedCallsRestoreCustomVariablesAndKeepDiffListsSeparate() {
        LogRecordContext.putVariable("requestId", "req-1");
        service.outer(() -> service.inner(false));

        assertEquals("req-1", logs.get("inner").getBizId());
        assertEquals("parent", logs.get("before").getMsg());
        assertTrue(logs.get("before").getDiffDTOList().isEmpty());
        assertEquals("child", logs.get("inner").getMsg());
        assertEquals("parent", logs.get("outer").getMsg());
        assertEquals("parent", logs.get("repeated").getMsg());
        assertEquals("outer result", logs.get("outer").getExtra());
        assertEquals("inner result", logs.get("inner").getExtra());
        assertEquals("inner", logs.get("inner").getDiffDTOList().get(0).getOldClassAlias());
        assertEquals(1, logs.get("inner").getDiffDTOList().size());
        assertEquals("outer", logs.get("outer").getDiffDTOList().get(0).getOldClassAlias());
        assertTrue(logs.get("repeated").getDiffDTOList().isEmpty());
        assertNull(LogRecordContext.getVariable("requestId"));
        assertNull(LogRecordContext.getVariable("order"));
        assertTrue(LogRecordContext.getDiffDTOList().isEmpty());
    }

    @Test
    void onlyNamedUserVariablesAreInheritedFromPreloadedContext() {
        LogRecordContext.putVariable("requestId", "req-1");
        LogRecordContext.putVariable(null, "ignored");
        LogRecordContext.putVariable("_return", "previous result");
        LogRecordContext.putVariable("_errorMsg", "previous failure");

        service.outer(() -> {
            assertEquals("req-1", LogRecordContext.getVariable("requestId"));
            assertNull(LogRecordContext.getVariable("_return"));
            assertNull(LogRecordContext.getVariable("_errorMsg"));
        });
        assertEquals("outer result", logs.get("outer").getExtra());
    }

    @Test
    void methodArgumentsDoNotReplaceInheritedCustomVariables() {
        LogRecordContext.putVariable("requestId", "original");
        service.withParameter("method argument", () -> service.inner(false));
        assertEquals("method argument", logs.get("withParameter").getBizId());
        assertEquals("original", logs.get("inner").getBizId());
        assertNull(LogRecordContext.getVariable("requestId"));
    }

    @Test
    void caughtInnerExceptionDoesNotChangeOuterStatusOrVariables() {
        service.outer(() -> {
            IllegalArgumentException failure = assertThrows(IllegalArgumentException.class, () -> service.inner(true));
            assertEquals("failed", failure.getMessage());
            assertNull(LogRecordContext.getVariable("_errorMsg"));
            assertEquals("parent", LogRecordContext.getVariable("order"));
        });
        assertFalse(logs.get("inner").getSuccess());
        assertEquals("failed", logs.get("inner").getException());
        assertTrue(logs.get("outer").getSuccess());
        assertNull(logs.get("outer").getException());
    }

    @Test
    void propagatedExceptionLogsEachFailureAndCleansUpBeforeNextCall() {
        LogRecordContext.putVariable("requestId", "failed-request");
        IllegalArgumentException failure = assertThrows(IllegalArgumentException.class,
                () -> service.outer(() -> service.inner(true)));

        assertEquals("failed", failure.getMessage());
        for (String type : new String[] {"before", "inner", "outer", "repeated"}) {
            LogDTO log = logs.get(type);
            assertFalse(log.getSuccess(), type);
            assertEquals("failed", log.getException(), type);
            assertEquals("failed-request", log.getBizId(), type);
        }
        assertEquals("child", logs.get("inner").getMsg());
        assertEquals("parent", logs.get("outer").getMsg());
        assertEquals("outer", logs.get("outer").getDiffDTOList().get(0).getOldClassAlias());
        assertNull(LogRecordContext.getVariable("_errorMsg"));
        assertTrue(LogRecordContext.getDiffDTOList().isEmpty());

        service.inner(false);
        assertNull(logs.get("before").getBizId());
        assertNull(logs.get("before").getMsg());
        assertTrue(logs.get("inner").getSuccess());
    }

    @Test
    void removingInheritedVariableDoesNotRestoreItInGrandchildOrEraseParentValue() {
        service.outer(() -> service.withParameter("middle", () -> {
            assertEquals("parent", LogRecordContext.getVariable("order"));
            LogRecordContext.putVariable("order", null);
            service.inner(false);
            assertNull(LogRecordContext.getVariable("order"));
        }));
        assertNull(logs.get("before").getMsg());
        assertEquals("parent", logs.get("outer").getMsg());
    }

    @Test
    void clearingContextKeepsTheCurrentScopeActiveForFurtherNestedCalls() {
        LogRecordContext.putVariable("requestId", "cancelled");
        LogRecordContext.clearContext();
        service.outer(() -> service.withParameter("middle", () -> {
            LogRecordContext.clearContext();
            assertNull(LogRecordContext.getVariable("order"));
            LogRecordContext.putVariable("order", "replacement");
            service.inner(false);
            assertEquals("replacement", LogRecordContext.getVariable("order"));
        }));
        assertEquals("replacement", logs.get("before").getMsg());
        assertEquals("parent", logs.get("outer").getMsg());
        assertNull(logs.get("outer").getBizId());
        assertNull(LogRecordContext.getVariable("order"));
    }

    @Test
    void asyncHandlersSeeTheContextOfTheirOwnInvocation() throws InterruptedException {
        enableAsync();
        // 复用已启动的工作线程，避免创建线程时继承的变量掩盖传递失败。
        executor.prestartAllCoreThreads();
        service.outer(() -> service.inner(false));
        executor.shutdown();
        assertTrue(executor.awaitTermination(5, TimeUnit.SECONDS));
        assertEquals("child", contextAtDelivery.get("inner"));
        assertEquals("parent", contextAtDelivery.get("outer"));
        assertEquals("parent", contextAtDelivery.get("repeated"));
        assertNull(LogRecordContext.getVariable("order"));
    }

    @Test
    void rejectedDeliveryStillClearsContextAndPreservesBusinessException() {
        enableAsync();
        executor.shutdown();
        IllegalArgumentException failure = assertThrows(IllegalArgumentException.class, () -> service.inner(true));
        assertEquals("failed", failure.getMessage());
        assertNull(LogRecordContext.getVariable("order"));
        assertNull(LogRecordContext.getVariable("_errorMsg"));
    }

    @Test
    void skippedAnnotationDoesNotDiscardParentContext() {
        service.outer(() -> service.skipped());
        assertFalse(logs.containsKey("skipped"));
        assertEquals("parent", logs.get("outer").getMsg());
        assertEquals(1, logs.get("outer").getDiffDTOList().size());
    }

    @Test
    void preloadedVariablesRemainLocalWhenWorkerRunsFirst() throws Exception {
        ExecutorService worker = Executors.newSingleThreadExecutor();
        try {
            // 在绑定变量前启动线程，确保仅由 TtlRunnable 传递上下文。
            worker.submit(() -> LogRecordContext.getVariable("order")).get(5, TimeUnit.SECONDS);
            LogRecordContext.putVariable("order", "caller");
            worker.submit(TtlRunnable.get(() -> service.inner(false))).get(5, TimeUnit.SECONDS);
            assertEquals("caller", logs.get("before").getMsg());
            assertEquals("caller", LogRecordContext.getVariable("order"));
            assertNull(LogRecordContext.getVariable("_return"));
            service.skipped();
            assertNull(LogRecordContext.getVariable("order"));
            assertNull(worker.submit(() -> LogRecordContext.getVariable("order")).get(5, TimeUnit.SECONDS));
        } finally {
            worker.shutdownNow();
        }
    }

    public static class Service {
        @OperationLog(bizType = "'outer'", bizId = "#requestId", msg = "#order", extra = "#_return")
        @OperationLog(bizType = "'repeated'", bizId = "#requestId", msg = "#order")
        public String outer(Runnable nested) {
            LogRecordContext.putVariable("order", "parent");
            addDiff("outer");
            nested.run();
            return "outer result";
        }

        @OperationLog(bizType = "'before'", bizId = "#requestId", msg = "#order", executeBeforeFunc = true)
        @OperationLog(bizType = "'inner'", bizId = "#requestId", msg = "#order", extra = "#_return")
        public String inner(boolean fail) {
            LogRecordContext.putVariable("order", "child");
            addDiff("inner");
            if (fail) {
                throw new IllegalArgumentException("failed");
            }
            return "inner result";
        }

        @OperationLog(bizType = "'withParameter'", bizId = "#requestId", executeBeforeFunc = true)
        public void withParameter(String requestId, Runnable nested) {
            nested.run();
        }

        @OperationLog(bizType = "'skipped'", bizId = "'0'", condition = "false")
        public void skipped() {
        }

        private void addDiff(String alias) {
            DiffDTO diff = new DiffDTO();
            diff.setOldClassAlias(alias);
            LogRecordContext.addDiffDTO(diff);
        }
    }
}
