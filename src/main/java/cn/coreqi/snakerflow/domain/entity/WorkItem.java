package cn.coreqi.snakerflow.domain.entity;

import cn.coreqi.snakerflow.common.util.JsonHelper;
import org.hibernate.annotations.Immutable;

import java.io.Serializable;
import java.util.Collections;
import java.util.Map;
import javax.persistence.*;

/**
 * 工作项（待办、已处理任务的查询结果实体）
 * @author yuqs
 * @since 1.0
 */
@Entity
@Table(name = "wf_workitem")
@Immutable
public class WorkItem implements Serializable {
	/**
	 * 
	 */
	private static final long serialVersionUID = 2630386406754942892L;
    /**
     * 流程定义ID
     */
	@Column(name = "process_Id")
    private String processId;
    /**
     * 流程实例ID
     */
	@Column(name = "order_Id")
    private String orderId;
	/**
	 * 任务ID
	 */
	@Id
	@Column(name = "task_Id")
	private String taskId;
    /**
     * 流程名称
     */
	@Column(name = "process_Name")
    private String processName;
    /**
     * 流程实例url
     */
	@Column(name = "instance_Url")
    private String instanceUrl;
	/**
     * 流程实例为子流程时，该字段标识父流程实例ID
     */
	@Column(name = "parent_Id")
    private String parentId;
    /**
     * 流程实例创建者ID
     */
	@Column(name = "creator")
    private String creator;
    /**
     * 流程实例创建时间
     */
	@Column(name = "order_Create_Time")
    private String orderCreateTime;
    /**
     * 流程实例结束时间
     */
    @Column(name = "order_End_Time")
    private String orderEndTime;
    /**
     * 流程实例期望完成时间
     */
	@Column(name = "order_Expire_Time")
    private String orderExpireTime;
    /**
     * 流程实例编号
     */
	@Column(name = "order_No")
    private String orderNo;
	/**
     * 流程实例附属变量
     */
	@Column(name = "order_Variable")
    private String orderVariable;
    /**
     * 任务名称
     */
	@Column(name = "task_Name")
	private String taskName;
	/**
	 * 任务标识名称
	 */
	@Column(name = "task_Key")
	private String taskKey;
	/**
	 * 参与类型（0：普通任务；1：参与者fork任务[即：如果10个参与者，需要每个人都要完成，才继续流转]）
	 */
	@Column(name = "perform_Type")
	private Integer performType;
	/**
	 * 任务类型
	 */
	@Column(name = "task_Type")
    private Integer taskType;
    /**
     * 任务创建时间
     */
	@Column(name = "task_Create_Time")
    private String taskCreateTime;
    /**
     * 任务完成时间
     */
	@Column(name = "task_End_Time")
    private String taskEndTime;
    /**
     * 期望任务完成时间
     */
	@Column(name = "task_Expire_Time")
    private String taskExpireTime;
	/**
     * 任务附属变量
     */
	@Column(name = "task_Variable")
    private String taskVariable;
    /**
     * 任务状态（0：结束；1：活动）
     */
    @Column(name = "task_State")
    private Integer taskState;
    /**
     * 任务处理者ID
     */
	@Column(name = "operator")
    private String operator;
    /**
     * 任务关联的表单url
     */
	@Column(name = "action_Url")
    private String actionUrl;
    /**
     * 任务参与者列表
     */
    @Transient
    private String[] actorIds;

	public WorkItem() {}

