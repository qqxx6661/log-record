package cn.monitor4all.logRecord.springboot3.test;

import cn.monitor4all.logRecord.bean.LogDTO;
import cn.monitor4all.logRecord.springboot3.LogRecordAutoConfiguration;
import cn.monitor4all.logRecord.springboot3.test.bean.TestComplexUser;
import cn.monitor4all.logRecord.springboot3.test.bean.TestUser;
import cn.monitor4all.logRecord.springboot3.test.bean.diff.extend.TestDiffChildClass;
import cn.monitor4all.logRecord.springboot3.test.bean.diff.nested.TestDiffDuty;
import cn.monitor4all.logRecord.springboot3.test.bean.diff.nested.TestDiffJob;
import cn.monitor4all.logRecord.springboot3.test.bean.diff.nested.TestDiffUserParam;
import cn.monitor4all.logRecord.springboot3.test.service.OperatorIdGetService;
import cn.monitor4all.logRecord.springboot3.test.service.TestService;
import cn.monitor4all.logRecord.springboot3.test.utils.TestLogReceiver;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.context.annotation.PropertySource;
import org.springframework.test.context.ContextConfiguration;

import java.util.Arrays;

/**
 * 单元测试
 */
@SpringBootTest
@ContextConfiguration(classes = {
        LogRecordAutoConfiguration.class,
        TestLogReceiver.class,
        OperatorIdGetService.class,
        TestService.class,})
@PropertySource("classpath:testCommon.properties")
@EnableAspectJAutoProxy(proxyTargetClass = true)
public class OperationLogCommonTest {

    @Autowired
    private TestService testService;

    @Autowired
    private TestLogReceiver receiver;

    @Test
    public void testBizIdWithSpEL() {
        LogDTO logDTO = receiver.awaitLog("testBizIdWithSpEL",
                () -> testService.testBizIdWithSpEL("1"));

        Assertions.assertEquals(logDTO.getBizId(), "1");
    }

    @Test
    public void testBizIdWithRawString() {
        LogDTO logDTO = receiver.awaitLog("testBizIdWithRawString", testService::testBizIdWithRawString);

        Assertions.assertEquals(logDTO.getBizId(), "2");
    }

    @Test
    public void testTagWithSpEL() {
        LogDTO logDTO = receiver.awaitLog("testTagWithSpEL",
                () -> testService.testTagWithSpEL("tag1"));

        Assertions.assertEquals(logDTO.getTag(), "tag1");
    }

    @Test
    public void testTagWithRawString() {
        LogDTO logDTO = receiver.awaitLog("testTagWithRawString", testService::testTagWithRawString);

        Assertions.assertEquals(logDTO.getTag(), "tag2");
    }

    @Test
    public void testMsgWithSpEL() {
        LogDTO logDTO = receiver.awaitLog("testMsgWithSpEL",
                () -> testService.testMsgWithSpEL("李四", new TestUser(1, "name")));

        Assertions.assertEquals(logDTO.getMsg(), "将旧值张三更改为新值李四");
    }

    @Test
    public void testMsgWithSpELNull() {
        LogDTO logDTO = receiver.awaitLog("testMsgWithSpELNull", testService::testMsgWithSpELNull);

        Assertions.assertNull(logDTO.getMsg());
    }

    @Test
    public void testMsgWithRawString() {
        LogDTO logDTO = receiver.awaitLog("testMsgWithRawString", testService::testMsgWithRawString);

        Assertions.assertEquals(logDTO.getMsg(), "str");
    }

    @Test
    public void testMsgWithObject() {
        LogDTO logDTO = receiver.awaitLog("testMsgWithObject",
                () -> testService.testMsgWithObject(new TestUser(1, "张三")));

        Assertions.assertEquals(logDTO.getMsg(), "{\"id\":1,\"name\":\"张三\"}");
    }

    @Test
    public void testExtraWithSpEL() {
        LogDTO logDTO = receiver.awaitLog("testExtraWithSpEL",
                () -> testService.testExtraWithSpEL("李四", new TestUser(1, "name")));

        Assertions.assertEquals(logDTO.getExtra(), "将旧值张三更改为新值李四");
    }

    @Test
    public void testExtraWithSpELNull() {
        LogDTO logDTO = receiver.awaitLog("testExtraWithSpELNull", testService::testExtraWithSpELNull);

        Assertions.assertNull(logDTO.getExtra());
    }

