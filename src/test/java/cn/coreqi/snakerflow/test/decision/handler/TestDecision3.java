package cn.coreqi.snakerflow.test.decision.handler;

import java.util.HashMap;
import java.util.Map;
import org.junit.Before;
import org.junit.Test;
import cn.coreqi.snakerflow.domain.entity.Order;
import cn.coreqi.snakerflow.common.util.StreamHelper;
import cn.coreqi.snakerflow.test.TestSnakerBase;

/**
 * 测试决策分支流程2：使用transition的expr属性决定后置路线
 * @author yuqs
 * @since 1.0
 */
public class TestDecision3 extends TestSnakerBase {
	@Before
	public void before() {
		processId = engine.process().deploy(StreamHelper
						.getStreamFromClasspath("test/decision/handler/process.snaker"));
	}
	
	@Test
	public void test() {
		Map<String, Object> args = new HashMap<String, Object>();
		args.put("task1.operator", new String[]{"1"});
		args.put("task2.operator", new String[]{"1"});
		args.put("task3.operator", new String[]{"1"});
		args.put("content", "toTask3");
		Order order = engine.startInstanceById(processId, "2", args);
		System.out.println(order);
	}
}
