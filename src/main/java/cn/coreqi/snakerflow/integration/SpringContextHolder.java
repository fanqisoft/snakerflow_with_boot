package cn.coreqi.snakerflow.integration;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeansException;
import java.util.WeakHashMap;

import org.springframework.beans.factory.annotation.AutowiredAnnotationBeanPostProcessor;
import org.springframework.beans.factory.config.AutowireCapableBeanFactory;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.stereotype.Component;

/**
 * 唯一的服务查找入口，直接委托 Spring 容器。
 * 替代原双 DI 体系中的自定义 {@code ServiceContext}/{@code Context} 抽象，
 * 仅保留 Spring 容器作为单一来源。
 *
 * @author yuqs
 * @since 1.0
 */
@Component
public class SpringContextHolder implements ApplicationContextAware {
	private static final Logger log = LoggerFactory.getLogger(SpringContextHolder.class);

	private static ApplicationContext applicationContext;

	@Override
	public void setApplicationContext(ApplicationContext applicationContext) throws BeansException {
		SpringContextHolder.applicationContext = applicationContext;
	}

	public static boolean isInitialized() {
		return applicationContext != null;
	}

	/**
	 * 还原全局 ApplicationContext（主要用于测试隔离，避免污染同一 JVM 内其它测试）。
	 */
	public static void resetApplicationContext(ApplicationContext applicationContext) {
		SpringContextHolder.applicationContext = applicationContext;
	}

	public static ApplicationContext getApplicationContext() {
		if (applicationContext == null) {
			throw new IllegalStateException("Spring ApplicationContext 尚未初始化");
		}
		return applicationContext;
	}

	/**
	 * 根据类型查找唯一 bean（无则返回 null）
	 */
	public static <T> T getBean(Class<T> clazz) {
		return getApplicationContext().getBeanProvider(clazz).getIfAvailable();
	}

	/**
	 * 根据名称与类型查找 bean
	 */
	public static <T> T getBean(String name, Class<T> clazz) {
		return getApplicationContext().getBean(name, clazz);
	}

	/**
	 * 根据类型查找所有 bean（按 Ordered 排序）
	 */
	public static <T> List<T> getBeansOfType(Class<T> clazz) {
		List<T> list = new ArrayList<T>();
		getApplicationContext().getBeanProvider(clazz).orderedStream().forEach(list::add);
		return list;
	}

	/**
	 * 根据类型查找所有 bean，返回以 bean 名为 key 的 Map。
	 */
	public static <T> Map<String, T> getBeansOfTypeMap(Class<T> clazz) {
		return getApplicationContext().getBeansOfType(clazz);
	}

	/**
	 * 对以 new 方式创建、不在 Spring 容器管理内的对象执行属性注入。
	 * 裸 ApplicationContext（如 GenericApplicationContext、部分测试上下文）不会自动注册
	 * AutowiredAnnotationBeanPostProcessor，导致 @Autowired 字段无法注入，
	 * 因此在此按需手动注册（基于实例去重，避免重复添加）。
	 */
	/**
	 * 记录已手动注册过 AutowiredAnnotationBeanPostProcessor 的 BeanFactory（按实例去重，避免全局静态误判）。
	 * 使用 WeakHashMap 避免持有容器强引用导致的内存泄漏。
	 */
	private static final WeakHashMap<ConfigurableListableBeanFactory, Boolean> autowiredBppRegistered =
			new WeakHashMap<ConfigurableListableBeanFactory, Boolean>();

	/**
	 * 对以 new 方式创建、不在 Spring 容器管理内的对象执行属性注入。
	 * 裸 ApplicationContext（如 GenericApplicationContext、部分测试上下文）不会自动注册
	 * AutowiredAnnotationBeanPostProcessor，导致 @Autowired 字段无法注入，
	 * 因此在此按需手动注册（按 BeanFactory 实例去重，避免重复添加，也避免“首个容器注册后其余容器不再注册”的全局误判）。
	 */
	public static <T> T autowireBean(T bean) {
		if (bean == null) {
			return null;
		}
		AutowireCapableBeanFactory beanFactory = getApplicationContext().getAutowireCapableBeanFactory();
		if (beanFactory instanceof ConfigurableListableBeanFactory) {
			ConfigurableListableBeanFactory configurableBeanFactory = (ConfigurableListableBeanFactory) beanFactory;
			synchronized (autowiredBppRegistered) {
				if (!autowiredBppRegistered.containsKey(configurableBeanFactory)) {
					AutowiredAnnotationBeanPostProcessor bpp = new AutowiredAnnotationBeanPostProcessor();
					bpp.setBeanFactory(configurableBeanFactory);
					configurableBeanFactory.addBeanPostProcessor(bpp);
					autowiredBppRegistered.put(configurableBeanFactory, Boolean.TRUE);
				}
			}
		}
		beanFactory.autowireBean(bean);
		return bean;
	}
}