    @Test
    public void testExtraWithRawString() {
        LogDTO logDTO = receiver.awaitLog("testExtraWithRawString", testService::testExtraWithRawString);

        Assertions.assertEquals(logDTO.getExtra(), "str");
    }

    @Test
    public void testExtraWithObject() {
        LogDTO logDTO = receiver.awaitLog("testExtraWithObject",
                () -> testService.testExtraWithObject(new TestUser(1, "张三")));

        Assertions.assertEquals(logDTO.getExtra(), "{\"id\":1,\"name\":\"张三\"}");
    }

    @Test
    public void testRecordReturnValueTrue() {
        LogDTO logDTO = receiver.awaitLog("testRecordReturnValueTrue", testService::testRecordReturnValueTrue);

        Assertions.assertEquals(logDTO.getReturnStr(), "\"returnStr\"");
    }

    @Test
    public void testRecordReturnValueFalse() {
        LogDTO logDTO = receiver.awaitLog("testRecordReturnValueFalse", testService::testRecordReturnValueFalse);

        Assertions.assertNull(logDTO.getReturnStr());
    }

    @Test
    public void testReturnObjectToJson() {
        LogDTO logDTO = receiver.awaitLog("testReturnObjectToJson", testService::testReturnObjectToJson);

        Assertions.assertEquals(logDTO.getReturnStr(), "{\"id\":1,\"name\":\"张三\"}");
    }

    @Test
    public void testMethodThrowException() {
        LogDTO logDTO = receiver.awaitLog("testMethodThrowException",
                () -> Assertions.assertThrows(RuntimeException.class, testService::testMethodThrowException));

        Assertions.assertEquals(logDTO.getException(), "testMethodThrowException");
    }

    @Test
    public void testStaticMethodWithCustomName() {
        LogDTO logDTO = receiver.awaitLog("testStaticMethodWithCustomName", testService::testStaticMethodWithCustomName);

        Assertions.assertEquals(logDTO.getBizId(), "testStaticMethodWithCustomName");
    }

    @Test
    public void testStaticMethodWithoutCustomName() {
        LogDTO logDTO = receiver.awaitLog("testStaticMethodWithoutCustomName", testService::testStaticMethodWithoutCustomName);

        Assertions.assertEquals(logDTO.getBizId(), "testStaticMethodWithoutCustomName");
    }

    @Test
    public void testOperatorIdWithSpEL() {
        LogDTO logDTO = receiver.awaitLog("testOperatorIdWithSpEL",
                () -> testService.testOperatorIdWithSpEL("001"));

        Assertions.assertEquals(logDTO.getOperatorId(), "001");
    }

    @Test
    public void testOperatorIdWithCustomOperatorIdGetService() {
        LogDTO logDTO = receiver.awaitLog("testOperatorIdWithCustomOperatorIdGetService", testService::testOperatorIdWithCustomOperatorIdGetService);

        Assertions.assertEquals(logDTO.getOperatorId(), "操作人");
    }

    @Test
    public void testExecuteBeforeFunc() {
        LogDTO logDTO = receiver.awaitLog("testExecuteBeforeFunc", testService::testExecuteBeforeFunc);

        Assertions.assertNull(logDTO.getTag());
    }

    @Test
    public void testExecuteAfterFunc() {
        LogDTO logDTO = receiver.awaitLog("testExecuteAfterFunc", testService::testExecuteAfterFunc);

        Assertions.assertEquals(logDTO.getTag(), "value");
    }

    @Test
    public void testLogRecordDiffField() {
        LogDTO logDTO = receiver.awaitLog("testLogRecordDiffField",
                () -> testService.testLogRecordDiffField(new TestUser(2, "李四")));

        Assertions.assertEquals(logDTO.getMsg(), "【用户工号】从【1】变成了【2】 【name】从【张三】变成了【李四】");
        Assertions.assertEquals(logDTO.getDiffDTOList().get(0).getOldClassName(), "cn.monitor4all.logRecord.springboot3.test.bean.TestUser");
        Assertions.assertEquals(logDTO.getDiffDTOList().get(0).getOldClassAlias(), "用户信息实体");
        Assertions.assertEquals(logDTO.getDiffDTOList().get(0).getDiffFieldDTOList().get(0).getFieldName(), "id");
        Assertions.assertEquals(logDTO.getDiffDTOList().get(0).getDiffFieldDTOList().get(0).getOldFieldAlias(), "用户工号");
        Assertions.assertEquals(logDTO.getDiffDTOList().get(0).getDiffFieldDTOList().get(0).getNewFieldAlias(), "用户工号");
        Assertions.assertEquals(logDTO.getDiffDTOList().get(0).getDiffFieldDTOList().get(0).getOldValue(), 1);
        Assertions.assertEquals(logDTO.getDiffDTOList().get(0).getDiffFieldDTOList().get(0).getNewValue(), 2);
    }

