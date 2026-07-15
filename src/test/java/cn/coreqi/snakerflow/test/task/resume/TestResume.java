package cn.coreqi.snakerflow.test.task.resume;

import org.junit.Before;
import org.junit.Test;
import cn.coreqi.snakerflow.repository.QueryFilter;
import cn.coreqi.snakerflow.domain.entity.Order;
import cn.coreqi.snakerflow.domain.entity.Task;
import cn.coreqi.snakerflow.common.util.StreamHelper;
import cn.coreqi.snakerflow.test.TestSnakerBase;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @author yuqs
 * @since 1.0
 */
public class TestResume extends TestSnakerBase {
	@Before
	public void before() {
		processId = engine.process().deploy(StreamHelper.getStreamFromClasspath("test/task/simple/process.snaker"));
	}
	
	@Test
	public void test() {
		Map<String, Object> args = new HashMap<String, Object>();
		args.put("task1.operator", new String[]{"1"});
		Order order = engine.startInstanceByName("simple", 0, "2", args);
		System.out.println("order=" + order);
		List<Task> tasks = queryService.getActiveTasks(new QueryFilter().setOrderId(order.getId()));
		for(Task task : tasks) {
			engine.executeTask(task.getId(), "1", args);
		}
        engine.order().resume(order.getId());
	}
}
