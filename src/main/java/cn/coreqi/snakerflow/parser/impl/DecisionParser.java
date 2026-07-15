package cn.coreqi.snakerflow.parser.impl;

import cn.coreqi.snakerflow.domain.model.DecisionModel;
import cn.coreqi.snakerflow.domain.model.NodeModel;
import cn.coreqi.snakerflow.parser.AbstractNodeParser;
import org.springframework.stereotype.Component;
import org.w3c.dom.Element;

/**
 * 决策节点解析类
 * @author yuqs
 * @since 1.0
 */
@Component("decision")
public class DecisionParser extends AbstractNodeParser {
	/**
	 * 产生DecisionModel模型对象
	 */
	protected NodeModel newModel() {
		return new DecisionModel();
	}

	/**
	 * 解析decisition节点的特有属性expr
	 */
	protected void parseNode(NodeModel node, Element element) {
		DecisionModel decision = (DecisionModel)node;
		decision.setExpr(element.getAttribute(ATTR_EXPR));
		decision.setHandleClass(element.getAttribute(ATTR_HANDLECLASS));
	}
}
