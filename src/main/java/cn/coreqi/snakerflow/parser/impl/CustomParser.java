package cn.coreqi.snakerflow.parser.impl;

import cn.coreqi.snakerflow.domain.model.CustomModel;
import cn.coreqi.snakerflow.domain.model.NodeModel;
import cn.coreqi.snakerflow.parser.AbstractNodeParser;
import org.springframework.stereotype.Component;
import org.w3c.dom.Element;

/**
 * 自定义节点解析器
 * @author yuqs
 * @since 1.0
 */
@Component("custom")
public class CustomParser extends AbstractNodeParser {
	protected void parseNode(NodeModel node, Element element) {
		CustomModel custom = (CustomModel)node;
		custom.setClazz(element.getAttribute(ATTR_CLAZZ));
		custom.setMethodName(element.getAttribute(ATTR_METHODNAME));
		custom.setArgs(element.getAttribute(ATTR_ARGS));
		custom.setVar(element.getAttribute(ATTR_VAR));
	}
	
	protected NodeModel newModel() {
		return new CustomModel();
	}

}
