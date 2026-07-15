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
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit4.SpringRunner;

import cn.coreqi.snakerflow.SnakerflowApplication;
import cn.coreqi.snakerflow.core.SnakerEngine;
import cn.coreqi.snakerflow.repository.QueryFilter;
import cn.coreqi.snakerflow.domain.entity.Order;
import cn.coreqi.snakerflow.common.util.StreamHelper;
import cn.coreqi.snakerflow.scheduling.IScheduler;
import cn.coreqi.snakerflow.scheduling.quartz.QuartzScheduler;
import cn.coreqi.snakerflow.test.config.TestReminderConfig;

/**
 * 验证“非 spring-quartz，直接用 quartz（native）模式”：
 * 通过 spring.snakerflow.scheduler-type=native 一键切换，
 * 确认 QuartzScheduler 真正调度并触发 ExecutorJob / ReminderJob。
 *
 * 测试用 IReminder 由 {@link TestReminderConfig} 统一提供（组件扫描自动加载）。
 */
@RunWith(SpringRunner.class)
@SpringBootTest(classes = SnakerflowApplication.class,
        properties = {"spring.snakerflow.scheduler-type=native"})
public class TestQuartzNative {

    @Autowired
    private SnakerEngine engine;

    @Autowired
    private IScheduler scheduler;

    @Test
    public void testNativeQuartzRuns() throws Exception {
        // 确认注入的是 native QuartzScheduler（直接使用 org.quartz 而非 Spring 托管）
        Assert.assertTrue("IScheduler 应为 native QuartzScheduler", scheduler instanceof QuartzScheduler);

        engine.process().deploy(StreamHelper.getStreamFromClasspath("test/time/expire/process.snaker"));

        Map<String, Object> args = new HashMap<String, Object>();
        args.put("task1.operator", new String[] { "1" });
        args.put("task1.expireTime", Date.from(LocalDateTime.of(2014, 4, 15, 9, 0)
                .atZone(ZoneId.systemDefault()).toInstant()));
        args.put("task1.reminderTime", Date.from(LocalDateTime.of(2014, 4, 15, 8, 57)
                .atZone(ZoneId.systemDefault()).toInstant()));

        TestReminderConfig.REMINDED.set(false);
        Order order = engine.startInstanceByName("expire", null, "2", args);
        System.out.println("order=" + order);

        boolean completed = false;
        for (int i = 0; i < 100; i++) {
            List<cn.coreqi.snakerflow.domain.entity.Task> tasks =
                    engine.query().getActiveTasks(new QueryFilter().setOrderId(order.getId()));
            if (tasks.isEmpty()) {
                completed = true;
                break;
            }
            Thread.sleep(100);
        }
        Assert.assertTrue("[native] Quartz ExecutorJob 未在预期时间内自动执行任务", completed);
        Assert.assertTrue("[native] Quartz ReminderJob 未触发 IReminder.remind()", TestReminderConfig.REMINDED.get());
    }
}
