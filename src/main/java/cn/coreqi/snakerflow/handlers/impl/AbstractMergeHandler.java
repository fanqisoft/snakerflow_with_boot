package cn.coreqi.snakerflow.handlers.impl;

import java.util.List;
import cn.coreqi.snakerflow.core.IQueryService;
import cn.coreqi.snakerflow.repository.QueryFilter;
import cn.coreqi.snakerflow.core.Execution;
import cn.coreqi.snakerflow.domain.entity.Order;
import cn.coreqi.snakerflow.domain.entity.Task;
import cn.coreqi.snakerflow.handlers.IHandler;
import cn.coreqi.snakerflow.domain.model.ProcessModel;
import cn.coreqi.snakerflow.domain.model.SubProcessModel;
import cn.coreqi.snakerflow.domain.model.TaskModel;

/**
 * 合并处理的抽象处理器
 * 需要子类提供查询无法合并的task集合的参数map
 * @author yuqs
 * @since 1.0
 */
public abstract class AbstractMergeHandler implements IHandler {
	public void handle(Execution execution) {
		/**
		 * 查询当前流程实例的无法参与合并的node列表
		 * 若所有中间node都完成，则设置为已合并状态，告诉model可继续执行join的输出变迁
		 */
		IQueryService queryService = execution.getEngine().query();
		Order order = execution.getOrder();
		ProcessModel model = execution.getModel();
		String[] activeNodes = findActiveNodes();
		boolean isSubProcessMerged = false;
		boolean isTaskMerged = false;
		
		if(model.containsNodeNames(SubProcessModel.class, activeNodes)) {
			QueryFilter filter = new QueryFilter().setParentId(order.getId())
					.setExcludedIds(new String[]{execution.getChildOrderId()});
			List<Order> orders = queryService.getActiveOrders(filter);
			//如果所有子流程都已完成，则表示可合并
			if(orders == null || orders.isEmpty()) {
				isSubProcessMerged = true;
			}
		} else {
			isSubProcessMerged = true;
		}
		if(isSubProcessMerged && model.containsNodeNames(TaskModel.class, activeNodes)) {
			QueryFilter filter = new QueryFilter().
					setOrderId(order.getId()).
					setExcludedIds(new String[]{execution.getTask().getId() }).
					setNames(activeNodes);
			List<Task> tasks = queryService.getActiveTasks(filter);
			if(tasks == null || tasks.isEmpty()) {
				//如果所有task都已完成，则表示可合并
				isTaskMerged = true;
			}
		}
		execution.setMerged(isSubProcessMerged && isTaskMerged);
	}

	/**
	 * 子类需要提供如何查询未合并任务的参数map
	 * @return
	 */
	protected abstract String[] findActiveNodes();
}
