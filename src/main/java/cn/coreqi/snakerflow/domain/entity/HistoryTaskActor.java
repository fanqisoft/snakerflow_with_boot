package cn.coreqi.snakerflow.domain.entity;

import cn.coreqi.snakerflow.domain.entity.composite.TaskActorId;

import java.io.Serializable;
import javax.persistence.*;

/**
 * 历史任务参与者实体类
 * @author yuqs
 * @since 1.0
 */
@Entity
@Table(name = "wf_hist_task_actor")
@IdClass(TaskActorId.class) // 联合主键类
public class HistoryTaskActor implements Serializable {

	/**
	 * 
	 */
	private static final long serialVersionUID = -998098931519373599L;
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

	public HistoryTaskActor() {}

	public HistoryTaskActor(String taskId, String actorId) {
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
