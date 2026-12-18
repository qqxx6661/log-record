package cn.monitor4all.logRecord.springboot3.test.utils;

import cn.monitor4all.logRecord.bean.LogDTO;
import cn.monitor4all.logRecord.context.LogRecordContext;
import cn.monitor4all.logRecord.service.IOperationLogGetService;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/** 仅在需要捕获日志的 Spring 测试上下文中注册。每次调用独立等待，允许回调乱序到达。 */
public class TestLogReceiver implements IOperationLogGetService {

    private final ConcurrentMap<String, BlockingQueue<LogDTO>> pending = new ConcurrentHashMap<>();

    @Override
    public boolean createLog(LogDTO log) {
        if ("testLogRecordContextTransmittableThreadLocal".equals(log.getBizType())) {
            // 必须在处理日志的线程中读取上下文。
            log.setMsg((String) LogRecordContext.getVariable("customKey"));
        }
        BlockingQueue<LogDTO> queue = pending.get(log.getBizType());
        if (queue != null) {
            queue.add(log);
        }
        return true;
    }

    public LogDTO awaitLog(String type, Runnable action) {
        return awaitLogs(action, type).get(0);
    }

    public List<LogDTO> awaitLogs(Runnable action, String... types) {
        Map<String, BlockingQueue<LogDTO>> queues = new HashMap<>();
        for (String type : types) {
            queues.computeIfAbsent(type, key -> new LinkedBlockingQueue<>());
        }
        try {
            queues.forEach((type, queue) ->
                    assertNull(pending.putIfAbsent(type, queue), "已在等待日志 " + type));
            action.run();
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
            List<LogDTO> logs = new ArrayList<>();
            for (String type : types) {
                LogDTO log = queues.get(type).poll(deadline - System.nanoTime(), TimeUnit.NANOSECONDS);
                assertNotNull(log, "等待日志超时 " + type + "，已收到 " + logs.size() + "/" + types.length);
                logs.add(log);
            }
            return logs;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AssertionError("等待日志时被中断", e);
        } finally {
            queues.forEach(pending::remove);
        }
    }
}
