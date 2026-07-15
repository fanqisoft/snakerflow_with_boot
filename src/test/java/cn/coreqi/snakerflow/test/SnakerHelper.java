package cn.coreqi.snakerflow.test;

import cn.coreqi.snakerflow.SnakerflowApplication;
import cn.coreqi.snakerflow.core.SnakerEngine;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

/**
 * Snaker引擎帮助类（Spring 容器方式获取引擎）
 * @author yuqs
 * @since 1.0
 */
public class SnakerHelper {
	private static final ConfigurableApplicationContext CONTEXT = buildContext();
	private static final SnakerEngine engine = CONTEXT != null
			? CONTEXT.getBeanProvider(SnakerEngine.class).getIfAvailable()
			: null;

	private static ConfigurableApplicationContext buildContext() {
		try {
			return new SpringApplicationBuilder(SnakerflowApplication.class)
					.web(WebApplicationType.NONE)
					.run();
		} catch (Exception e) {
			throw new IllegalStateException("无法启动 SnakerFlow Spring 上下文", e);
		}
	}

	public static SnakerEngine getEngine() {
		if (engine == null) {
			throw new IllegalStateException("SnakerEngine 尚未从 Spring 容器初始化");
		}
		return engine;
	}
}
