package cn.coreqi.snakerflow.test.spring;

import cn.coreqi.snakerflow.core.Execution;
import cn.coreqi.snakerflow.handlers.IHandler;
import cn.coreqi.snakerflow.domain.model.BaseModel;
import org.junit.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.support.RootBeanDefinition;
import org.springframework.context.support.GenericApplicationContext;
import cn.coreqi.snakerflow.integration.SpringContextHolder;

import org.junit.After;
import org.junit.BeforeClass;
import org.springframework.context.ApplicationContext;

import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertEquals;

public class SpringContextTest {
    /**
     * 本类会用裸 GenericApplicationContext 注册 SpringContextHolder 并 refresh，
     * 这会改写 SpringContextHolder 的全局静态 applicationContext。为避免污染同一 JVM 内其它测试，
     * 在进入本类前捕获原始上下文，每个测试结束后还原。
     */
    private static ApplicationContext originalContext;

    @BeforeClass
    public static void captureOriginalContext() {
        if (SpringContextHolder.isInitialized()) {
            originalContext = SpringContextHolder.getApplicationContext();
        }
    }

    @After
    public void restoreGlobalContext() {
        // 还原全局 SpringContextHolder.applicationContext，避免污染后续测试（如 TestModel / TestQuartz）
        SpringContextHolder.resetApplicationContext(originalContext);
    }

    @Test
    public void shouldPreferPrimaryBeanWhenMultipleMatches() {
        GenericApplicationContext context = new GenericApplicationContext();
        RootBeanDefinition primaryDefinition = new RootBeanDefinition(PrimarySampleService.class);
        primaryDefinition.setPrimary(true);
        RootBeanDefinition secondaryDefinition = new RootBeanDefinition(SecondarySampleService.class);
        context.registerBeanDefinition("primaryBean", primaryDefinition);
        context.registerBeanDefinition("secondaryBean", secondaryDefinition);
        context.registerBeanDefinition("springContextHolder", new RootBeanDefinition(SpringContextHolder.class));
        context.refresh();

        SampleService resolved = SpringContextHolder.getBean(SampleService.class);
        assertSame(context.getBean("primaryBean", SampleService.class), resolved);
    }

    @Test
    public void shouldAutowireHandlersCreatedOutsideSpring() {
        GenericApplicationContext context = new GenericApplicationContext();
        context.registerBean("sampleDependency", String.class, () -> "autowired");
        context.registerBeanDefinition("springContextHolder", new RootBeanDefinition(SpringContextHolder.class));
        context.refresh();

        AutowiredHandler handler = new AutowiredHandler();
        new TestableBaseModel().invokeFire(handler, null);
        assertEquals("autowired", handler.getDependency());
    }

    interface SampleService {
    }

    static class PrimarySampleService implements SampleService {
    }

    static class SecondarySampleService implements SampleService {
    }

    static class TestableBaseModel extends BaseModel {
        void invokeFire(IHandler handler, Execution execution) {
            super.fire(handler, execution);
        }
    }

    static class AutowiredHandler implements IHandler {
        @Autowired
        private String dependency;

        @Override
        public void handle(Execution execution) {
            this.dependency = dependency;
        }

        String getDependency() {
            return dependency;
        }
    }
}
