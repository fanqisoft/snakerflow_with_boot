package cn.coreqi.snakerflow.domain.entity.composite;

import java.io.Serializable;
import java.util.Objects;
/**
 * Hibernate 联合主键 entity
 */
public class TaskActorId implements Serializable {
    private String taskId;
    private String actorId;

    // 必须有无参构造函数
    public TaskActorId() {}

    public TaskActorId(String taskId, String actorId) {
        this.taskId = taskId;
        this.actorId = actorId;
    }

    // Getter & Setter
    public String getTaskId() { return taskId; }
    public void setTaskId(String taskId) { this.taskId = taskId; }

    public String getActorId() { return actorId; }
    public void setActorId(String actorId) { this.actorId = actorId; }

    // 必须重写 equals 和 hashCode
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        TaskActorId that = (TaskActorId) o;
        return Objects.equals(taskId, that.taskId) && Objects.equals(actorId, that.actorId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(taskId, actorId);
    }
}