package cn.coreqi.snakerflow.test;

import java.io.InputStream;
import java.util.List;

import cn.coreqi.snakerflow.common.exception.SnakerException;
import cn.coreqi.snakerflow.common.util.AssertHelper;
import cn.coreqi.snakerflow.common.util.DateHelper;
import cn.coreqi.snakerflow.common.util.StreamHelper;
import cn.coreqi.snakerflow.common.util.StringHelper;
import cn.coreqi.snakerflow.core.AccessService;
import cn.coreqi.snakerflow.core.IProcessService;
import cn.coreqi.snakerflow.core.SnakerEngine;
import cn.coreqi.snakerflow.core.impl.ProcessService;
import cn.coreqi.snakerflow.domain.entity.HistoryOrder;
import cn.coreqi.snakerflow.domain.model.ProcessModel;
import cn.coreqi.snakerflow.parser.ModelParser;
import cn.coreqi.snakerflow.repository.Page;
import cn.coreqi.snakerflow.repository.QueryFilter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import cn.coreqi.snakerflow.domain.entity.Process;

/**
 * 流程定义业务类
 * @author yuqs
 * @since 1.0
 */
@Service
public class ProcessService_redis extends AccessService implements IProcessService {
	private static final Logger log = LoggerFactory.getLogger(ProcessService.class);
	private static final String DEFAULT_SEPARATOR = ".";
	/**
	 * 流程定义对象cache名称（Redis Hash：field=name.version, value=Process）
	 */
	private static final String CACHE_ENTITY = "snaker.process.entity";
	/**
	 * 流程id、name的cache名称（Redis Hash：field=id, value=name.version）
	 */
	private static final String CACHE_NAME = "snaker.process.name";

	/**
	 * 由外部项目提供的 RedisTemplate（仅此缓存实现）。
	 * required=false 兜底：未注入时缓存自动降级为“仅查库”，不会因缺少 Bean 启动失败。
	 */
	@Autowired(required = false)
	private RedisTemplate<String, Object> redisTemplate;

	/**
	 * 流程引擎门面。使用 {@code @Lazy} 打破与引擎之间的构造期循环依赖；
	 * 仅用于无 Execution 上下文的顶层方法（如 cascadeRemove）中调用兄弟服务。
	 */
	@Lazy
	@Autowired
	private SnakerEngine engine;


	@Transactional(readOnly = true)
	public void check(Process process, String idOrName) {
		AssertHelper.notNull(process, "指定的流程定义[id/name=" + idOrName + "]不存在");
		if(process.getState() != null && process.getState() == 0) {
			throw new IllegalArgumentException("指定的流程定义[id/name=" + idOrName +
					",version=" + process.getVersion() + "]为非活动状态");
		}
	}

	/**
	 * 保存process实体对象
	 */
	@Transactional
	public void saveProcess(Process process) {
		access().saveProcess(process);
	}

	/**
	 * 更新process的类别
	 */
	@Transactional
	public void updateType(String id, String type) {
        Process entity = getProcessById(id);
        entity.setType(type);
		access().updateProcessType(id, type);
        cache(entity);
	}

	/**
	 * 根据id获取process对象
	 * 先通过cache获取，如果返回空，就从数据库读取并put
	 */
	@Transactional(readOnly = true)
	public Process getProcessById(String id) {
		AssertHelper.notEmpty(id);
		Process entity = null;
		String processName = null;
		if(redisTemplate != null) {
			processName = (String) redisTemplate.opsForHash().get(CACHE_NAME, id);
			if(StringHelper.isNotEmpty(processName)) {
				entity = (Process) redisTemplate.opsForHash().get(CACHE_ENTITY, processName);
			}
		}
		if(entity != null) {
			if(log.isDebugEnabled()) {
				log.debug("obtain process[id={}] from cache.", id);
			}
			return entity;
		}
		entity = access().getProcess(id);
		if(entity != null) {
			if(log.isDebugEnabled()) {
				log.debug("obtain process[id={}] from database.", id);
			}
			cache(entity);
		}
		return entity;
	}

	/**
	 * 根据name获取process对象
	 * 先通过cache获取，如果返回空，就从数据库读取并put
	 */
	@Transactional(readOnly = true)
	public Process getProcessByName(String name) {
		return getProcessByVersion(name, null);
	}

	/**
	 * 根据name获取process对象
	 * 先通过cache获取，如果返回空，就从数据库读取并put
	 */
	@Transactional(readOnly = true)
	public Process getProcessByVersion(String name, Integer version) {
		AssertHelper.notEmpty(name);
		if(version == null) {
			version = access().getLatestProcessVersion(name);
		}
		if(version == null) {
			version = 0;
		}
		Process entity = null;
		String processName = name + DEFAULT_SEPARATOR + version;
		if(redisTemplate != null) {
			entity = (Process) redisTemplate.opsForHash().get(CACHE_ENTITY, processName);
		}
		if(entity != null) {
			if(log.isDebugEnabled()) {
				log.debug("obtain process[name={}] from cache.", processName);
			}
			return entity;
		}

		List<Process> processs = access().getProcesss(null, new QueryFilter().setName(name).setVersion(version));
		if(processs != null && !processs.isEmpty()) {
			if(log.isDebugEnabled()) {
				log.debug("obtain process[name={}] from database.", processName);
			}
			entity = processs.get(0);
			cache(entity);
		}
		return entity;
	}

