package cn.coreqi.snakerflow;

import cn.coreqi.snakerflow.core.SnakerEngine;
import cn.coreqi.snakerflow.domain.entity.Order;
import cn.coreqi.snakerflow.domain.entity.Surrogate;
import cn.coreqi.snakerflow.domain.entity.Task;
import cn.coreqi.snakerflow.domain.model.TaskModel;
import cn.coreqi.snakerflow.repository.QueryFilter;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 完整模拟各类审批流程的全流程测试。
 *
 * 重要约定（必读）：
 * 1. 包名 com.wisdom.imd.tjaps.snakerflow.test 是 TJApsApp(com.wisdom.imd.tjaps) 的子包，
 *    @SpringBootTest 会沿包层级找到主配置类，无需手动指定 classes。
 * 2. 流程定义直接内嵌为字符串，避免依赖 resources 下的 .snaker 文件。
 * 3. assignee="xxx.operator" 写法：引擎会把 "xxx.operator" 作为 args 的 key 解析出审批人，
 *    传数组即表示多人（会签/加签/并行场景）。
 * 4. 推进流程必须用 engine.executeTask(...)，而【不是】 engine.task().complete(...)！
 *    - complete() 只结束任务、不驱动流程（源码注释明确写明）；
 *    - executeTask() 在结束后会调用 nodeModel.execute() 创建下一节点任务（task2 / 子流程 / 会签合并等）。
 *    - 仅“自由流”没有后续节点，保留 complete()（executeTask 会因找不到节点模型而 NPE）。
 * 5. 事务边界在各 @Transactional 的 service 方法上，每个 engine 调用返回后即提交（不要给测试类加
 *    @Transactional，否则 deploy 的待插入行不会被原生 SQL 查询看到，导致流程定义找不到）。
 * 6. 委托(代理)测试依赖 SurrogateInterceptor 已在引擎拦截器链中配置，否则代理人不会被自动加为参与者。
 */
@SpringBootTest
public class SnakerflowFlowTest {

    @Autowired
    private SnakerEngine engine;

