package cn.coreqi.snakerflow.test.query;

import org.junit.Test;
import cn.coreqi.snakerflow.repository.Page;
import cn.coreqi.snakerflow.repository.QueryFilter;
import cn.coreqi.snakerflow.domain.entity.HistoryOrder;
import cn.coreqi.snakerflow.test.TestSnakerBase;

/**
 * 流程实例查询测试
 * @author yuqs
 * @since 1.0
 */
public class TestQueryCCOrder extends TestSnakerBase {
	@Test
	public void test() {
		Page<HistoryOrder> page = new Page<HistoryOrder>();
		System.out.println(engine.query().getCCWorks(page, new QueryFilter().setState(1)));
	}
}
