package cn.coreqi.snakerflow.scheduling.quartz;

import java.util.Map;

import org.quartz.JobExecutionException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import cn.coreqi.snakerflow.integration.SpringContextHolder;
import cn.coreqi.snakerflow.domain.entity.Process;
import cn.coreqi.snakerflow.domain.model.NodeModel;
import cn.coreqi.snakerflow.scheduling.IReminder;

/**
 * 提醒的job
 * @author yuqs
 * @since 1.4
 */
public class ReminderJob extends AbstractJob {
	private static final Logger log = LoggerFactory.getLogger(ReminderJob.class);
	public void exec(Process process, String orderId,
			String taskId, NodeModel nodeModel, Map<String, Object> data) 
			throws JobExecutionException {
		log.info("\nReminderJob execute taskId:{}\n", taskId);
        IReminder reminder = SpringContextHolder.getBean(IReminder.class);
        if(reminder != null) {
            reminder.remind(process, orderId, taskId, nodeModel, data);
        }
	}
}
