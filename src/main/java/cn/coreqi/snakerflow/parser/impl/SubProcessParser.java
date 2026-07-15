package cn.coreqi.snakerflow.parser.impl;

import cn.coreqi.snakerflow.common.util.ConfigHelper;
import cn.coreqi.snakerflow.common.util.StringHelper;
import cn.coreqi.snakerflow.domain.model.NodeModel;
import cn.coreqi.snakerflow.domain.model.SubProcessModel;
import cn.coreqi.snakerflow.parser.AbstractNodeParser;
import org.springframework.stereotype.Component;
import org.w3c.dom.Element;

/**
 * 子流程节点解析类
 * @author yuqs
 * @since 1.0
 */
@Component("subprocess")
public class SubProcessParser extends AbstractNodeParser {
	/**
	 * 产生SubProcessModel模型对象
	 */
	protected NodeModel newModel() {
		return new SubProcessModel();
	}
	
	/**
	 * 解析decisition节点的特有属性expr
	 */
	protected void parseNode(NodeModel node, Element element) {
		SubProcessModel model = (SubProcessModel)node;
		model.setProcessName(element.getAttribute(ATTR_PROCESSNAME));
		String version = element.getAttribute(ATTR_VERSION);
		int ver = 0;
		if (version != null && !version.isEmpty()) {
			try {
				ver = Integer.parseInt(version.trim());
			}
			catch (NumberFormatException e) {
				// 版本号非法数字，保持默认值 0
			}
		}
		model.setVersion(ver);
		String form = element.getAttribute(ATTR_FORM);
		if(StringHelper.isNotEmpty(form)) {
			model.setForm(form);
		} else {
			model.setForm(ConfigHelper.getProperty("subprocessurl"));
		}
	}
}
