package cn.coreqi.snakerflow.test.task.model;

import org.junit.Before;
import org.junit.Test;
import cn.coreqi.snakerflow.repository.QueryFilter;
import cn.coreqi.snakerflow.domain.entity.Order;
import cn.coreqi.snakerflow.domain.entity.Task;
import cn.coreqi.snakerflow.common.util.StreamHelper;
import cn.coreqi.snakerflow.domain.model.TaskModel;
import cn.coreqi.snakerflow.test.TestSnakerBase;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 测试模型操作
 * @author yuqs
 * @since 2.0
 */
public class TestModel extends TestSnakerBase {
    @Before
    public void before() {
        processId = engine.process().deploy(StreamHelper.getStreamFromClasspath("test/task/simple/process.snaker"));
    }

    @Test
    public void test() {
        Map<String, Object> args = new HashMap<String, Object>();
        args.put("task1.operator", new String[]{"1"});
        Order order = engine.startInstanceByName("simple", null, "2", args);
        System.out.println("order=" + order);
        List<Task> tasks = queryService.getActiveTasks(new QueryFilter().setOrderId(order.getId()));
        for(Task task : tasks) {
            TaskModel model = engine.task().getTaskModel(task.getId());
            System.out.println(model.getName());
            List<TaskModel> models = model.getNextModels(TaskModel.class);
            for(TaskModel tm : models) {
                System.out.println(tm.getName());
            }
        }
        List<TaskModel> models = engine.process().getProcessById(processId).getModel().getModels(TaskModel.class);
            for(TaskModel tm : models) {
                System.out.println(tm.getName());
            }
    }

}
