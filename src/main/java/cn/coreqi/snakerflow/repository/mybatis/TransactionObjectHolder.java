package cn.coreqi.snakerflow.repository.mybatis;

/**
 * 事务对象持有者（ThreadLocal）。
 * 在非 Spring 环境下用于绑定当前线程的 SqlSession/Connection，
 * 供 {@code MybatisAccess} 在非 Spring 环境下的本地事务回退中获取并复用同一连接（与 Spring 声明式事务对齐）。
 *
 * @author yuqs
 * @since 1.0
 */
public class TransactionObjectHolder {
    private static final ThreadLocal<Object> txObject = new ThreadLocal<Object>();

    public static void bind(Object object) {
        txObject.set(object);
    }

    public static Object get() {
        return txObject.get();
    }

    public static void unbind() {
        txObject.remove();
    }
}
