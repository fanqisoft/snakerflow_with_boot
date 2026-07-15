package cn.coreqi.snakerflow.service.impl;

import java.util.Date;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import cn.coreqi.snakerflow.service.SnakerInterceptor;
import cn.coreqi.snakerflow.core.Execution;
import cn.coreqi.snakerflow.integration.SpringContextHolder;
import cn.coreqi.snakerflow.domain.entity.Task;
import cn.coreqi.snakerflow.domain.model.TaskModel;
import cn.coreqi.snakerflow.scheduling.IScheduler;
import cn.coreqi.snakerflow.scheduling.JobEntity;
import cn.coreqi.snakerflow.scheduling.JobEntity.JobType;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * 时限控制拦截器
 * 主要拦截任务的expireDate(期望完成时间)
 * 再交给具体的调度器完成调度处理
 * @author yuqs
 * @since 1.4
 */
public class SchedulerInterceptor implements SnakerInterceptor {
	private static final Logger log = LoggerFactory.getLogger(SchedulerInterceptor.class);
	/**
	 * 调度器接口
	 */
	private IScheduler scheduler;
	/**
	 * 时限控制拦截方法
	 */
	public void intercept(Execution execution) {
		for(Task task : execution.getTasks()) {
			String id = execution.getProcess().getId() 
					+ "-" + execution.getOrder().getId() 
					+ "-" + task.getId();
			Date expireDate = task.getExpireDate();
			if(expireDate != null) {
				schedule(id, task, expireDate, JobType.EXECUTER.ordinal(), execution.getArgs());
			}
			Date remindDate = task.getRemindDate();
			if(remindDate != null) {
				schedule(id, task, remindDate, JobType.REMINDER.ordinal(), execution.getArgs());
			}
		}
	}
	
	public void schedule(String id, Task task, Date startDate, int jobType, Map<String, Object> args) {
		try {
		    JobEntity entity = new JobEntity(id, task, startDate, args);
		    entity.setModelName(task.getTaskName());
		    entity.setJobType(jobType);
		    if(jobType == JobType.REMINDER.ordinal()) {
		    	TaskModel model = (TaskModel)task.getModel();
				if(model != null){
					try {
						entity.setPeriod(Integer.parseInt(model.getReminderRepeat()));
					} catch (IllegalArgumentException e) {
						// 如果解析失败，说明不是合法数字
					}
				}
		    }
		    schedule(entity);
		} catch (Exception e) {
			log.error(e.getMessage());
			log.info("scheduler failed.task is:" + task);
		}
	}
	
    private void schedule(JobEntity entity) {
        // 调度任务依赖刚写入（但尚未提交）的流程数据。若当前处于事务中，必须等到事务
        // 提交后再真正下发调度，否则 Quartz 工作线程可能在事务提交前就查询该数据，
        // 从而出现“任务不存在”的竞态（热机/多测试场景下尤为明显）。
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            doSchedule(entity);
                        }
                    });
        } else {
            doSchedule(entity);
        }
    }

    private void doSchedule(JobEntity entity) {
        try {
            if (scheduler == null) {
                scheduler = SpringContextHolder.getBean(IScheduler.class);
            }
            if (scheduler != null) {
                scheduler.schedule(entity);
            } else {
                // 此次取不到调度器（可能容器尚未就绪），仅跳过本次并告警，
                // 不永久关闭调度，后续调用仍会重新尝试获取。
                log.warn("未获取到 IScheduler 实例，本次调度被跳过。");
            }
        } catch (Exception e) {
            log.error("调度任务失败, task is:{}", entity.getTask() == null ? entity.getId() : entity.getTask().getId(), e);
        }
    }
}
