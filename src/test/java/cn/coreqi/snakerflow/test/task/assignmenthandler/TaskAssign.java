package cn.coreqi.snakerflow.test.task.assignmenthandler;

import cn.coreqi.snakerflow.api.Assignment;
import cn.coreqi.snakerflow.core.Execution;
import cn.coreqi.snakerflow.domain.model.TaskModel;

/**
 * @author yuqs
 * @since 1.0
 */
public class TaskAssign extends Assignment {
	
	public Object assign(TaskModel model, Execution execution) {
        System.out.println(model);
		System.out.println(execution.getArgs());
		return "admin";
	}
}
