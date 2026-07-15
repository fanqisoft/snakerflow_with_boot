package cn.coreqi.snakerflow.core.impl;

import java.util.List;
import java.util.Set;
import java.util.HashSet;
import java.util.LinkedHashSet;

import cn.coreqi.snakerflow.core.AccessService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import cn.coreqi.snakerflow.core.IManagerService;
import cn.coreqi.snakerflow.repository.Page;
import cn.coreqi.snakerflow.repository.QueryFilter;
import cn.coreqi.snakerflow.domain.entity.Surrogate;
import cn.coreqi.snakerflow.common.util.AssertHelper;
import cn.coreqi.snakerflow.common.util.DateHelper;
import cn.coreqi.snakerflow.common.util.StringHelper;

/**
 * 管理服务类
 * @author yuqs
 * @since 1.4
 */
@Service
public class ManagerService extends AccessService implements IManagerService {
	@Transactional
	public void saveOrUpdate(Surrogate surrogate) {
		AssertHelper.notNull(surrogate);
		surrogate.setState(STATE_ACTIVE);
		if(StringHelper.isEmpty(surrogate.getId())) {
			surrogate.setId(StringHelper.getPrimaryKey());
			access().saveSurrogate(surrogate);
		} else {
			access().updateSurrogate(surrogate);
		}
	}

	@Transactional
	public void deleteSurrogate(String id) {
		Surrogate surrogate = getSurrogate(id);
		AssertHelper.notNull(surrogate);
		access().deleteSurrogate(surrogate);
	}

	@Transactional(readOnly = true)
	public Surrogate getSurrogate(String id) {
		return access().getSurrogate(id);
	}
	
	@Transactional(readOnly = true)
	public List<Surrogate> getSurrogate(QueryFilter filter) {
		AssertHelper.notNull(filter);
		return access().getSurrogate(null, filter);
	}

	@Transactional(readOnly = true)
	public List<Surrogate> getSurrogate(Page<Surrogate> page, QueryFilter filter) {
		AssertHelper.notNull(filter);
		return access().getSurrogate(page, filter);
	}
	
	@Transactional(readOnly = true)
	public String getSurrogate(String operator, String processName) {
		AssertHelper.notEmpty(operator);
		Set<String> agents = new LinkedHashSet<String>();
		resolveSurrogate(operator, processName, agents, new HashSet<String>());
		agents.remove(operator);
		if(agents.isEmpty()) return "";
		return StringHelper.getStringByArray(agents.toArray(new String[0]));
	}

	/**
	 * 递归解析指定操作人的委托代理链，收集所有层级的代理人。
	 * 通过visited集合防止循环委托(如A->B->A)导致的无限递归与栈溢出。
	 * @param operator 当前委托方
	 * @param processName 流程名称(可为空)
	 * @param agents 收集到的代理人集合(去重、保序)
	 * @param visited 已访问的委托方集合，用于环检测
	 */
	private void resolveSurrogate(String operator, String processName, Set<String> agents, Set<String> visited) {
		if(!visited.add(operator)) {
			return;
		}
		QueryFilter filter = new QueryFilter().
				setOperator(operator).
				setOperateTime(DateHelper.getTime());
		if(StringHelper.isNotEmpty(processName)) {
			filter.setName(processName);
		}
		List<Surrogate> surrogates = getSurrogate(filter);
		if(surrogates == null || surrogates.isEmpty()) return;
		for(Surrogate surrogate : surrogates) {
			String agent = surrogate.getSurrogate();
			if(StringHelper.isNotEmpty(agent)) {
				agents.add(agent);
				resolveSurrogate(agent, processName, agents, visited);
			}
		}
	}
}
