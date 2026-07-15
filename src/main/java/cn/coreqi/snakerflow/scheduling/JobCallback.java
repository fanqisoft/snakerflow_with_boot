package cn.coreqi.snakerflow.scheduling;

import java.io.Serializable;
import java.util.List;
import cn.coreqi.snakerflow.domain.entity.Task;

/**
 * 任务job执行后的回调类
 * @author yuqs
 * @since 1.4
 */
public interface JobCallback extends Serializable {
	/**
	 * 回调函数
	 * @param taskId 当前任务id
	 * @param newTasks 新产生的任务集合
	 */
	void callback(String taskId, List<Task> newTasks);
}
