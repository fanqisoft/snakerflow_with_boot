package cn.coreqi.snakerflow.test.query;

import org.junit.Test;
import cn.coreqi.snakerflow.repository.Page;
import cn.coreqi.snakerflow.domain.entity.Task;
import cn.coreqi.snakerflow.test.TestSnakerBase;

/**
 * @author yuqs
 * @since 1.0
 */
public class TestNativeQuery extends TestSnakerBase {
	@Test
	public void test() {
		System.out.println(engine.query().nativeQueryList(new Page<Task>(), Task.class, "select * from wf_task where task_type=?", 0));
	}
}