	public String getOrderNo() {
		return orderNo;
	}
	public void setOrderNo(String orderNo) {
		this.orderNo = orderNo;
	}
	public String getProcessId() {
		return processId;
	}
	public void setProcessId(String processId) {
		this.processId = processId;
	}
	public String getOrderId() {
		return orderId;
	}
	public void setOrderId(String orderId) {
		this.orderId = orderId;
	}
	public String getTaskId() {
		return taskId;
	}
	public void setTaskId(String taskId) {
		this.taskId = taskId;
	}
	public String getProcessName() {
		return processName;
	}
	public void setProcessName(String processName) {
		this.processName = processName;
	}
    public String getInstanceUrl() {
		return instanceUrl;
	}
	public void setInstanceUrl(String instanceUrl) {
		this.instanceUrl = instanceUrl;
	}
	public String getParentId() {
		return parentId;
	}
	public void setParentId(String parentId) {
		this.parentId = parentId;
	}
	public String getCreator() {
		return creator;
	}
	public void setCreator(String creator) {
		this.creator = creator;
	}
	public String getOrderCreateTime() {
		return orderCreateTime;
	}
	public void setOrderCreateTime(String orderCreateTime) {
		this.orderCreateTime = orderCreateTime;
	}
	public String getOrderEndTime() {
		return orderEndTime;
	}
	public void setOrderEndTime(String orderEndTime) {
		this.orderEndTime = orderEndTime;
	}
	public String getOrderExpireTime() {
		return orderExpireTime;
	}
	public void setOrderExpireTime(String orderExpireTime) {
		this.orderExpireTime = orderExpireTime;
	}
	public String getTaskName() {
		return taskName;
	}
	public void setTaskName(String taskName) {
		this.taskName = taskName;
	}

	public String getTaskKey() {
		return taskKey;
	}

	public void setTaskKey(String taskKey) {
		this.taskKey = taskKey;
	}
	public Integer getTaskType() {
		return taskType;
	}
	public void setTaskType(Integer taskType) {
		this.taskType = taskType;
	}
	public Integer getPerformType() {
		return performType;
	}
	public void setPerformType(Integer performType) {
		this.performType = performType;
	}
	public Integer getTaskState() {
		return taskState;
	}
	public void setTaskState(Integer taskState) {
		this.taskState = taskState;
	}
	public String getTaskCreateTime() {
		return taskCreateTime;
	}
	public void setTaskCreateTime(String taskCreateTime) {
		this.taskCreateTime = taskCreateTime;
	}
	public String getTaskEndTime() {
		return taskEndTime;
	}
	public void setTaskEndTime(String taskEndTime) {
		this.taskEndTime = taskEndTime;
	}
	public String getTaskExpireTime() {
		return taskExpireTime;
	}
	public void setTaskExpireTime(String taskExpireTime) {
		this.taskExpireTime = taskExpireTime;
	}
	public String getOperator() {
		return operator;
	}
	public void setOperator(String operator) {
		this.operator = operator;
	}
	public String getActionUrl() {
		return actionUrl;
	}
	public void setActionUrl(String actionUrl) {
		this.actionUrl = actionUrl;
	}
	public String[] getActorIds() {
		return actorIds;
	}
	public void setActorIds(String[] actorIds) {
		this.actorIds = actorIds;
	}
	public String getOrderVariable() {
		return orderVariable;
	}
	public void setOrderVariable(String orderVariable) {
		this.orderVariable = orderVariable;
	}
	public String getTaskVariable() {
		return taskVariable;
	}
	public void setTaskVariable(String taskVariable) {
		this.taskVariable = taskVariable;
	}
    @SuppressWarnings("unchecked")
    public Map<String, Object> getOrderVariableMap() {
        Map<String, Object> map = JsonHelper.fromJson(this.orderVariable, Map.class);
        if(map == null) return Collections.emptyMap();
        return map;
    }
    @SuppressWarnings("unchecked")
    public Map<String, Object> getTaskVariableMap() {
        Map<String, Object> map = JsonHelper.fromJson(this.taskVariable, Map.class);
        if(map == null) return Collections.emptyMap();
        return map;
    }
	public String toString() {
		StringBuilder sb = new StringBuilder();
		sb.append("WorkItem(processId=").append(this.processId);
		sb.append(",orderId=").append(this.orderId);
		sb.append(",taskId=").append(this.taskId);
		sb.append(",processName").append(this.processName);
		sb.append(",taskType=").append(this.taskType);
		sb.append(",taskName").append(this.taskName);
		sb.append(",performType=").append(this.performType).append(")");
		return sb.toString();
	}
}
