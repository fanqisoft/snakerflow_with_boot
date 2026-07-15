package cn.coreqi.snakerflow.parser.impl;

import cn.coreqi.snakerflow.domain.model.JoinModel;
import cn.coreqi.snakerflow.domain.model.NodeModel;
import cn.coreqi.snakerflow.parser.AbstractNodeParser;
import org.springframework.stereotype.Component;

/**
 * 合并节点解析类
 * @author yuqs
 * @since 1.0
 */
@Component("join")
public class JoinParser extends AbstractNodeParser {
	/**
	 * 产生JoinModel模型对象
	 */
	protected NodeModel newModel() {
		return new JoinModel();
	}
}
