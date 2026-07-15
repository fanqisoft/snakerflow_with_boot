package cn.coreqi.snakerflow.service.impl;

import cn.coreqi.snakerflow.service.SnakerInterceptor;
import cn.coreqi.snakerflow.domain.entity.Task;
import cn.coreqi.snakerflow.common.util.StringHelper;
import cn.coreqi.snakerflow.core.Execution;
import cn.coreqi.snakerflow.core.ITaskService;
import cn.coreqi.snakerflow.core.SnakerEngine;

/**
 * 委托代理拦截器
 * 负责查询wf_surrogate表获取委托代理人，并通过addTaskActor设置为参与者
 * 这里是对新创建的任务通过添加参与者进行委托代理(即授权人、代理人都可处理任务)
 * 对于运行中且未处理的待办任务，可调用engine.task().addTaskActor方法
 * {@link ITaskService#addTaskActor(String, String...)}
 * @author yuqs
 * @since 1.4
 */
public class SurrogateInterceptor implements SnakerInterceptor {
	public void intercept(Execution execution) {
		SnakerEngine engine = execution.getEngine();
		for(Task task : execution.getTasks()) {
			if(task.getActorIds() == null) continue;
			for(String actor : task.getActorIds()) {
				if(StringHelper.isEmpty(actor)) continue;
				String agent = engine.manager().getSurrogate(actor, execution.getProcess().getName());
				if(StringHelper.isEmpty(agent)) continue;
				for(String a : agent.split(",")) {
					if(StringHelper.isNotEmpty(a) && !actor.equals(a)) {
						engine.task().addTaskActor(task.getId(), a);
					}
				}
			}
		}
	}

}
