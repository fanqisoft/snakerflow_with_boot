package cn.coreqi.snakerflow.repository.hibernate;

import cn.coreqi.snakerflow.domain.entity.Process;
import org.hibernate.SQLQuery;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.FlushMode;
import org.hibernate.engine.jdbc.connections.spi.ConnectionProvider;
import org.hibernate.internal.SessionFactoryImpl;
import org.hibernate.jdbc.Work;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import cn.coreqi.snakerflow.repository.AbstractDBAccess;
import cn.coreqi.snakerflow.repository.DBAccess;
import cn.coreqi.snakerflow.common.exception.SnakerException;
import cn.coreqi.snakerflow.repository.ScriptRunner;
import cn.coreqi.snakerflow.repository.jdbc.JdbcHelper;
import cn.coreqi.snakerflow.domain.entity.*;
import cn.coreqi.snakerflow.domain.entity.composite.CCOrderId;
import cn.coreqi.snakerflow.domain.entity.composite.TaskActorId;
import cn.coreqi.snakerflow.common.util.ClassHelper;

import java.sql.Blob;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/**
 * hibernate 方式的数据库访问。
 *
 * <p>继承 {@link AbstractDBAccess} 获得全部实体增删改查能力，仅以 Hibernate {@link Session} 落地 5 个执行原语：
 * {@code isORM()=true} 时实体方法走 {@code persistEntity}（session.merge），JDBC 分支走
 * {@code executeSql}（SQLQuery）；查询统一通过 {@code getCurrentSession} 参与 Spring 声明式事务。
 * 同时保留 ORM 特有的级联删除 / 强制 INSERT 等覆写。</p>
 *
 * @author yuqs
 * @since 2.0
 */
public class HibernateAccess extends AbstractDBAccess implements DBAccess, org.springframework.beans.factory.DisposableBean {
    private static final Logger log = LoggerFactory.getLogger(HibernateAccess.class);
    /**
     * hibernate 的 session 工厂
     */
    protected SessionFactory sessionFactory;
    /**
     * 非事务上下文下复用的会话（按线程），避免每次 getSession 都新建会话而产生多会话/游离实体问题。
     */
    private static final ThreadLocal<Session> OPEN_SESSION = new ThreadLocal<Session>();

    public void setSessionFactory(final SessionFactory sessionFactory) {
        this.sessionFactory = sessionFactory;
    }

    public void initialize(Object accessObject) {
        if (accessObject == null) return;
        if (accessObject instanceof SessionFactory) {
            this.sessionFactory = (SessionFactory) accessObject;
        }
    }

    public Session getSession() {
        try {
            // 优先使用绑定到 Spring 事务的当前会话（由事务管理器开启并绑定）
            return sessionFactory.getCurrentSession();
        } catch (org.hibernate.HibernateException e) {
            // 非事务上下文（如 auto-schema 初始化）时，复用同线程内已开启的会话
            Session s = OPEN_SESSION.get();
            if (s == null || !s.isOpen()) {
                s = sessionFactory.openSession();
                OPEN_SESSION.set(s);
            }
            return s;
        }
    }

    public Connection getConnection() throws SQLException {
        if (sessionFactory instanceof SessionFactoryImpl) {
            SessionFactoryImpl sessionFactoryImpl = (SessionFactoryImpl) sessionFactory;
            ConnectionProvider provider = sessionFactoryImpl.getServiceRegistry().getService(ConnectionProvider.class);
            if (provider != null) return provider.getConnection();
        }
        return null;
    }

    @Override
    public boolean isORM() {
        return true;
    }

    @Override
    protected void persistEntity(Object entity) {
        getSession().merge(entity);
    }

    /**
     * hibernate 批量保存任务：用 session.save 攒批（强制 INSERT），循环结束后一次性 flush，
     * 减少逐条 merge 带来的多次 flush / JDBC 往返。
     * <p>注意：{@code Task} 主键为应用层赋值（assigned），不可使用 saveOrUpdate —— 否则会被误判为 detached
     * 而发 UPDATE、0 行影响、未插入（见本类 saveProcess 注释）。本路径的实体恒为新对象，故用 save 强制插入。</p>
     */
    @Override
    public void saveTasks(List<Task> tasks) {
        if (tasks == null || tasks.isEmpty()) return;
        Session session = getSession();
        FlushMode old = session.getHibernateFlushMode();
        try {
            session.setHibernateFlushMode(FlushMode.MANUAL);
            for (Task t : tasks) {
                session.save(t);
            }
            session.flush();
        } finally {
            session.setHibernateFlushMode(old);
        }
    }

    /**
     * hibernate 批量保存任务参与者：同上，攒批后一次性 flush。
     */
    @Override
    public void saveTaskActors(List<TaskActor> taskActors) {
        if (taskActors == null || taskActors.isEmpty()) return;
        Session session = getSession();
        FlushMode old = session.getHibernateFlushMode();
        try {
            session.setHibernateFlushMode(FlushMode.MANUAL);
            for (TaskActor ta : taskActors) {
                session.save(ta);
            }
            session.flush();
        } finally {
            session.setHibernateFlushMode(old);
        }
    }

    @Override
    protected void executeSql(String sql, Object[] args, int[] types) {
        SQLQuery query = getSession().createSQLQuery(sql);
        for (int i = 0; i < args.length; i++) {
            query.setParameter(i + 1, args[i]);
        }
        query.executeUpdate();
    }

