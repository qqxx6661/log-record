package cn.monitor4all.logRecord.util;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicReference;

@Component
@Slf4j
public class SpringContextUtil implements ApplicationContextAware, DisposableBean {

    private static final AtomicReference<ApplicationContext> CURRENT = new AtomicReference<>();
    private ApplicationContext applicationContext;

    @Override
    public void setApplicationContext(ApplicationContext applicationContext) {
        this.applicationContext = applicationContext;
        CURRENT.set(applicationContext);
    }

    @Override
    public void destroy() {
        // 旧容器可能晚于新容器销毁，不能清除新容器的引用。
        CURRENT.compareAndSet(applicationContext, null);
    }

    static ApplicationContext currentContext() {
        return CURRENT.get();
    }

    public static <T> T getBean(Class<T> clazz) {
        ApplicationContext current = currentContext();
        try {
            return current == null ? null : current.getBean(clazz);
        } catch (BeansException | IllegalStateException e) {
            log.info("Bean {} unavailable, default return null.", clazz.getName());
            return null;
        }
    }
}
