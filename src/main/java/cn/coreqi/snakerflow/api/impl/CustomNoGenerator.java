package cn.coreqi.snakerflow.api.impl;

import cn.coreqi.snakerflow.api.INoGenerator;
import cn.coreqi.snakerflow.common.util.StringHelper;
import cn.coreqi.snakerflow.domain.model.ProcessModel;

/**
 * @author yuqs
 * @since 1.0
 */
public class CustomNoGenerator implements INoGenerator {
	
	public String generate(ProcessModel model) {
		return StringHelper.getPrimaryKey();
	}

}