    @SuppressWarnings("unchecked")
    @Override
    public <T> T queryObject(Class<T> clazz, String sql, Object... args) {
        SQLQuery query = getSession().createSQLQuery(sql);
        query.addEntity(clazz);
        for (int i = 0; i < args.length; i++) {
            query.setParameter(i + 1, args[i]);
        }
        return (T) query.uniqueResult();
    }

    @SuppressWarnings("unchecked")
    @Override
    public <T> List<T> queryList(Class<T> clazz, String sql, Object... args) {
        SQLQuery query = getSession().createSQLQuery(sql);
        query.addEntity(clazz);
        for (int i = 0; i < args.length; i++) {
            query.setParameter(i + 1, args[i]);
        }
        return (List<T>) query.list();
    }

    @Override
    protected Object queryCount(String sql, Object... args) {
        SQLQuery query = getSession().createSQLQuery(sql);
        for (int i = 0; i < args.length; i++) {
            query.setParameter(i + 1, args[i]);
        }
        return query.uniqueResult();
    }

    /* ===================== ORM 特有的覆写 ===================== */

    @SuppressWarnings("deprecation")
    public void updateProcess(Process process) {
        // 实体可能来自上一个事务（detached）或当前会话（managed），用 merge 统一处理
        getSession().merge(process);
        if (process.getContent() != null) {
            Object[] blobArgs = new Object[]{process.getContent(), process.getId()};
            int[] blobTypes = new int[]{java.sql.Types.VARBINARY, java.sql.Types.VARCHAR};
            executeSql(PROCESS_UPDATE_BLOB, blobArgs, blobTypes);
        }
    }

    @SuppressWarnings("deprecation")
    public void saveProcess(Process process) {
        // 流程主键为手动赋值，saveOrUpdate 会被误判为 detached 而发 UPDATE（0 行受影响，未插入）。
        // 部署一定是全新插入，使用 save 强制 INSERT。
        getSession().save(process);
        if (process.getContent() != null) {
            Object[] blobArgs = new Object[]{process.getContent(), process.getId()};
            int[] blobTypes = new int[]{java.sql.Types.VARBINARY, java.sql.Types.VARCHAR};
            executeSql(PROCESS_UPDATE_BLOB, blobArgs, blobTypes);
        }
    }

    public void deleteProcess(Process process) {
        getSession().delete(getSession().load(Process.class, process.getId()));
    }

    public void deleteTask(Task task) {
        List<TaskActor> actors = getTaskActorsByTaskId(task.getId());
        for (TaskActor actor : actors) {
            getSession().delete(actor);
        }
        getSession().delete(getSession().load(Task.class, task.getId()));
    }

    public void deleteOrder(Order order) {
        getSession().delete(getSession().load(Order.class, order.getId()));
    }

    public void deleteHistoryOrder(HistoryOrder historyOrder) {
        getSession().delete(getSession().load(HistoryOrder.class, historyOrder.getId()));
    }

    public void deleteHistoryTask(HistoryTask historyTask) {
        List<HistoryTaskActor> actors = getHistTaskActorsByTaskId(historyTask.getId());
        for (HistoryTaskActor actor : actors) {
            getSession().delete(actor);
        }
        getSession().delete(getSession().load(HistoryTask.class, historyTask.getId()));
    }

    public void deleteSurrogate(Surrogate surrogate) {
        getSession().delete(getSession().load(Surrogate.class, surrogate.getId()));
    }

    public void deleteCCOrder(CCOrder ccorder) {
        getSession().delete(getSession().load(CCOrder.class,
                new CCOrderId(ccorder.getOrderId(), ccorder.getActorId())));
    }

    public void removeTaskActor(String taskId, String... actors) {
        for (String actorId : actors) {
            getSession().delete(getSession().load(TaskActor.class,
                    new TaskActorId(taskId, actorId)));
        }
    }

    public Integer getLatestProcessVersion(String name) {
        SQLQuery query = getSession().createSQLQuery(QUERY_VERSION + " where name = ?");
        query.setParameter(1, name);
        Object result = query.uniqueResult();
        return new Long(ClassHelper.castLong(result)).intValue();
    }

    public Blob createBlob(byte[] bytes) {
        return getSession().getLobHelper().createBlob(bytes);
    }

    public void runScript() {
        getSession().doWork(new Work() {
            public void execute(Connection conn) throws SQLException {
                if (JdbcHelper.isExec(conn)) {
                    return;
                }
                try {
                    String databaseType = JdbcHelper.getDatabaseType(conn);
                    String schema = "db/core/schema-" + databaseType + ".sql";
                    ScriptRunner runner = new ScriptRunner(conn, true);
                    runner.runScript(schema);
                } catch (Exception e) {
                    throw new SnakerException(e);
                }
            }
        });
    }

    @Override
    public void destroy() throws Exception {
        // Hibernate 自身未创建 SessionFactory（由 Spring 托管），此处无需关闭；
        // 若存在独立 openSession 残留则释放线程局部会话。
        Session s = OPEN_SESSION.get();
        if (s != null && s.isOpen()) {
            try {
                s.close();
            } catch (Exception e) {
                log.warn("关闭遗留 Hibernate Session 失败", e);
            }
        }
        OPEN_SESSION.remove();
    }
}
