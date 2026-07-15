package cn.coreqi.snakerflow.api;

import java.io.Serializable;
import cn.coreqi.snakerflow.core.Execution;

/**
 * 分配参与者的处理接口
 * 建议使用Assignment接口
 * @author yuqs
 * @since 1.2.1
 * @see cn.coreqi.snakerflow.api.Assignment
 */
public interface AssignmentHandler extends Serializable {
	/**
	 * 分配参与者方法，可获取到当前的执行对象
	 * @param execution 执行对象
	 * @return Object 参与者对象
	 */
	Object assign(Execution execution);
}
