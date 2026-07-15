package cn.coreqi.snakerflow.test.custom;

import cn.coreqi.snakerflow.core.Execution;
import cn.coreqi.snakerflow.handlers.IHandler;

/**
 * @author yuqs
 * @since 1.0
 */
public class CustomHandler implements IHandler {
	
	public void handle(Execution execution) {
		System.out.println("custom handler");
	}
}