    @Test
    public void testLogRecordDiffObject() {
        LogDTO logDTO = receiver.awaitLog("testLogRecordDiffObject",
                () -> testService.testLogRecordDiffObject(new TestComplexUser(2, null, 20, Arrays.asList("小李四", "大李四"), "后端")));

        Assertions.assertEquals(logDTO.getMsg(), "【用户工号】从【1】变成了【2】 【name】从【张三】变成了【 】 【age】从【 】变成了【20】 【nickNameList】从【[小张三, 大张三]】变成了【[小李四, 大李四]】");
        Assertions.assertEquals(logDTO.getDiffDTOList().get(0).getOldClassName(), "cn.monitor4all.logRecord.springboot3.test.bean.TestComplexUser");
        Assertions.assertEquals(logDTO.getDiffDTOList().get(0).getOldClassAlias(), "用户信息复杂实体");
        Assertions.assertEquals(logDTO.getDiffDTOList().get(0).getDiffFieldDTOList().get(0).getFieldName(), "id");
        Assertions.assertEquals(logDTO.getDiffDTOList().get(0).getDiffFieldDTOList().get(0).getOldFieldAlias(), "用户工号");
        Assertions.assertEquals(logDTO.getDiffDTOList().get(0).getDiffFieldDTOList().get(0).getNewFieldAlias(), "用户工号");
        Assertions.assertEquals(logDTO.getDiffDTOList().get(0).getDiffFieldDTOList().get(0).getOldValue(), 1);
        Assertions.assertEquals(logDTO.getDiffDTOList().get(0).getDiffFieldDTOList().get(0).getNewValue(), 2);
    }

    @Test
    public void testLogRecordDiffIgnoreField() {
        LogDTO logDTO = receiver.awaitLog("testLogRecordDiffIgnoreField",
                () -> testService.testLogRecordDiffIgnoreField(new TestComplexUser(2, null, 20, Arrays.asList("小李四", "大李四"), "后端")));

        Assertions.assertEquals(logDTO.getMsg(), "【用户工号】从【1】变成了【2】 【name】从【张三】变成了【 】 【age】从【 】变成了【20】 【nickNameList】从【[小张三, 大张三]】变成了【[小李四, 大李四]】");
        Assertions.assertEquals(logDTO.getDiffDTOList().get(0).getOldClassName(), "cn.monitor4all.logRecord.springboot3.test.bean.TestComplexUser");
        Assertions.assertEquals(logDTO.getDiffDTOList().get(0).getOldClassAlias(), "用户信息复杂实体");
        Assertions.assertEquals(logDTO.getDiffDTOList().get(0).getDiffFieldDTOList().get(0).getFieldName(), "id");
        Assertions.assertEquals(logDTO.getDiffDTOList().get(0).getDiffFieldDTOList().get(0).getOldFieldAlias(), "用户工号");
        Assertions.assertEquals(logDTO.getDiffDTOList().get(0).getDiffFieldDTOList().get(0).getNewFieldAlias(), "用户工号");
        Assertions.assertEquals(logDTO.getDiffDTOList().get(0).getDiffFieldDTOList().get(0).getOldValue(), 1);
        Assertions.assertEquals(logDTO.getDiffDTOList().get(0).getDiffFieldDTOList().get(0).getNewValue(), 2);
    }

