package cn.coreqi.snakerflow.parser.impl;

import cn.coreqi.snakerflow.domain.model.NodeModel;
import cn.coreqi.snakerflow.domain.model.StartModel;
import cn.coreqi.snakerflow.parser.AbstractNodeParser;
import org.springframework.stereotype.Component;

/**
 * 开始节点解析类
 * @author yuqs
 * @since 1.0
 */
@Component("start")
public class StartParser extends AbstractNodeParser {
	/**
	 * 产生StartModel模型对象
	 */
	protected NodeModel newModel() {
		return new StartModel();
	}
}
