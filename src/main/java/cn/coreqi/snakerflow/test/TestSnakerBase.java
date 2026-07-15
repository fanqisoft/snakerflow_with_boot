package cn.coreqi.snakerflow.test;

import cn.coreqi.snakerflow.SnakerflowApplication;
import cn.coreqi.snakerflow.core.IProcessService;
import cn.coreqi.snakerflow.core.IQueryService;
import cn.coreqi.snakerflow.core.SnakerEngine;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

/**
 * 测试辅助基类，提供execute的递归方法及SnakerEngine实例
 * @author yuqs
 * @since 1.0
 */
public class TestSnakerBase {
    protected String processId;
    protected static final ConfigurableApplicationContext CONTEXT = buildContext();
    protected SnakerEngine engine = getEngine();
    protected IProcessService processService = engine.process();
    protected IQueryService queryService = engine.query();

    protected SnakerEngine getEngine() {
        if (CONTEXT != null) {
            SnakerEngine bean = CONTEXT.getBeanProvider(SnakerEngine.class).getIfAvailable();
            if (bean != null) {
                return bean;
            }
        }
        throw new IllegalStateException("Spring 容器未初始化 ");
    }

    private static ConfigurableApplicationContext buildContext() {
        try {
            return new SpringApplicationBuilder(SnakerflowApplication.class)
                    .web(WebApplicationType.NONE)
                    .run();
        } catch (Exception e) {
            return null;
        }
    }
}