    @Test
    public void testLogRecordDiffNestedClass() {
        LogDTO logDTO = receiver.awaitLog("testLogRecordDiffNestedClass",
                () -> testService.testLogRecordDiffNestedClass(generateTestDiffUserParam()));

        Assertions.assertEquals(logDTO.getMsg(), "【id】从【2】变成了【3】 【name】从【小张三】变成了【小李四】" +
                " 【jobList】从【[TestDiffJob(jobId=22, jobName=222, dutyList=[TestDiffDuty(dutyId=222, dutyName=222)])]】" +
                "变成了【[TestDiffJob(jobId=22, jobName=222, dutyList=[TestDiffDuty(dutyId=333, dutyName=222)])]】");
        Assertions.assertEquals(logDTO.getDiffDTOList().get(0).getOldClassName(), "cn.monitor4all.logRecord.springboot3.test.bean.diff.nested.TestDiffUserVO");
        Assertions.assertEquals(logDTO.getDiffDTOList().get(0).getOldClassAlias(), "用户信息嵌套展示实体");
        Assertions.assertEquals(logDTO.getDiffDTOList().get(0).getNewClassName(), "cn.monitor4all.logRecord.springboot3.test.bean.diff.nested.TestDiffUserParam");
        Assertions.assertEquals(logDTO.getDiffDTOList().get(0).getNewClassAlias(), "用户信息嵌套入参实体");
        Assertions.assertEquals(logDTO.getDiffDTOList().get(0).getDiffFieldDTOList().get(0).getFieldName(), "id");
        Assertions.assertEquals(logDTO.getDiffDTOList().get(0).getDiffFieldDTOList().get(0).getOldValue(), 2);
        Assertions.assertEquals(logDTO.getDiffDTOList().get(0).getDiffFieldDTOList().get(0).getNewValue(), 3);
    }

    @Test
    public void testMultipleDiff() {
        LogDTO logDTO = receiver.awaitLog("testMultipleDiff",
                () -> testService.testMultipleDiff(new TestUser(2, "李四")));

        Assertions.assertEquals(logDTO.getMsg(), "第一个DIFF：【用户工号】从【1】变成了【2】 【name】从【张三】变成了【李四】第二个DIFF【用户工号】从【3】变成了【2】 【name】从【王五】变成了【李四】");
        Assertions.assertEquals(logDTO.getDiffDTOList().get(0).getOldClassName(), "cn.monitor4all.logRecord.springboot3.test.bean.TestUser");
        Assertions.assertEquals(logDTO.getDiffDTOList().get(0).getOldClassAlias(), "用户信息实体");
        Assertions.assertEquals(logDTO.getDiffDTOList().get(0).getDiffFieldDTOList().get(0).getFieldName(), "id");
        Assertions.assertEquals(logDTO.getDiffDTOList().get(0).getDiffFieldDTOList().get(0).getOldFieldAlias(), "用户工号");
        Assertions.assertEquals(logDTO.getDiffDTOList().get(0).getDiffFieldDTOList().get(0).getNewFieldAlias(), "用户工号");
        Assertions.assertEquals(logDTO.getDiffDTOList().get(0).getDiffFieldDTOList().get(0).getOldValue(), 1);
        Assertions.assertEquals(logDTO.getDiffDTOList().get(0).getDiffFieldDTOList().get(0).getNewValue(), 2);
    }

    @Test
    public void testExtendClassDiff() {
        TestDiffChildClass testDiffChildClass = new TestDiffChildClass();
        testDiffChildClass.setParamFromParent("newObject parentParam");
        testDiffChildClass.setParamFromChild("newObject childParam");
        LogDTO logDTO = receiver.awaitLog("testExtendClassDiff",
                () -> testService.testExtendClassDiff(testDiffChildClass));

        Assertions.assertEquals(logDTO.getMsg(), "【paramFromChild】从【oldObject childParam】变成了【newObject childParam】 【paramFromParent】从【oldObject parentParam】变成了【newObject parentParam】");
        Assertions.assertEquals(logDTO.getDiffDTOList().get(0).getOldClassName(), "cn.monitor4all.logRecord.springboot3.test.bean.diff.extend.TestDiffChildClass");
        Assertions.assertEquals(logDTO.getDiffDTOList().get(0).getOldClassAlias(), "DIFF测试类子类");
        Assertions.assertEquals(logDTO.getDiffDTOList().get(0).getDiffFieldDTOList().get(0).getFieldName(), "paramFromChild");
        Assertions.assertEquals(logDTO.getDiffDTOList().get(0).getDiffFieldDTOList().get(0).getOldValue(), "oldObject childParam");
        Assertions.assertEquals(logDTO.getDiffDTOList().get(0).getDiffFieldDTOList().get(0).getNewValue(), "newObject childParam");
    }

