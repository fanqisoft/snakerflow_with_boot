package cn.coreqi.snakerflow.repository.mybatis;

import java.sql.Connection;
import java.sql.SQLException;
import org.apache.ibatis.session.SqlSession;
import org.apache.ibatis.session.SqlSessionFactory;
import cn.coreqi.snakerflow.repository.jdbc.PlainJdbcExecutor;
import cn.coreqi.snakerflow.repository.mybatis.TransactionObjectHolder;

/**
 * 基于 MyBatis {@link SqlSession} 的 JDBC 执行器。
 *
 * <p>复用原生 {@code PlainJdbcExecutor} 的全部 SQL 执行逻辑，仅把连接来源替换为 MyBatis 的 SqlSession，
 * 从而与原生 JDBC 共享同一套 SQL 语句与实体映射，并参与 Spring 声明式事务（或回退到本地事务）。</p>
 *
 * @author yuqs
 * @since 2.0
 */
public class MybatisExecutor extends PlainJdbcExecutor {
    private final SqlSessionFactory sqlSessionFactory;
    /**
     * 非事务上下文下复用的会话（按线程），避免每次 getSession 都新建会话而产生多会话/游离实体问题。
     */
    private static final ThreadLocal<SqlSession> OPEN_SESSION = new ThreadLocal<SqlSession>();

    public MybatisExecutor(SqlSessionFactory sqlSessionFactory) {
        super(null);
        this.sqlSessionFactory = sqlSessionFactory;
    }

    private SqlSession getSession() {
        try {
            // 在 Spring 环境下，使用 org.mybatis.spring.SqlSessionUtils 保证与 Spring 声明式事务同步
            return org.mybatis.spring.SqlSessionUtils.getSqlSession(sqlSessionFactory);
        } catch (NoClassDefFoundError | Exception e) {
            // 降级为非 Spring 环境的本地事务 Session 获取方式
            SqlSession session = (SqlSession) TransactionObjectHolder.get();
            if (session != null) return session;
            return sqlSessionFactory.openSession();
        }
    }

    @Override
    public Connection getConnection() throws SQLException {
        return getSession().getConnection();
    }

    @Override
    public void releaseConnection(Connection conn) {
        // 连接由 MyBatis SqlSession 管理，不在此处释放
    }
}
