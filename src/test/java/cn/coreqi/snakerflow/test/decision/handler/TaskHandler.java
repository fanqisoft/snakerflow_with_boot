package cn.coreqi.snakerflow.test.decision.handler;

import cn.coreqi.snakerflow.api.DecisionHandler;
import cn.coreqi.snakerflow.core.Execution;

/**
 * @author yuqs
 * @since 1.0
 */
public class TaskHandler implements DecisionHandler {
	
	public String decide(Execution execution) {
		return (String)execution.getArgs().get("content");
	}

}
