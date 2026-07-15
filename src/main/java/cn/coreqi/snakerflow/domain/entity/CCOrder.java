package cn.coreqi.snakerflow.domain.entity;

import cn.coreqi.snakerflow.domain.entity.composite.CCOrderId;

import javax.persistence.*;
import java.io.Serializable;

/**
 * 抄送实例实体
 * @author yuqs
 * @since 1.5
 */
@Entity
@Table(name = "wf_cc_order")
@IdClass(CCOrderId.class) // 指定联合主键类
public class CCOrder implements Serializable {
	private static final long serialVersionUID = -7596174225209412843L;

	@Id
	@Column(name = "ORDER_ID", length = 32)
	private String orderId;

	@Id
	@Column(name = "ACTOR_ID", length = 32)
	private String actorId;

	@Column(name = "creator", length = 50)
    private String creator;

	@Column(name = "create_Time", length = 50)
    private String createTime;

	@Column(name = "finish_Time", length = 50)
    private String finishTime;

	@Column(name = "status", length = 1)
	private Integer status;

	public CCOrder() {}

	public String getOrderId() {
		return orderId;
	}
	public void setOrderId(String orderId) {
		this.orderId = orderId;
	}

	public String getActorId() {
		return actorId;
	}
	public void setActorId(String actorId) {
		this.actorId = actorId;
	}

    public String getCreator() {
        return creator;
    }
    public void setCreator(String creator) {
        this.creator = creator;
    }

    public String getCreateTime() {
        return createTime;
    }
    public void setCreateTime(String createTime) {
        this.createTime = createTime;
    }

    public String getFinishTime() {
        return finishTime;
    }
    public void setFinishTime(String finishTime) {
        this.finishTime = finishTime;
    }

	public Integer getStatus() {
		return status;
	}
	public void setStatus(Integer status) {
		this.status = status;
	}
}
