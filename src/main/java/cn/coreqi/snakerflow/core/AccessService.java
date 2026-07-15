package cn.coreqi.snakerflow.core;

import cn.coreqi.snakerflow.service.Completion;
import org.springframework.beans.factory.annotation.Autowired;
import cn.coreqi.snakerflow.repository.DBAccess;
import cn.coreqi.snakerflow.service.impl.GeneralCompletion;

/**
 * 作为抽象父类，提供给子类access实现方式
 * @author yuqs
 * @since 1.0
 */
public abstract class AccessService {
	/**
	 * 状态；活动状态
	 */
	public static final Integer STATE_ACTIVE = 1;
	/**
	 * 状态：结束状态
	 */
	public static final Integer STATE_FINISH = 0;
	/**
	 * 状态：终止状态
	 */
	public static final Integer STATE_TERMINATION = 2;
	/**
	 * 数据库的access
	 */
	@Autowired
	protected DBAccess access;
    /**
     * 完成触发接口
     */
    @Autowired
    private Completion completion = null;
	/**
	 * 获取DBAccess，供子类使用
	 */
	public DBAccess access() {
		return access;
	}
	/**
	 * setter
	 * @param access 访问对象
	 */
	public void setAccess(DBAccess access) {
		this.access = access; 
	}

    /**
     * setter
     * @param completion 完成对象
     */
    public void setCompletion(Completion completion) {
        this.completion = completion;
    }
    public Completion getCompletion() {
        if(completion == null) {
            completion = new GeneralCompletion();
        }
        return completion;
    }
}
