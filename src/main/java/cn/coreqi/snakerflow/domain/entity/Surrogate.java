package cn.coreqi.snakerflow.domain.entity;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import java.io.Serializable;

/**
 * 委托代理实体类
 * @author yuqs
 * @since 1.4
 */
@Entity
@Table(name = "wf_surrogate")
public class Surrogate implements Serializable {
	/**
	 * 
	 */
	private static final long serialVersionUID = -7359321877096338448L;
	/**
	 * 主键ID
	 */
	@Id
	@Column(name = "id", length = 32)
	private String id;
	/**
	 * 流程name
	 */

	@Column(name = "process_Name", length = 100)
	private String processName;
	/**
	 * 授权人
	 */
	@Column(name = "operator", length = 50)
	private String operator;
	/**
	 * 代理人
	 */
	@Column(name = "surrogate", length = 50)
	private String surrogate;
	/**
	 * 操作时间
	 */
	@Column(name = "odate", length = 50)
	private String odate;
	/**
	 * 开始时间
	 */
	@Column(name = "sdate", length = 50)
	private String sdate;
	/**
	 * 结束时间
	 */
	@Column(name = "edate", length = 50)
	private String edate;
	/**
	 * 状态
	 */
	@Column(name = "state", length = 50)
	private Integer state;


	public Surrogate() {}

	public String getId() {
		return id;
	}
	public void setId(String id) {
		this.id = id;
	}

	public String getProcessName() {
		return processName;
	}
	public void setProcessName(String processName) {
		this.processName = processName;
	}

	public String getOperator() {
		return operator;
	}
	public void setOperator(String operator) {
		this.operator = operator;
	}

	public String getSurrogate() {
		return surrogate;
	}
	public void setSurrogate(String surrogate) {
		this.surrogate = surrogate;
	}

	public String getOdate() {
		return odate;
	}
	public void setOdate(String odate) {
		this.odate = odate;
	}

	public String getSdate() {
		return sdate;
	}
	public void setSdate(String sdate) {
		this.sdate = sdate;
	}

	public String getEdate() {
		return edate;
	}
	public void setEdate(String edate) {
		this.edate = edate;
	}

	public Integer getState() {
		return state;
	}
	public void setState(Integer state) {
		this.state = state;
	}
}
