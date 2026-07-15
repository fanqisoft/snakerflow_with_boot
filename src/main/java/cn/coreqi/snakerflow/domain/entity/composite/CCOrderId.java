package cn.coreqi.snakerflow.domain.entity.composite;

import java.io.Serializable;
import java.util.Objects;

/**
 * Hibernate 联合主键 entity
 */
public class CCOrderId implements Serializable {
    private String orderId;
    private String actorId;

    // 必须有无参构造函数
    public CCOrderId() {}

    public CCOrderId(String orderId, String actorId) {
        this.orderId = orderId;
        this.actorId = actorId;
    }

    // Getter & Setter
    public String getOrderId() { return orderId; }
    public void setOrderId(String orderId) { this.orderId = orderId; }

    public String getActorId() { return actorId; }
    public void setActorId(String actorId) { this.actorId = actorId; }

    // 必须重写 equals 和 hashCode
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        CCOrderId that = (CCOrderId) o;
        return Objects.equals(orderId, that.orderId) && Objects.equals(actorId, that.actorId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(orderId, actorId);
    }
}