	/**
	 * 根据流程定义xml的输入流解析为字节数组，保存至数据库中，并且put到缓存中
	 * @param input 定义输入流
	 */
	@Transactional
	public String deploy(InputStream input) {
		return deploy(input, null);
	}

	/**
	 * 根据流程定义xml的输入流解析为字节数组，保存至数据库中，并且put到缓存中
	 * @param input 定义输入流
	 * @param creator 创建人
	 */
	@Transactional
	public String deploy(InputStream input, String creator) {
		AssertHelper.notNull(input);
		try {
			byte[] bytes = StreamHelper.readBytes(input);
			ProcessModel model = ModelParser.parse(bytes);
			Integer version = access().getLatestProcessVersion(model.getName());
			Process entity = new Process();
			entity.setId(StringHelper.getPrimaryKey());
			if(version == null || version < 0) {
				entity.setVersion(0);
			} else {
				entity.setVersion(version + 1);
			}
			entity.setState(STATE_ACTIVE);
			entity.setModel(model);
			entity.setContent(bytes);
			entity.setCreateTime(DateHelper.getTime());
			entity.setCreator(creator);
			saveProcess(entity);
			cache(entity);
			return entity.getId();
		} catch(Exception e) {
			e.printStackTrace();
			log.error(e.getMessage());
			throw new SnakerException(e.getMessage(), e.getCause());
		}
	}

	/**
	 * 根据流程定义id、xml的输入流解析为字节数组，保存至数据库中，并且重新put到缓存中
	 * @param input 定义输入流
	 */
	@Transactional
	public void redeploy(String id, InputStream input) {
		AssertHelper.notNull(input);
		Process entity = access().getProcess(id);
		AssertHelper.notNull(entity);
		try {
			byte[] bytes = StreamHelper.readBytes(input);
			ProcessModel model = ModelParser.parse(bytes);
			String oldProcessName = entity.getName();
			entity.setModel(model);
			entity.setContent(bytes);
			access().updateProcess(entity);
			if(!oldProcessName.equalsIgnoreCase(entity.getName()) && redisTemplate != null) {
				redisTemplate.opsForHash().delete(CACHE_ENTITY,
						oldProcessName + DEFAULT_SEPARATOR + entity.getVersion());
			}
			cache(entity);
		} catch(Exception e) {
			e.printStackTrace();
			log.error(e.getMessage());
			throw new SnakerException(e.getMessage(), e.getCause());
		}
	}

	/**
	 * 根据processId卸载流程
	 */
	@Transactional
	public void undeploy(String id) {
		Process entity = access().getProcess(id);
		entity.setState(STATE_FINISH);
		access().updateProcess(entity);
		cache(entity);
	}

	/**
	 * 级联删除指定流程定义的所有数据
	 */
	@Transactional
	public void cascadeRemove(String id) {
		Process entity = access().getProcess(id);
		List<HistoryOrder> historyOrders = access().getHistoryOrders(null, new QueryFilter().setProcessId(id));

		for(HistoryOrder historyOrder : historyOrders) {
			engine.order().cascadeRemove(historyOrder.getId());
		}
		access().deleteProcess(entity);
		clear(entity);
	}

	/**
	 * 查询流程定义
	 */
	@Transactional(readOnly = true)
	public List<Process> getProcesss(QueryFilter filter) {
		if(filter == null) filter = new QueryFilter();
		return access().getProcesss(null, filter);
	}

	/**
	 * 分页查询流程定义
	 */
	@Transactional(readOnly = true)
	public List<Process> getProcesss(Page<Process> page, QueryFilter filter) {
		AssertHelper.notNull(filter);
		return access().getProcesss(page, filter);
	}

	/**
	 * 缓存实体（Redis Hash，按 name.version 单字段写入，原子且避免整表序列化）
	 * @param entity 流程定义对象
	 */
	private void cache(Process entity) {
		if(redisTemplate == null) {
			if(log.isDebugEnabled()) {
				log.debug("no redisTemplate, skip cache.");
			}
			return;
		}
		if(entity.getModel() == null && entity.getDBContent() != null) {
			entity.setModel(ModelParser.parse(entity.getDBContent()));
		}
		String processName = entity.getName() + DEFAULT_SEPARATOR + entity.getVersion();
		if(log.isDebugEnabled()) {
			log.debug("cache process id is[{}],name is[{}]", entity.getId(), processName);
		}
		redisTemplate.opsForHash().put(CACHE_ENTITY, processName, entity);
		redisTemplate.opsForHash().put(CACHE_NAME, entity.getId(), processName);
	}

	/**
	 * 清除实体（Redis Hash，按字段删除）
	 * @param entity 流程定义对象
	 */
	private void clear(Process entity) {
		if(redisTemplate == null) {
			return;
		}
		String processName = entity.getName() + DEFAULT_SEPARATOR + entity.getVersion();
		redisTemplate.opsForHash().delete(CACHE_ENTITY, processName);
		redisTemplate.opsForHash().delete(CACHE_NAME, entity.getId());
	}
}
