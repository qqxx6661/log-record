package cn.monitor4all.logRecord.thread;

import cn.monitor4all.logRecord.configuration.LogRecordProperties;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;

import java.util.concurrent.ThreadPoolExecutor;

@Component
@ConditionalOnProperty(name = "log-record.thread-pool.enabled", havingValue = "true", matchIfMissing = true)
@EnableConfigurationProperties({LogRecordProperties.class})
public class LogRecordThreadPool implements DisposableBean {

    private final ThreadPoolExecutor logRecordPoolExecutor;
    private final boolean owned;

    /**
     * @param logRecordProperties 默认线程池配置
     * @param applicationContext 用于查找用户提供的线程池
     */
    public LogRecordThreadPool(LogRecordProperties logRecordProperties, ApplicationContext applicationContext) {
        ThreadPoolProvider provider = applicationContext.getBeanProvider(ThreadPoolProvider.class).getIfUnique();
        this.owned = provider == null;
        if (owned) {
            provider = new DefaultThreadPoolProvider(logRecordProperties);
        }
        this.logRecordPoolExecutor = provider.buildLogRecordThreadPool();
    }

    @Override
    public void destroy() {
        // 只关闭框架创建的线程池，让已提交的任务继续执行。
        if (owned) {
            logRecordPoolExecutor.shutdown();
        }
    }

    public ThreadPoolExecutor getLogRecordPoolExecutor() {
        return logRecordPoolExecutor;
    }
}
