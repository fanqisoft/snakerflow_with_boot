package cn.coreqi.snakerflow.parser.impl;

import cn.coreqi.snakerflow.domain.model.EndModel;
import cn.coreqi.snakerflow.domain.model.NodeModel;
import cn.coreqi.snakerflow.parser.AbstractNodeParser;
import org.springframework.stereotype.Component;

/**
 * 结束节点解析类
 * @author yuqs
 * @since 1.0
 */
@Component("end")
public class EndParser extends AbstractNodeParser {
	/**
	 * 产生EndModel模型对象
	 */
	protected NodeModel newModel() {
		return new EndModel();
	}
}
