package cn.coreqi.snakerflow.test.config;

import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import cn.coreqi.snakerflow.domain.entity.Process;
import cn.coreqi.snakerflow.domain.model.NodeModel;
import cn.coreqi.snakerflow.scheduling.IReminder;

/**
 * 共享的测试用 IReminder 配置。
 *
 * 放在 {@code cn.coreqi.snakerflow} 组件扫描范围内，由 Spring 自动加载到
 * 所有 @SpringBootTest 上下文，从而保证整个测试 JVM 内只有一个 IReminder
 * bean 定义。这样多个测试类（如 TestQuartz / TestQuartzNative）无需各自
 * @Import 同类型/同名 bean，避免 surefire 单 JVM 复用上下文时出现的
 * BeanDefinitionOverrideException。
 */
@Configuration
public class TestReminderConfig {
    public static final AtomicBoolean REMINDED = new AtomicBoolean(false);

    @Bean
    public IReminder testReminder() {
        return new IReminder() {
            @Override
            public void remind(Process process, String orderId, String taskId,
                    NodeModel nodeModel, Map<String, Object> data) {
                REMINDED.set(true);
                System.out.println(">>> ReminderJob fired, taskId=" + taskId);
            }
        };
    }
}
