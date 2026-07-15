package cn.coreqi.snakerflow.test;

import cn.coreqi.snakerflow.SnakerflowApplication;
import cn.coreqi.snakerflow.core.SnakerEngine;
import cn.coreqi.snakerflow.common.util.StreamHelper;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit4.SpringRunner;
import org.springframework.test.context.junit4.AbstractJUnit4SpringContextTests;

/**
 * @author yuqs
 */
@RunWith(SpringRunner.class)
@SpringBootTest(classes = SnakerflowApplication.class)
public class TestSpring extends AbstractJUnit4SpringContextTests {
    @Test
    public void test() {
        SnakerEngine engine = applicationContext.getBean(SnakerEngine.class);
        engine.process().deploy(StreamHelper.getStreamFromClasspath("test/task/simple/process.snaker"));
//        Map<String, Object> args = new HashMap<String, Object>();
//        args.put("receipt.operator", new String[]{"1"});
//        Order order = engine.startInstanceByName("contactFormFlow", 0, "2", args);
//        System.out.println("order=" + order);
//        List<Task> tasks = engine.query().getActiveTasks(new QueryFilter().setOrderId(order.getId()));
//        for(Task task : tasks) {
//            engine.executeTask(task.getId(), "1", args);
//        }
    }
}
