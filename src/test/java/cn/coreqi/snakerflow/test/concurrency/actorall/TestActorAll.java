package cn.coreqi.snakerflow.test.concurrency.actorall;

import java.util.HashMap;
import java.util.Map;
import org.junit.Before;
import org.junit.Test;
import cn.coreqi.snakerflow.domain.entity.Order;
import cn.coreqi.snakerflow.common.util.StreamHelper;
import cn.coreqi.snakerflow.test.TestSnakerBase;

/**
 * @author yuqs
 * @since 1.0
 */
public class TestActorAll extends TestSnakerBase {
	@Before
	public void before() {
		processId = engine.process().deploy(StreamHelper
						.getStreamFromClasspath("test/concurrency/actorall/process.snaker"));
	}
	
	@Test
	public void test() {
		Map<String, Object> args = new HashMap<String, Object>();
		args.put("task1.operator", new String[]{"1", "2"});
		Order order = engine.startInstanceById(processId, "2", args);
		System.out.println(order);
		//Assert.assertEquals(2, tasks.size());
		//execute(tasks, args);
	}
}
