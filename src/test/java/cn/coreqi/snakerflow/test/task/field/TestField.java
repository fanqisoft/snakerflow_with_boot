package cn.coreqi.snakerflow.test.task.field;

import org.junit.Before;
import org.junit.Test;
import cn.coreqi.snakerflow.common.util.StreamHelper;
import cn.coreqi.snakerflow.domain.model.ProcessModel;
import cn.coreqi.snakerflow.domain.model.TaskModel;
import cn.coreqi.snakerflow.test.TestSnakerBase;

/**
 * @author yuqs
 */
public class TestField extends TestSnakerBase {
    @Before
    public void before() {
        processId = engine.process().deploy(StreamHelper.getStreamFromClasspath("test/task/field/process.snaker"));
    }

    @Test
    public void test() {
        ProcessModel model = engine.process().getProcessById(processId).getModel();
        TaskModel taskModel = (TaskModel)model.getNode("task1");
        System.out.println(taskModel.getFields());
    }
}
