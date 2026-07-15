package cn.coreqi.snakerflow.test.time.expire;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.quartz.Scheduler;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit4.SpringRunner;

import cn.coreqi.snakerflow.SnakerflowApplication;
import cn.coreqi.snakerflow.core.SnakerEngine;
import cn.coreqi.snakerflow.repository.QueryFilter;
import cn.coreqi.snakerflow.domain.entity.Order;
import cn.coreqi.snakerflow.common.util.StreamHelper;
import cn.coreqi.snakerflow.test.config.TestReminderConfig;

/**
 * 验证“由 Spring 托管的 quartz（spring 模式）”调度是否真正运行：
 * 1. Spring 托管的 org.quartz.Scheduler 已启动；
 * 2. ExecutorJob 能在到期时间触发并自动执行任务（task1 的 autoExecute=Y，流程走完）；
 * 3. ReminderJob 能在提醒时间触发并回调 IReminder.remind()。
 *
 * 测试用 IReminder 由 {@link TestReminderConfig} 统一提供（组件扫描自动加载）。
 */
@RunWith(SpringRunner.class)
@SpringBootTest(classes = SnakerflowApplication.class)
public class TestQuartz {

    @Autowired
    private SnakerEngine engine;

    @Autowired
    private Scheduler quartzScheduler;

    @Test
    public void testQuartzRuns() throws Exception {
        Assert.assertTrue("Quartz Scheduler 未启动", quartzScheduler.isStarted());

        engine.process().deploy(StreamHelper.getStreamFromClasspath("test/time/expire/process.snaker"));

        Map<String, Object> args = new HashMap<String, Object>();
        args.put("task1.operator", new String[] { "1" });
        // 过去的到期时间，Quartz 触发后应立刻自动执行 task1
        args.put("task1.expireTime", Date.from(LocalDateTime.of(2014, 4, 15, 9, 0)
                .atZone(ZoneId.systemDefault()).toInstant()));
        // 过去的提醒时间，Quartz 触发后应立刻回调 IReminder.remind()
        args.put("task1.reminderTime", Date.from(LocalDateTime.of(2014, 4, 15, 8, 57)
                .atZone(ZoneId.systemDefault()).toInstant()));

        TestReminderConfig.REMINDED.set(false);
        Order order = engine.startInstanceByName("expire", null, "2", args);
        System.out.println("order=" + order);

        boolean completed = false;
        for (int i = 0; i < 100; i++) { // 最多等待 10 秒
            List<cn.coreqi.snakerflow.domain.entity.Task> tasks =
                    engine.query().getActiveTasks(new QueryFilter().setOrderId(order.getId()));
            if (tasks.isEmpty()) {
                completed = true;
                break;
            }
            Thread.sleep(100);
        }
        Assert.assertTrue("Quartz ExecutorJob 未在预期时间内自动执行任务，调度可能未生效", completed);
        Assert.assertTrue("Quartz ReminderJob 未触发 IReminder.remind()", TestReminderConfig.REMINDED.get());
    }
}
