package cn.coreqi.snakerflow.handlers.impl;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import cn.coreqi.snakerflow.common.exception.SnakerException;
import cn.coreqi.snakerflow.service.SnakerInterceptor;
import cn.coreqi.snakerflow.core.Execution;
import cn.coreqi.snakerflow.integration.SpringContextHolder;
import cn.coreqi.snakerflow.domain.entity.Task;
import cn.coreqi.snakerflow.handlers.IHandler;
import cn.coreqi.snakerflow.domain.model.TaskModel;

/**
 * 任务创建操作的处理器
 * @author yuqs
 * @since 1.0
 */
public class CreateTaskHandler implements IHandler {
	private static final Logger log = LoggerFactory.getLogger(CreateTaskHandler.class);
	/**
	 * 任务模型
	 */
	private TaskModel model;
	
	/**
	 * 调用者需要提供任务模型
	 * @param model 模型
	 */
	public CreateTaskHandler(TaskModel model) {
		this.model = model;
	}
	
	/**
	 * 根据任务模型、执行对象，创建下一个任务，并添加到execution对象的tasks集合中
	 */
	public void handle(Execution execution) {
		List<Task> tasks = execution.getEngine().task().createTask(model, execution);
		execution.addTasks(tasks);
		/**
		 * 从服务上下文中查找任务拦截器列表，依次对task集合进行拦截处理
		 */
		List<SnakerInterceptor> interceptors = SpringContextHolder.getBeansOfType(SnakerInterceptor.class);
		try {
			for(SnakerInterceptor interceptor : interceptors) {
				interceptor.intercept(execution);
			}
		} catch(Exception e) {
			log.error("拦截器执行失败=" + e.getMessage());
			throw new SnakerException(e);
		}
	}
}
