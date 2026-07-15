package cn.coreqi.snakerflow.test.query;

import org.junit.Test;
import cn.coreqi.snakerflow.repository.Page;
import cn.coreqi.snakerflow.repository.QueryFilter;
import cn.coreqi.snakerflow.domain.entity.Task;
import cn.coreqi.snakerflow.domain.entity.WorkItem;
import cn.coreqi.snakerflow.test.TestSnakerBase;

/**
 * @author yuqs
 * @since 1.0
 */
public class TestQueryTask extends TestSnakerBase {
	@Test
	public void test() {
		System.out.println(queryService.getActiveTasks(new Page<Task>(), 
				new QueryFilter().setOperator("1")));
		System.out.println(queryService.getWorkItems(new Page<WorkItem>(), 
				new QueryFilter().setOperator("1").setOrderId("36c0228fcfa740d5b62682dc954eaecd")));
	}
}
