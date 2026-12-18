package cn.monitor4all.logRecord.context;

import cn.monitor4all.logRecord.bean.DiffDTO;
import com.alibaba.ttl.TransmittableThreadLocal;
import org.springframework.expression.spel.support.StandardEvaluationContext;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 上下文
 */
public class LogRecordContext {

    private static final TransmittableThreadLocal<Frame> CURRENT = new TransmittableThreadLocal<>();
    private static final TransmittableThreadLocal<List<DiffDTO>> DIFF_DTO_LIST_THREAD_LOCAL = new TransmittableThreadLocal<>();

    public static final String CONTEXT_KEY_NAME_RETURN = "_return";

    public static final String CONTEXT_KEY_NAME_ERROR_MSG = "_errorMsg";

    private static final class Frame {
        private final StandardEvaluationContext context = new StandardEvaluationContext();
        private final Map<String, Object> customVariables = new ConcurrentHashMap<>();
        private final boolean active;

        private Frame(boolean active) {
            this.active = active;
        }

        private Frame forInvocation() {
            Frame child = new Frame(true);
            // 只继承用户写入的变量，参数、返回值、异常及 DIFF 明细属于当前调用。
            child.customVariables.putAll(customVariables);
            child.context.setVariables(child.customVariables);
            return child;
        }
    }

    /** 仅供框架内部使用。在创建该作用域的线程中，按调用的相反顺序关闭。 */
    public interface Scope extends AutoCloseable {
        @Override
        void close();
    }

    /**
     * 仅供框架内部的日志切面和手动日志工具使用。
     * 每次方法调用只进入一次，同一方法的重复注解共用上下文。
     * 父层引用保存在调用栈上，异步任务只捕获提交时的当前层。
     *
     * @return 在日志提交后关闭的作用域
     */
    public static Scope openScope() {
        Frame current = CURRENT.get();
        // 提前写入的上下文也可能已传给其他线程，不能直接修改它。
        CURRENT.set(current == null ? new Frame(true) : current.forInvocation());
        if (current == null || !current.active) {
            return () -> {
                CURRENT.remove();
                clearDiffDTOList();
            };
        }
        List<DiffDTO> parentDiffs = DIFF_DTO_LIST_THREAD_LOCAL.get();
        clearDiffDTOList();
        return () -> {
            CURRENT.set(current);
            DIFF_DTO_LIST_THREAD_LOCAL.set(parentDiffs);
        };
    }

    public static StandardEvaluationContext getContext() {
        Frame frame = CURRENT.get();
        return frame == null ? new StandardEvaluationContext() : frame.context;
    }

    public static void putVariable(String key, Object value) {
        Frame frame = CURRENT.get();
        if (frame == null) {
            frame = new Frame(false);
            CURRENT.set(frame);
        }
        frame.context.setVariable(key, value);
        if (key == null || CONTEXT_KEY_NAME_RETURN.equals(key) || CONTEXT_KEY_NAME_ERROR_MSG.equals(key)) {
            return;
        }
        // 方法参数可在解析 SpEL 时覆盖同名变量，不应改变嵌套调用继承的值。
        if (value == null) {
            frame.customVariables.remove(key);
        } else {
            frame.customVariables.put(key, value);
        }
    }

    public static Object getVariable(String key) {
        return getContext().lookupVariable(key);
    }

    public static void clearContext() {
        Frame frame = CURRENT.get();
        if (frame != null && frame.active) {
            CURRENT.set(new Frame(true));
        } else {
            CURRENT.remove();
        }
    }

    public static List<DiffDTO> getDiffDTOList() {
        List<DiffDTO> diffs = DIFF_DTO_LIST_THREAD_LOCAL.get();
        return diffs == null ? new ArrayList<>() : diffs;
    }

    public static void addDiffDTO(DiffDTO diffDTO) {
        if (diffDTO != null) {
            List<DiffDTO> diffDTOList = getDiffDTOList();
            diffDTOList.add(diffDTO);
            DIFF_DTO_LIST_THREAD_LOCAL.set(diffDTOList);
        }
    }

    public static void clearDiffDTOList() {
        DIFF_DTO_LIST_THREAD_LOCAL.remove();
    }


}
