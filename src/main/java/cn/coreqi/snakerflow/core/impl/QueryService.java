package cn.coreqi.snakerflow.core.impl;

import java.util.List;

import cn.coreqi.snakerflow.core.AccessService;
import cn.coreqi.snakerflow.core.IQueryService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import cn.coreqi.snakerflow.repository.Page;
import cn.coreqi.snakerflow.repository.QueryFilter;
import cn.coreqi.snakerflow.domain.entity.HistoryOrder;
import cn.coreqi.snakerflow.domain.entity.HistoryTask;
import cn.coreqi.snakerflow.domain.entity.HistoryTaskActor;
import cn.coreqi.snakerflow.domain.entity.Order;
import cn.coreqi.snakerflow.domain.entity.Task;
import cn.coreqi.snakerflow.domain.entity.TaskActor;
import cn.coreqi.snakerflow.domain.entity.WorkItem;
import cn.coreqi.snakerflow.common.util.AssertHelper;

/**
 * 查询服务实现类
 * @author yuqs
 * @since 1.0
 */
@Service
public class QueryService extends AccessService implements IQueryService {
	@Transactional(readOnly = true)
	public Order getOrder(String orderId) {
		return access().getOrder(orderId);
	}
	
	@Transactional(readOnly = true)
	public Task getTask(String taskId) {
		return access().getTask(taskId);
	}
	
	@Transactional(readOnly = true)
	public String[] getTaskActorsByTaskId(String taskId) {
		List<TaskActor> actors = access().getTaskActorsByTaskId(taskId);
		if(actors == null || actors.isEmpty()) return null;
		String[] actorIds = new String[actors.size()];
		for(int i = 0; i < actors.size(); i++) {
			TaskActor ta = actors.get(i);
			actorIds[i] = ta.getActorId();
		}
		return actorIds;
	}
	
	@Transactional(readOnly = true)
	public String[] getHistoryTaskActorsByTaskId(String taskId) {
		List<HistoryTaskActor> actors = access().getHistTaskActorsByTaskId(taskId);
		if(actors == null || actors.isEmpty()) return null;
		String[] actorIds = new String[actors.size()];
		for(int i = 0; i < actors.size(); i++) {
			HistoryTaskActor ta = actors.get(i);
			actorIds[i] = ta.getActorId();
		}
		return actorIds;
	}

	@Transactional(readOnly = true)
	public HistoryOrder getHistOrder(String orderId) {
		return access().getHistOrder(orderId);
	}

	@Transactional(readOnly = true)
	public HistoryTask getHistTask(String taskId) {
		return access().getHistTask(taskId);
	}
	
	@Transactional(readOnly = true)
	public List<Task> getActiveTasks(QueryFilter filter) {
		AssertHelper.notNull(filter);
		return access().getActiveTasks(null, filter);
	}
	
	@Transactional(readOnly = true)
	public List<Task> getActiveTasks(Page<Task> page, QueryFilter filter) {
		AssertHelper.notNull(filter);
		return access().getActiveTasks(page, filter);
	}
	
	@Transactional(readOnly = true)
	public List<Order> getActiveOrders(QueryFilter filter) {
		AssertHelper.notNull(filter);
		return access().getActiveOrders(null, filter);
	}
	
	@Transactional(readOnly = true)
	public List<Order> getActiveOrders(Page<Order> page, QueryFilter filter) {
		AssertHelper.notNull(filter);
		return access().getActiveOrders(page, filter);
	}
	
	@Transactional(readOnly = true)
	public List<HistoryOrder> getHistoryOrders(QueryFilter filter) {
		AssertHelper.notNull(filter);
		return access().getHistoryOrders(null, filter);
	}

	@Transactional(readOnly = true)
	public List<HistoryOrder> getHistoryOrders(Page<HistoryOrder> page, QueryFilter filter) {
		AssertHelper.notNull(filter);
		return access().getHistoryOrders(page, filter);
	}

	@Transactional(readOnly = true)
	public List<HistoryTask> getHistoryTasks(QueryFilter filter) {
		AssertHelper.notNull(filter);
		return access().getHistoryTasks(null, filter);
	}

	@Transactional(readOnly = true)
	public List<HistoryTask> getHistoryTasks(Page<HistoryTask> page, QueryFilter filter) {
		AssertHelper.notNull(filter);
		return access().getHistoryTasks(page, filter);
	}
	
	@Transactional(readOnly = true)
	public List<WorkItem> getWorkItems(Page<WorkItem> page, QueryFilter filter) {
		AssertHelper.notNull(filter);
		return access().getWorkItems(page, filter);
	}
	
	@Transactional(readOnly = true)
	public List<HistoryOrder> getCCWorks(Page<HistoryOrder> page, QueryFilter filter) {
		AssertHelper.notNull(filter);
		return access().getCCWorks(page, filter);
	}

	@Transactional(readOnly = true)
	public List<WorkItem> getHistoryWorkItems(Page<WorkItem> page, QueryFilter filter) {
		AssertHelper.notNull(filter);
		return access().getHistoryWorkItems(page, filter);
	}

	@Transactional(readOnly = true)
	public <T> T nativeQueryObject(Class<T> T, String sql, Object... args) {
		AssertHelper.notEmpty(sql);
		AssertHelper.notNull(T);
		return access().queryObject(T, sql, args);
	}

	@Transactional(readOnly = true)
	public <T> List<T> nativeQueryList(Class<T> T, String sql, Object... args) {
		AssertHelper.notEmpty(sql);
		AssertHelper.notNull(T);
		return access().queryList(T, sql, args);
	}

	@Transactional(readOnly = true)
	public <T> List<T> nativeQueryList(Page<T> page, Class<T> T, String sql,
			Object... args) {
		AssertHelper.notEmpty(sql);
		AssertHelper.notNull(T);
		return access().queryList(page, new QueryFilter(), T, sql, args);
	}
}
