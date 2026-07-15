package cn.coreqi.snakerflow.handlers.impl;

import java.util.List;
import java.util.Set;
import java.util.HashSet;
import cn.coreqi.snakerflow.domain.model.ForkModel;
import cn.coreqi.snakerflow.domain.model.JoinModel;
import cn.coreqi.snakerflow.domain.model.NodeModel;
import cn.coreqi.snakerflow.domain.model.TransitionModel;
import cn.coreqi.snakerflow.domain.model.WorkModel;

/**
 * 合并分支操作的处理器
 * @author yuqs
 * @since 1.0
 */
public class MergeBranchHandler extends AbstractMergeHandler {
	private JoinModel model;
	public MergeBranchHandler(JoinModel model) {
		this.model = model;
	}
	
	/**
	 * 对join节点的所有输入变迁进行递归，查找join至fork节点的所有中间task元素
	 * @param node
	 * @param buffer
	 */
	private void findForkTaskNames(NodeModel node, StringBuilder buffer, Set<NodeModel> visited) {
		if(node == null || visited.contains(node)) return;
		visited.add(node);
		if(node instanceof ForkModel) return;
		List<TransitionModel> inputs = node.getInputs();
		for(TransitionModel tm : inputs) {
			if(tm.getSource() instanceof WorkModel) {
				buffer.append(tm.getSource().getName()).append(",");
			}
			findForkTaskNames(tm.getSource(), buffer, visited);
		}
	}

	/**
	 * 对join节点的所有输入变迁进行递归，查找join至fork节点的所有中间task元素
	 * 通过visited集合防止流程图中存在回边(环)时导致的无限递归与栈溢出
	 * @see AbstractMergeHandler#findActiveNodes()
	 */
	protected String[] findActiveNodes() {
		StringBuilder buffer = new StringBuilder(20);
		findForkTaskNames(model, buffer, new HashSet<NodeModel>());
		String[] taskNames = buffer.toString().split(",");
		return taskNames;
	}
}