    /** 部署内嵌 XML 流程定义 */
    private String deploy(String xml) throws Exception {
        try (ByteArrayInputStream in = new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8))) {
            return engine.process().deploy(in, "tester");
        }
    }

    /* ============================ 1. 简单串行（基准） ============================ */

    private static final String SIMPLE_PROCESS =
            "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"no\"?>\n" +
            "<process displayName=\"测试简单流程\" name=\"simple\">\n" +
            "  <start displayName=\"start1\" name=\"start1\">\n" +
            "    <transition name=\"transition1\" to=\"task1\"/>\n" +
            "  </start>\n" +
            "  <task assignee=\"operator1\" displayName=\"task1\" name=\"task1\" performType=\"ANY\">\n" +
            "    <transition name=\"transition2\" to=\"end1\"/>\n" +
            "  </task>\n" +
            "  <end displayName=\"end1\" name=\"end1\"/>\n" +
            "</process>";

    @Test
    public void fullProcessFlow() throws Exception {
        String processId = deploy(SIMPLE_PROCESS);
        assertNotNull(processId, "部署后应返回流程定义ID");
        System.out.println("==> 部署流程定义ID=" + processId);

        Map<String, Object> args = new HashMap<>();
        args.put("day", 3);
        Order order = engine.startInstanceByName("simple", null, "operator1", args);
        assertNotNull(order, "启动后应返回流程实例");
        assertNotNull(order.getId());
        System.out.println("==> 启动流程实例ID=" + order.getId());

        List<Task> tasks = engine.query().getActiveTasks(new QueryFilter().setOperator("operator1"));
        assertNotNull(tasks);
        assertEquals(1, tasks.size(), "应存在 1 个待办任务");
        Task task = tasks.get(0);
        System.out.println("==> 待办任务ID=" + task.getId() + "，流程实例ID=" + task.getOrderId());

        // executeTask 驱动流程：task1 -> end1
        engine.executeTask(task.getId(), "operator1", args);
        System.out.println("==> 任务完成，流程结束");

        List<Task> after = engine.query().getActiveTasks(new QueryFilter().setOrderId(order.getId()));
        assertTrue(after == null || after.isEmpty(), "流程结束后不应有待办任务");
        assertNotNull(engine.query().getHistOrder(order.getId()), "应存在对应的历史流程实例");
        System.out.println("==> 校验通过：流程跑通");
    }

    /* ============================ 2. 会签（performType=ALL） ============================ */
    // 注意：ALL 方式“每人一个任务”，所以会签节点会创建 N 个独立任务（每人一个），
    // 全部完成后节点才向下流转。下面循环完成全部任务即可。

    private static final String COUNTERSIGN_PROCESS =
            "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"no\"?>\n" +
            "<process displayName=\"测试会签\" name=\"countersign\">\n" +
            "  <start displayName=\"start1\" name=\"start1\">\n" +
            "    <transition name=\"t1\" to=\"review\"/>\n" +
            "  </start>\n" +
            "  <task assignee=\"review.operator\" displayName=\"会签审批\" name=\"review\" performType=\"ALL\">\n" +
            "    <transition name=\"t2\" to=\"end1\"/>\n" +
            "  </task>\n" +
            "  <end displayName=\"end1\" name=\"end1\"/>\n" +
            "</process>";

    @Test
    public void countersignFlow() throws Exception {
        deploy(COUNTERSIGN_PROCESS);

        // review.operator 解析为 3 人 => 会签节点创建 3 个独立任务（每人一个）
        Map<String, Object> args = new HashMap<>();
        args.put("review.operator", new String[]{"u1", "u2", "u3"});

        Order order = engine.startInstanceByName("countersign", null, "starter", args);
        assertNotNull(order);

        List<Task> tasks = engine.query().getActiveTasks(new QueryFilter().setOrderId(order.getId()));
        assertEquals(3, tasks.size(), "会签(ALL)应创建 3 个待办任务（每人一个）");
        System.out.println("==> 会签创建任务数=" + tasks.size());

        // 依次完成 3 个人的任务；节点在收齐（第 3 人）后才流转到 end1
        for (Task t : tasks) {
            String[] actors = engine.query().getTaskActorsByTaskId(t.getId());
            engine.executeTask(t.getId(), actors[0], args);
        }

        List<Task> after = engine.query().getActiveTasks(new QueryFilter().setOrderId(order.getId()));
        assertTrue(after == null || after.isEmpty(), "会签全部完成后不应有待办任务");
        assertNotNull(engine.query().getHistOrder(order.getId()), "会签完成后应生成历史流程实例");
        System.out.println("==> 校验通过：会签（3 人 ALL）全流程跑通");
    }

    /* ============================ 3. 分支（decision） ============================ */

    private static final String DECISION_PROCESS =
            "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"no\"?>\n" +
            "<process displayName=\"测试分支\" name=\"decision\">\n" +
            "  <start name=\"start1\">\n" +
            "    <transition name=\"t1\" to=\"decision1\"/>\n" +
            "  </start>\n" +
            "  <decision name=\"decision1\">\n" +
            "    <transition expr=\"${amount &lt;= 1000}\" name=\"toLow\" to=\"low\"/>\n" +
            "    <transition expr=\"${amount &gt; 1000}\" name=\"toHigh\" to=\"high\"/>\n" +
            "  </decision>\n" +
            "  <task assignee=\"low.operator\" name=\"low\" performType=\"ANY\">\n" +
            "    <transition name=\"t2\" to=\"end1\"/>\n" +
            "  </task>\n" +
            "  <task assignee=\"high.operator\" name=\"high\" performType=\"ANY\">\n" +
            "    <transition name=\"t3\" to=\"end1\"/>\n" +
            "  </task>\n" +
            "  <end name=\"end1\"/>\n" +
            "</process>";

    @Test
    public void decisionFlow() throws Exception {
        deploy(DECISION_PROCESS);

        // 覆盖两条分支：金额小走 low，金额大走 high
        decisionBranch(500, "low");
        decisionBranch(5000, "high");
        System.out.println("==> 校验通过：分支（decision）两条路径均跑通");
    }

    private void decisionBranch(int amount, String expectTaskName) {
        Map<String, Object> args = new HashMap<>();
        args.put("amount", amount);
        // 两条分支的审批人都在 args 里备好，实际只会用到被选中分支的那个
        args.put("low.operator", "operator1");
        args.put("high.operator", "operator1");

        Order order = engine.startInstanceByName("decision", null, "starter", args);
        List<Task> tasks = engine.query().getActiveTasks(new QueryFilter().setOrderId(order.getId()));
        assertEquals(1, tasks.size(), "决策后只应命中一条分支任务");
        assertEquals(expectTaskName, tasks.get(0).getTaskName(), "决策应命中分支 " + expectTaskName);

        // executeTask 驱动：分支任务 -> end1
        engine.executeTask(tasks.get(0).getId(), "operator1", args);
        List<Task> after = engine.query().getActiveTasks(new QueryFilter().setOrderId(order.getId()));
        assertTrue(after == null || after.isEmpty(), "分支任务完成后流程应结束");
        assertNotNull(engine.query().getHistOrder(order.getId()), "应生成历史流程实例");
    }

    /* ============================ 4. 子流程（subprocess） ============================ */

    private static final String CHILD_PROCESS =
            "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"no\"?>\n" +
            "<process displayName=\"测试子流程-子\" name=\"child\">\n" +
            "  <start name=\"start1\">\n" +
            "    <transition name=\"t1\" to=\"task1\"/>\n" +
            "  </start>\n" +
            "  <task assignee=\"task1.operator\" name=\"task1\" performType=\"ANY\">\n" +
            "    <transition name=\"t2\" to=\"end1\"/>\n" +
            "  </task>\n" +
            "  <end name=\"end1\"/>\n" +
            "</process>";

    private static final String SUBPROCESS_PROCESS =
            "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"no\"?>\n" +
            "<process displayName=\"测试子流程-父\" name=\"subprocess\">\n" +
            "  <start name=\"start1\">\n" +
            "    <transition name=\"t1\" to=\"task1\"/>\n" +
            "  </start>\n" +
            "  <task assignee=\"task1.operator\" name=\"task1\" performType=\"ANY\">\n" +
            "    <transition name=\"t2\" to=\"subprocess1\"/>\n" +
            "  </task>\n" +
            "  <subprocess name=\"subprocess1\" processName=\"child\">\n" +
            "    <transition name=\"t3\" to=\"end1\"/>\n" +
            "  </subprocess>\n" +
            "  <end name=\"end1\"/>\n" +
            "</process>";

    @Test
    public void subProcessFlow() throws Exception {
        // 必须先部署子流程，父流程的 <subprocess processName=\"child\"> 才能找到它
        deploy(CHILD_PROCESS);
        deploy(SUBPROCESS_PROCESS);

        Map<String, Object> args = new HashMap<>();
        args.put("task1.operator", new String[]{"operator1"}); // 父子流程的 task1 都用此解析

        Order order = engine.startInstanceByName("subprocess", null, "starter", args);

        // 父流程首任务
        List<Task> tasks = engine.query().getActiveTasks(new QueryFilter().setOrderId(order.getId()));
        assertEquals(1, tasks.size(), "父流程应存在 1 个待办任务");
        // executeTask 驱动：task1 -> subprocess1 节点 -> 同步启动子流程 -> 创建子任务
        engine.executeTask(tasks.get(0).getId(), "operator1", args);

        // 子流程被同步触发：子任务挂在不同的子流程实例上，按 operator 查询并完成
        List<Task> childTasks = engine.query().getActiveTasks(new QueryFilter().setOperator("operator1"));
        assertFalse(childTasks == null || childTasks.isEmpty(), "子流程任务应已创建");
        for (Task t : childTasks) {
            // executeTask 驱动：子 task1 -> 子 end1 -> 父 subprocess1 完成 -> 父 end1
            engine.executeTask(t.getId(), "operator1", args);
        }

        // 子流程结束 -> 父流程 subprocess 节点完成 -> 父流程结束
        List<Task> after = engine.query().getActiveTasks(new QueryFilter().setOrderId(order.getId()));
        assertTrue(after == null || after.isEmpty(), "子流程结束后父流程应结束");
        assertNotNull(engine.query().getHistOrder(order.getId()), "应生成历史流程实例");
        System.out.println("==> 校验通过：子流程（父->子->父）全流程跑通");
    }

    /* ============================ 5. 并行分支合并（fork/join） ============================ */

    private static final String FORKJOIN_PROCESS =
            "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"no\"?>\n" +
            "<process displayName=\"测试并行合并\" name=\"forkjoin\">\n" +
            "  <start name=\"start1\">\n" +
            "    <transition name=\"t1\" to=\"fork1\"/>\n" +
            "  </start>\n" +
            "  <fork name=\"fork1\">\n" +
            "    <transition name=\"t2\" to=\"task1\"/>\n" +
            "    <transition name=\"t3\" to=\"task2\"/>\n" +
            "    <transition name=\"t4\" to=\"task3\"/>\n" +
            "  </fork>\n" +
            "  <task assignee=\"task1.operator\" name=\"task1\" performType=\"ANY\">\n" +
            "    <transition name=\"t5\" to=\"join1\"/>\n" +
            "  </task>\n" +
            "  <task assignee=\"task2.operator\" name=\"task2\" performType=\"ANY\">\n" +
            "    <transition name=\"t6\" to=\"join2\"/>\n" +
            "  </task>\n" +
            "  <task assignee=\"task3.operator\" name=\"task3\" performType=\"ANY\">\n" +
            "    <transition name=\"t7\" to=\"join2\"/>\n" +
            "  </task>\n" +
            "  <join name=\"join2\">\n" +
            "    <transition name=\"t8\" to=\"join1\"/>\n" +
            "  </join>\n" +
            "  <join name=\"join1\">\n" +
            "    <transition name=\"t9\" to=\"end1\"/>\n" +
            "  </join>\n" +
            "  <end name=\"end1\"/>\n" +
            "</process>";

    @Test
    public void forkJoinFlow() throws Exception {
        deploy(FORKJOIN_PROCESS);

        Map<String, Object> args = new HashMap<>();
        // 三个并行任务都解析为 operator1，便于统一查询/完成
        args.put("task1.operator", new String[]{"operator1"});
        args.put("task2.operator", new String[]{"operator1"});
        args.put("task3.operator", new String[]{"operator1"});

        Order order = engine.startInstanceByName("forkjoin", null, "starter", args);

        // fork 后应同时存在 3 个并行任务
        List<Task> tasks = engine.query().getActiveTasks(new QueryFilter().setOrderId(order.getId()));
        assertEquals(3, tasks.size(), "fork 后应存在 3 个并行任务");

        // 完成全部并行任务（任意顺序），join 在收齐后才会流转到 end
        for (Task t : tasks) {
            engine.executeTask(t.getId(), "operator1", args);
        }

        List<Task> after = engine.query().getActiveTasks(new QueryFilter().setOrderId(order.getId()));
        assertTrue(after == null || after.isEmpty(), "join 收齐后流程应结束");
        assertNotNull(engine.query().getHistOrder(order.getId()), "应生成历史流程实例");
        System.out.println("==> 校验通过：并行分支合并（fork/join）全流程跑通");
    }

    /* ============================ 6. 自由流（freeflow） ============================ */
    // 自由流没有后续节点，用 complete() 结束单个自由任务即可（executeTask 会因找不到节点模型 NPE）。

    private static final String FREE_PROCESS =
            "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"no\"?>\n" +
            "<process displayName=\"自由流\" name=\"free\"/>\n";

    @Test
    public void freeFlow() throws Exception {
        deploy(FREE_PROCESS);

        // 自由流：流程定义无任何节点，先启动空实例，再动态创建自由任务
        Map<String, Object> args = new HashMap<>();
        args.put("task1.operator", new String[]{"operator1"});
        Order order = engine.startInstanceByName("free", null, "operator1", args);
        assertNotNull(order);

        TaskModel freeTask = new TaskModel();
        freeTask.setName("freeTask");
        freeTask.setDisplayName("自由任务");
        List<Task> freeTasks = engine.createFreeTask(order.getId(), "operator1", args, freeTask);
        assertFalse(freeTasks == null || freeTasks.isEmpty(), "应创建自由任务");

        for (Task t : freeTasks) {
            engine.task().complete(t.getId(), "operator1", args);
        }

        // 自由流没有 end 节点，演示完毕主动终止实例
        engine.order().terminate(order.getId());
        assertNotNull(engine.query().getHistOrder(order.getId()), "终止后应有历史流程实例");
        System.out.println("==> 校验通过：自由流（createFreeTask）全流程跑通");
    }

    /* ============================ 7. 驳回（reject） ============================ */
    // 该流程任务无 assignee，executeTask 时传任意 operator 即可（isAllowed 对无参与者任务返回 true）。

    private static final String REJECT_PROCESS =
            "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"no\"?>\n" +
            "<process displayName=\"测试驳回\" name=\"reject\">\n" +
            "  <start name=\"start1\">\n" +
            "    <transition name=\"t1\" to=\"task1\"/>\n" +
            "  </start>\n" +
            "  <task name=\"task1\" performType=\"ANY\">\n" +
            "    <transition name=\"t2\" to=\"task2\"/>\n" +
            "  </task>\n" +
            "  <task name=\"task2\" performType=\"ANY\">\n" +
            "    <transition name=\"t3\" to=\"decision1\"/>\n" +
            "  </task>\n" +
            "  <decision name=\"decision1\">\n" +
            "    <transition expr=\"number == 1\" name=\"t4\" to=\"task3\"/>\n" +
            "    <transition expr=\"number == 2\" name=\"t6\" to=\"task4\"/>\n" +
            "  </decision>\n" +
            "  <task name=\"task3\" performType=\"ANY\">\n" +
            "    <transition name=\"t5\" to=\"end1\"/>\n" +
            "  </task>\n" +
            "  <task name=\"task4\" performType=\"ANY\">\n" +
            "    <transition name=\"t7\" to=\"end1\"/>\n" +
            "  </task>\n" +
            "  <end name=\"end1\"/>\n" +
            "</process>";

    @Test
    public void rejectFlow() throws Exception {
        deploy(REJECT_PROCESS);

        Map<String, Object> args = new HashMap<>();
        args.put("number", 2); // 走 task4 分支

        // 无 assignee 的任务：启动后直接按 orderId 查询，executeTask 推进（operator 任意）
        Order order = engine.startInstanceByName("reject", null, null, args);
        List<Task> step1 = engine.query().getActiveTasks(new QueryFilter().setOrderId(order.getId()));
        assertEquals(1, step1.size(), "启动后应存在 task1");
        String task1Id = step1.get(0).getId();

        // task1 完成 -> task2（executeTask 驱动）
        engine.executeTask(task1Id, "operator1", args);
        List<Task> step2 = engine.query().getActiveTasks(new QueryFilter().setOrderId(order.getId()));
        assertEquals(1, step2.size(), "task1 完成后应存在 task2");
        Task task2 = step2.get(0);

        // 在 task2 上驳回至上一步（task1）
        // 注意：必须用 executeAndJumpTask(..., null)，它会先 execute 结束当前 task2，
        // 再在上一节点创建回退任务；直接调 task().rejectTask() 不会结束当前任务，导致出现 2 个活跃任务。
        List<Task> rejected = engine.executeAndJumpTask(task2.getId(), "operator1", args, null);
        assertFalse(rejected == null || rejected.isEmpty(), "驳回应生成上一步任务");

        // 驳回后存在“回到 task1”的任务，再次完成后应回到 task2
        List<Task> afterReject = engine.query().getActiveTasks(new QueryFilter().setOrderId(order.getId()));
        assertFalse(afterReject == null || afterReject.isEmpty(), "驳回后应存在回退任务");
        engine.executeTask(afterReject.get(0).getId(), "operator1", args);
        List<Task> backToTask2 = engine.query().getActiveTasks(new QueryFilter().setOrderId(order.getId()));
        assertEquals(1, backToTask2.size(), "再次处理后应回到 task2");

        // 走完 decision(number==2) -> task4 -> end（executeTask 驱动）
        engine.executeTask(backToTask2.get(0).getId(), "operator1", args);
        List<Task> task4 = engine.query().getActiveTasks(new QueryFilter().setOrderId(order.getId()));
        assertEquals(1, task4.size(), "应到达 task4");
        engine.executeTask(task4.get(0).getId(), "operator1", args);

        List<Task> end = engine.query().getActiveTasks(new QueryFilter().setOrderId(order.getId()));
        assertTrue(end == null || end.isEmpty(), "流程应结束");
        assertNotNull(engine.query().getHistOrder(order.getId()), "应生成历史流程实例");
        System.out.println("==> 校验通过：驳回（rejectTask）+ 全流程跑通");
    }

    /* ============================ 8. 加签（addTaskActor，动态增加审批人） ============================ */

    @Test
    public void addSignFlow() throws Exception {
        deploy(SIMPLE_PROCESS);

        Map<String, Object> args = new HashMap<>();
        args.put("operator1", "operator1");
        Order order = engine.startInstanceByName("simple", null, "operator1", args);
        String taskId = engine.query().getActiveTasks(new QueryFilter().setOrderId(order.getId())).get(0).getId();

        // 加签：动态增加 operator2、operator3 为共同审批人（同一任务，performType=ANY）
        engine.task().addTaskActor(taskId, "operator2", "operator3");
        String[] actors = engine.query().getTaskActorsByTaskId(taskId);
        assertEquals(3, actors.length, "加签后应有 3 个参与者");

        // 加签人（operator2）完成，executeTask 驱动流程到 end1
        engine.executeTask(taskId, "operator2", args);
        List<Task> after = engine.query().getActiveTasks(new QueryFilter().setOrderId(order.getId()));
        assertTrue(after == null || after.isEmpty(), "加签人完成后流程应结束");
        assertNotNull(engine.query().getHistOrder(order.getId()), "应生成历史流程实例");
        System.out.println("==> 校验通过：加签（addTaskActor）全流程跑通");
    }

    /* ============================ 9. 转办（transfer，移除原处理人、指定新处理人） ============================ */

    @Test
    public void transferFlow() throws Exception {
        deploy(SIMPLE_PROCESS);

        Map<String, Object> args = new HashMap<>();
        args.put("operator1", "operator1");
        Order order = engine.startInstanceByName("simple", null, "operator1", args);
        String taskId = engine.query().getActiveTasks(new QueryFilter().setOrderId(order.getId())).get(0).getId();

        // 转办：新增 operator2，并移除原处理人 operator1
        engine.task().addTaskActor(taskId, "operator2");
        engine.task().removeTaskActor(taskId, "operator1");
        String[] actors = engine.query().getTaskActorsByTaskId(taskId);
        assertEquals(1, actors.length, "转办后仅剩新处理人");
        assertEquals("operator2", actors[0], "转办后处理人应为 operator2");

        // 新处理人完成，executeTask 驱动流程到 end1
        engine.executeTask(taskId, "operator2", args);
        List<Task> after = engine.query().getActiveTasks(new QueryFilter().setOrderId(order.getId()));
        assertTrue(after == null || after.isEmpty(), "转办人完成后流程应结束");
        assertNotNull(engine.query().getHistOrder(order.getId()), "应生成历史流程实例");
        System.out.println("==> 校验通过：转办（transfer）全流程跑通");
    }

    /* ============================ 10. 委托（surrogate，代理人代处理） ============================ */

    private static final String SURROGATE_PROCESS =
            "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"no\"?>\n" +
            "<process displayName=\"测试委托代理\" name=\"surrogate\">\n" +
            "  <start name=\"start1\">\n" +
            "    <transition name=\"t1\" to=\"task1\"/>\n" +
            "  </start>\n" +
            "  <task assignee=\"task1.operator\" name=\"task1\" performType=\"ANY\">\n" +
            "    <transition name=\"t2\" to=\"end1\"/>\n" +
            "  </task>\n" +
            "  <end name=\"end1\"/>\n" +
            "</process>";

    @Test
    public void surrogateFlow() throws Exception {
        deploy(SURROGATE_PROCESS);

        // 配置委托：user1 授权 user2 在 surrogate 流程中代处理（需 SurrogateInterceptor 已启用）
        Surrogate surrogate = new Surrogate();
        surrogate.setId("surrogate-test-1"); // 固定 id，重复运行可幂等更新
        surrogate.setProcessName("surrogate");
        surrogate.setOperator("user1");
        surrogate.setSurrogate("user2");
        surrogate.setState(1);
        surrogate.setSdate("2020-01-01");
        surrogate.setEdate("2030-12-31");
        engine.manager().saveOrUpdate(surrogate);

        Map<String, Object> args = new HashMap<>();
        args.put("task1.operator", new String[]{"user1"});
        Order order = engine.startInstanceByName("surrogate", null, "user1", args);

        // 任务创建后，拦截器应将代理人 user2 自动加为参与者
        String taskId = engine.query().getActiveTasks(new QueryFilter().setOrderId(order.getId())).get(0).getId();
        String[] actors = engine.query().getTaskActorsByTaskId(taskId);
        boolean delegated = false;
        for (String a : actors) {
            if ("user2".equals(a)) { delegated = true; break; }
        }
        assertTrue(delegated, "委托代理后 user2 应被加为参与者");

        // 代理人可直接处理并结束流程（executeTask 驱动到 end1）
        engine.executeTask(taskId, "user2", args);
        List<Task> after = engine.query().getActiveTasks(new QueryFilter().setOrderId(order.getId()));
        assertTrue(after == null || after.isEmpty(), "代理人完成后流程应结束");
        assertNotNull(engine.query().getHistOrder(order.getId()), "应生成历史流程实例");
        System.out.println("==> 校验通过：委托代理（surrogate）全流程跑通");
    }
}
