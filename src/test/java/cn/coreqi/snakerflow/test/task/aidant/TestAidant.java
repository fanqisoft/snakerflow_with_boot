package cn.coreqi.snakerflow.test.task.aidant;

import java.util.List;
import org.junit.Before;
import org.junit.Test;
import cn.coreqi.snakerflow.repository.QueryFilter;
import cn.coreqi.snakerflow.domain.entity.Order;
import cn.coreqi.snakerflow.domain.entity.Task;
import cn.coreqi.snakerflow.common.util.StreamHelper;
import cn.coreqi.snakerflow.test.TestSnakerBase;

/**
* @author yuqs
* @since 1.0
*/
public class TestAidant extends TestSnakerBase {
	@Before
	public void before() {
		processId = engine.process().deploy(StreamHelper.getStreamFromClasspath("test/task/aidant/process.snaker"));
	}
	
	@Test
	public void test() {
		Order order = engine.startInstanceByName("aidant", 0);
		System.out.println("order=" + order);
		List<Task> tasks = queryService.getActiveTasks(new QueryFilter().setOrderId(order.getId()));
		for(Task task : tasks) {
			//engine.executeTask(task.getId());
			engine.task().createNewTask(task.getId(), 1, "test");
		}
	}
}
