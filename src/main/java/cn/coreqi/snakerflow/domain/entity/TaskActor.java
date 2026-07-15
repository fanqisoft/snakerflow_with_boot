package cn.coreqi.snakerflow.domain.entity;

import cn.coreqi.snakerflow.domain.entity.composite.TaskActorId;
import java.io.Serializable;
import javax.persistence.*;

/**
 * 任务参与者实体类
 * @author yuqs
 * @since 1.0
 */
@Entity
@Table(name = "wf_task_actor")
@IdClass(TaskActorId.class) // 指定联合主键类
public class TaskActor implements Serializable {

	/**
	 * 
	 */
	private static final long serialVersionUID = 2969915022122094614L;
	/**
	 * 关联的任务ID
	 */
	@Id
	@Column(name = "TASK_ID", length = 32)
    private String taskId;
    /**
     * 关联的参与者ID（参与者可以为用户、部门、角色）
     */
	@Id
	@Column(name = "ACTOR_ID", length = 50)
    private String actorId;

	public TaskActor() {}

	public TaskActor(String taskId, String actorId) {
		this.taskId = taskId;
		this.actorId = actorId;
	}

	public String getTaskId() {
		return taskId;
	}
	public void setTaskId(String taskId) {
		this.taskId = taskId;
	}

	public String getActorId() {
		return actorId;
	}
	public void setActorId(String actorId) {
		this.actorId = actorId;
	}
}
