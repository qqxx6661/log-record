package cn.monitor4all.logRecord.function;

import cn.monitor4all.logRecord.annotation.LogRecordDiffField;
import cn.monitor4all.logRecord.annotation.LogRecordDiffObject;
import cn.monitor4all.logRecord.bean.DiffFieldDTO;
import cn.monitor4all.logRecord.configuration.LogRecordProperties;
import cn.monitor4all.logRecord.context.LogRecordContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ObjectDiffAliasTest {

    @BeforeEach
    void setUp() {
        LogRecordContext.clearDiffDTOList();
        new CustomFunctionObjectDiff(new LogRecordProperties());
    }

    @AfterEach
    void tearDown() {
        LogRecordContext.clearDiffDTOList();
    }

    @Test
    void usesOldAliasWhenNewFieldHasNoAnnotation() throws Exception {
        assertEquals("【姓名】从【张三】变成了【李四】", CustomFunctionObjectDiff.objectDiff(new Aliased(), new Plain()));
        DiffFieldDTO diff = onlyChange();
        assertEquals("name", diff.getFieldName());
        assertEquals("姓名", diff.getOldFieldAlias());
        assertNull(diff.getNewFieldAlias());
    }

    @Test
    void usesNewAliasWhenOldFieldHasNoAnnotation() throws Exception {
        assertEquals("【姓名】从【李四】变成了【张三】", CustomFunctionObjectDiff.objectDiff(new Plain(), new Aliased()));
        DiffFieldDTO diff = onlyChange();
        assertNull(diff.getOldFieldAlias());
        assertEquals("姓名", diff.getNewFieldAlias());
    }

    @Test
    void fieldAnnotationsAloneAreEnoughAndOldAliasTakesPrecedence() throws Exception {
        assertEquals("【姓名】从【张三】变成了【王五】", CustomFunctionObjectDiff.objectDiff(new Aliased(), new Renamed()));
        DiffFieldDTO diff = onlyChange();
        assertEquals("姓名", diff.getOldFieldAlias());
        assertEquals("用户名", diff.getNewFieldAlias());
    }

    @Test
    void blankAliasFallsBackToOtherSideThenFieldName() throws Exception {
        assertEquals("【姓名】从【赵六】变成了【张三】", CustomFunctionObjectDiff.objectDiff(new Blank(), new Aliased()));
        assertEquals("【name】从【赵六】变成了【李四】", CustomFunctionObjectDiff.objectDiff(new Blank(), new Plain()));
    }

    @Test
    void aliasDoesNotOptIgnoredOrUnselectedFieldsIntoDiff() throws Exception {
        for (Object excluded : new Object[] {new Ignored(), new Excluded(), new Unannotated()}) {
            assertEquals("", CustomFunctionObjectDiff.objectDiff(excluded, new Aliased()));
            assertEquals("", CustomFunctionObjectDiff.objectDiff(new Aliased(), excluded));
        }
        LogRecordContext.getDiffDTOList().forEach(diff -> assertTrue(diff.getDiffFieldDTOList().isEmpty()));
    }

    private DiffFieldDTO onlyChange() {
        List<DiffFieldDTO> fields = LogRecordContext.getDiffDTOList().get(0).getDiffFieldDTOList();
        assertEquals(1, fields.size());
        return fields.get(0);
    }

    static class Aliased {
        @LogRecordDiffField(alias = "姓名")
        private String name = "张三";
    }

    @LogRecordDiffObject
    static class Plain {
        private String name = "李四";
    }

    static class Renamed {
        @LogRecordDiffField(alias = "用户名")
        private String name = "王五";
    }

    static class Blank {
        @LogRecordDiffField(alias = "  ")
        private String name = "赵六";
    }

    @LogRecordDiffObject
    static class Ignored {
        @LogRecordDiffField(ignored = true)
        private String name = "ignored";
    }

    @LogRecordDiffObject(enableAllFields = false)
    static class Excluded {
        private String name = "excluded";
    }

    static class Unannotated {
        private String name = "unannotated";
    }
}