    @Test
    public void testConditionTrue() {
        LogDTO logDTO = receiver.awaitLog("testConditionTrue",
                () -> testService.testConditionTrue(new TestUser(1, "张三")));

        Assertions.assertEquals(logDTO.getBizId(), "1");
    }

    @Test
    public void testCustomSuccessTrue() {
        LogDTO logDTO = receiver.awaitLog("testCustomSuccessTrue",
                () -> testService.testCustomSuccessTrue(new TestUser(1, "张三")));

        Assertions.assertEquals(logDTO.getSuccess(), true);
    }

    @Test
    public void testCustomSuccessFalse() {
        LogDTO logDTO = receiver.awaitLog("testCustomSuccessFalse",
                () -> testService.testCustomSuccessFalse(new TestUser(1, "张三")));

        Assertions.assertEquals(logDTO.getSuccess(), false);
    }

    @Test
    public void testDefaultParamReturn() {
        LogDTO logDTO = receiver.awaitLog("testDefaultParamReturn", testService::testDefaultParamReturn);

        Assertions.assertEquals(logDTO.getSuccess(), true);
        Assertions.assertEquals(logDTO.getMsg(), "{\"id\":1,\"name\":\"张三\"}");
    }

    @Test
    public void testDefaultParamErrorMsg() {
        LogDTO logDTO = receiver.awaitLog("testDefaultParamErrorMsg",
                () -> Assertions.assertThrows(RuntimeException.class, testService::testDefaultParamErrorMsg));

        Assertions.assertEquals(logDTO.getSuccess(), false);
        Assertions.assertEquals(logDTO.getMsg(), "testDefaultParamErrorMsg");
    }

    @Test
    public void testConstantWithSpEL() {
        LogDTO logDTO = receiver.awaitLog("testConstantWithSpEL", testService::testConstantWithSpEL);

        Assertions.assertEquals(logDTO.getTag(), "type1");
    }

    @Test
    public void testEnumWithSpEL1() {
        LogDTO logDTO = receiver.awaitLog("testEnumWithSpEL1", testService::testEnumWithSpEL1);

        Assertions.assertEquals(logDTO.getTag(), "TYPE1");
    }

    @Test
    public void testEnumWithSpEL2() {
        LogDTO logDTO = receiver.awaitLog("testEnumWithSpEL2", testService::testEnumWithSpEL2);

        Assertions.assertEquals(logDTO.getTag(), "type1");
    }

    @Test
    public void testEnumWithSpEL3() {
        LogDTO logDTO = receiver.awaitLog("testEnumWithSpEL3", testService::testEnumWithSpEL3);

        Assertions.assertEquals(logDTO.getTag(), "枚举1");
    }

    @Test
    public void testSpELInLogRecordContext() {
        LogDTO logDTO = receiver.awaitLog("testSpELInLogRecordContext", testService::testSpELInLogRecordContext);

        Assertions.assertEquals(logDTO.getMsg(), "customValue");
    }

    @Test
    public void testLogRecordContextTransmittableThreadLocal() {
        LogDTO logDTO = receiver.awaitLog("testLogRecordContextTransmittableThreadLocal", testService::testLogRecordContextTransmittableThreadLocal);

        Assertions.assertEquals(logDTO.getMsg(), "customValue");
    }

    @Test
    public void testMapUseInLogRecordContext() {
        LogDTO logDTO = receiver.awaitLog("testMapUseInLogRecordContext", testService::testMapUseInLogRecordContext);

        Assertions.assertEquals(logDTO.getMsg(), "{\"customKey\":\"customValue\"}");
    }

    private TestDiffUserParam generateTestDiffUserParam() {
        TestDiffUserParam testDiffUserParam = new TestDiffUserParam();
        testDiffUserParam.setId(3);
        testDiffUserParam.setName("小李四");
        testDiffUserParam.setAge(2);
        TestDiffJob testDiffJob = new TestDiffJob();
        testDiffJob.setJobId(22);
        testDiffJob.setJobName("222");
        TestDiffDuty testDiffDuty = new TestDiffDuty();
        testDiffDuty.setDutyId(333);
        testDiffDuty.setDutyName("222");
        testDiffJob.setDutyList(Arrays.asList(testDiffDuty));
        testDiffUserParam.setJobList(Arrays.asList(testDiffJob));
        return testDiffUserParam;
    }
}
