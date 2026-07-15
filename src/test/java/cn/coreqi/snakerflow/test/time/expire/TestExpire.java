package cn.coreqi.snakerflow.test.time.expire;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import org.junit.Before;
import org.junit.Test;
import cn.coreqi.snakerflow.domain.entity.Order;
import cn.coreqi.snakerflow.common.util.DateHelper;
import cn.coreqi.snakerflow.common.util.StreamHelper;
import cn.coreqi.snakerflow.test.TestSnakerBase;

/**
 * @author yuqs
 * @since 1.0
 */
public class TestExpire extends TestSnakerBase {
	private static final String PROCESSNAME = "expire";
	@Before
	public void before() {
		engine.process().deploy(StreamHelper.getStreamFromClasspath("test/time/expire/process.snaker"));
	}
	
	@Test
	public void test() {

		System.out.println(DateHelper.parseTime(Date.from(LocalDateTime.of(2014, 4, 6, 16, 41)
				.atZone(ZoneId.systemDefault())
				.toInstant())));
		Map<String, Object> args = new HashMap<String, Object>();
		args.put("task1.operator", new String[]{"1"});
		args.put("task1.expireTime", Date.from(LocalDateTime.of(2014, 4, 15, 9, 0)
				.atZone(ZoneId.systemDefault())
				.toInstant()));
		args.put("task1.reminderTime", Date.from(LocalDateTime.of(2014, 4, 15, 8, 57)
				.atZone(ZoneId.systemDefault())
				.toInstant()));
		Order order = engine.startInstanceByName(PROCESSNAME, null, "2", args);
		System.out.println("order=" + order);
//		List<Task> tasks = queryService.getActiveTasks(new QueryFilter().setOrderId(order.getId()));
//		for(Task task : tasks) {
//			engine.executeTask(task.getId(), "1", args);
//		}
		try {
			Thread.sleep(1000);
		} catch (InterruptedException e) {
			e.printStackTrace();
		}
	}
}
