package cn.coreqi.snakerflow.parser.impl;

import cn.coreqi.snakerflow.domain.model.ForkModel;
import cn.coreqi.snakerflow.domain.model.NodeModel;
import cn.coreqi.snakerflow.parser.AbstractNodeParser;
import org.springframework.stereotype.Component;

/**
 * 分支节点解析类
 * @author yuqs
 * @since 1.0
 */
@Component("fork")
public class ForkParser extends AbstractNodeParser {
	/**
	 * 产生ForkModel模型对象
	 */
	protected NodeModel newModel() {
		return new ForkModel();
	}
}
