package cn.monitor4all.logRecord.util;

import cn.monitor4all.logRecord.bean.LogDTO;
import cn.monitor4all.logRecord.bean.LogRequest;
import cn.monitor4all.logRecord.context.LogRecordContext;
import cn.monitor4all.logRecord.handler.OperationLogHandler;
import cn.monitor4all.logRecord.thread.LogRecordThreadPool;
import com.alibaba.ttl.TtlRunnable;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationContext;

import java.util.Date;

/**
 * 操作日志工具
 */
@Slf4j
public class OperationLogUtil {

    /**
     * 通过当前 Spring 容器提交手动日志。容器未就绪时跳过本条日志。
     *
     * @param logRequest 操作日志请求
     */
    public static void log(LogRequest logRequest) {
        try (LogRecordContext.Scope ignored = LogRecordContext.openScope()) {
            // 每次调用只取一次容器，避免重启时混用新旧容器的处理器和线程池。
            ApplicationContext context = SpringContextUtil.currentContext();
            if (context == null) {
                log.warn("Skipping manual operation log because no Spring context is available");
                return;
            }
            OperationLogHandler handler = context.getBean(OperationLogHandler.class);
            LogRecordThreadPool pool = context.getBeanProvider(LogRecordThreadPool.class).getIfAvailable();
            LogDTO dto = generateLogDTO(logRequest);
            Runnable task = () -> handler.createLog(dto, dto.getExecutionTime());
            if (pool == null) {
                task.run();
            } else {
                pool.getLogRecordPoolExecutor().execute(TtlRunnable.get(task));
            }
        } catch (Throwable failure) {
            log.error("Failed to submit manual operation log", failure);
        }
    }

    private static LogDTO generateLogDTO(LogRequest logRequest) {
        LogDTO logDTO = new LogDTO();
        logDTO.setBizId(logRequest.getBizId());
        logDTO.setBizType(logRequest.getBizType());
        logDTO.setException(logRequest.getException());
        Date operateDate = logRequest.getOperateDate();
        logDTO.setOperateDate(operateDate == null ? null : new Date(operateDate.getTime()));
        logDTO.setSuccess(logRequest.getSuccess());
        logDTO.setMsg(logRequest.getMsg());
        logDTO.setTag(logRequest.getTag());
        logDTO.setReturnStr(logRequest.getReturnStr());
        logDTO.setExecutionTime(logRequest.getExecutionTime());
        logDTO.setExtra(logRequest.getExtra());
        logDTO.setOperatorId(logRequest.getOperatorId());
        return logDTO;
    }

}
