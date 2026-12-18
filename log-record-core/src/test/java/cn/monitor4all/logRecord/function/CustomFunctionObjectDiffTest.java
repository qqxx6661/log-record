package cn.monitor4all.logRecord.function;

import cn.monitor4all.logRecord.annotation.LogRecordDiffField;
import cn.monitor4all.logRecord.annotation.LogRecordDiffObject;
import cn.monitor4all.logRecord.configuration.LogRecordProperties;
import cn.monitor4all.logRecord.context.LogRecordContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * CustomFunctionObjectDiff数字类型DIFF测试
 * 覆盖issue #111：BigDecimal值相同但小数位数不同（如0与0.00）不应被判为变化
 */
class CustomFunctionObjectDiffTest {

    @BeforeAll
    static void init() {
        // 初始化DIFF静态配置（消息格式、分隔符等）
        new CustomFunctionObjectDiff(new LogRecordProperties());
    }

    @AfterEach
    void clearDiffs() {
        LogRecordContext.clearDiffDTOList();
    }

    @LogRecordDiffObject
    static class BigDecimalOrder {
        @LogRecordDiffField(alias = "金额")
        private BigDecimal amount;

        BigDecimalOrder(String amount) {
            this.amount = new BigDecimal(amount);
        }
    }

    @LogRecordDiffObject
    static class IntegerOrder {
        @LogRecordDiffField(alias = "数量")
        private Integer count;

        IntegerOrder(Integer count) {
            this.count = count;
        }
    }

    @LogRecordDiffObject
    static class LongOrder {
        @LogRecordDiffField(alias = "数量")
        private Long count;

        LongOrder(Long count) {
            this.count = count;
        }
    }

    @LogRecordDiffObject
    static class DoubleOrder {
        @LogRecordDiffField(alias = "金额")
        private Double amount;

        DoubleOrder(Double amount) {
            this.amount = amount;
        }
    }

    @Test
    void bigDecimalZeroWithDifferentScaleShouldNotDiff() throws Exception {
        String msg = CustomFunctionObjectDiff.objectDiff(new BigDecimalOrder("0"), new BigDecimalOrder("0.00"));
        assertEquals("", msg);
    }

    @Test
    void bigDecimalSameValueWithDifferentScaleShouldNotDiff() throws Exception {
        String msg = CustomFunctionObjectDiff.objectDiff(new BigDecimalOrder("1.0"), new BigDecimalOrder("1.00"));
        assertEquals("", msg);
    }

    @Test
    void bigDecimalRealChangeShouldDiff() throws Exception {
        String msg = CustomFunctionObjectDiff.objectDiff(new BigDecimalOrder("1.00"), new BigDecimalOrder("2.00"));
        assertTrue(msg.contains("【金额】从【1.00】变成了【2.00】"), msg);
    }

    @Test
    void integerAndLongWithSameValueShouldNotDiff() throws Exception {
        String msg = CustomFunctionObjectDiff.objectDiff(new IntegerOrder(1), new LongOrder(1L));
        assertEquals("", msg);
    }

    @Test
    void doubleAndBigDecimalWithSameValueShouldNotDiff() throws Exception {
        String msg = CustomFunctionObjectDiff.objectDiff(new DoubleOrder(2.0), new BigDecimalOrder("2.00"));
        assertEquals("", msg);
    }

    @Test
    void doubleNaNShouldNotThrow() throws Exception {
        // NaN无法转BigDecimal，应回退equals比较而不抛异常；Double.equals(NaN, NaN)为true，不报变化
        String msg = CustomFunctionObjectDiff.objectDiff(new DoubleOrder(Double.NaN), new DoubleOrder(Double.NaN));
        assertEquals("", msg);
    }
}
