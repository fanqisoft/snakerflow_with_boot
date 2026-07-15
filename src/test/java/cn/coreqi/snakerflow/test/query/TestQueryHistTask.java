package cn.coreqi.snakerflow.test.query;

import org.junit.Test;
import cn.coreqi.snakerflow.repository.Page;
import cn.coreqi.snakerflow.repository.QueryFilter;
import cn.coreqi.snakerflow.domain.entity.HistoryTask;
import cn.coreqi.snakerflow.domain.entity.WorkItem;
import cn.coreqi.snakerflow.test.TestSnakerBase;

/**
 * @author yuqs
 * @since 1.0
 */
public class TestQueryHistTask extends TestSnakerBase {
	@Test
	public void test() {
		System.out.println(queryService.getHistoryTasks(new Page<HistoryTask>(), 
				new QueryFilter().setOperator("admin")));
		System.out.println(queryService.getHistoryWorkItems(new Page<WorkItem>(), 
				new QueryFilter().setOperator("admin")));
	}
}
