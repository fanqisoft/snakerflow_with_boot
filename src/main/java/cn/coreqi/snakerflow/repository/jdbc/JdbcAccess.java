package cn.coreqi.snakerflow.repository.jdbc;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import javax.sql.DataSource;
import cn.coreqi.snakerflow.repository.AbstractDBAccess;
import cn.coreqi.snakerflow.repository.DBAccess;
import cn.coreqi.snakerflow.repository.JdbcExecutor;

/**
 * 原生 JDBC（plain jdbc）数据库访问实现。
 *
 * <p>继承 {@link AbstractDBAccess} 获得全部实体增删改查能力，仅通过注入的 {@link JdbcExecutor}
 * 决定底层执行方式（默认 {@link PlainJdbcExecutor}）。与 {@code SpringJdbcAccess} / {@code MybatisAccess}
 * 共享同一套实体方法与 SQL，不再各自重复实现 5 个执行原语。</p>
 *
 * @author yuqs
 * @since 1.0
 */
public class JdbcAccess extends AbstractDBAccess implements DBAccess {
    protected JdbcExecutor executor;

    /**
     * 创建底层的 JDBC 执行器。子类（SpringJdbcAccess / MybatisAccess）覆写以切换执行策略。
     */
    protected JdbcExecutor createExecutor(DataSource dataSource) {
        return new PlainJdbcExecutor(dataSource);
    }

    private JdbcExecutor getExecutor() {
        if (executor == null) {
            executor = createExecutor(getDataSource());
        }
        return executor;
    }

    @Override
    public void setDataSource(DataSource dataSource) {
        super.setDataSource(dataSource);
        this.executor = createExecutor(dataSource);
    }

    @Override
    protected Connection getConnection() throws SQLException {
        return getExecutor().getConnection();
    }

    @Override
    protected void releaseConnection(Connection conn) {
        getExecutor().releaseConnection(conn);
    }

    @Override
    protected void executeSql(String sql, Object[] args, int[] types) {
        getExecutor().executeUpdate(sql, args, types);
    }

    @Override
    protected void executeBatch(String sql, List<Object[]> batchArgs, int[] types) {
        getExecutor().executeBatch(sql, batchArgs, types);
    }

    @Override
    protected void persistEntity(Object entity) {
        // JDBC 模式不通过对象持久化，实体写入统一走 executeSql
    }

    @Override
    public <T> T queryObject(Class<T> clazz, String sql, Object... args) {
        return getExecutor().queryOne(clazz, sql, args);
    }

    @Override
    public <T> List<T> queryList(Class<T> clazz, String sql, Object... args) {
        return getExecutor().queryList(clazz, sql, args);
    }

    @Override
    protected Object queryCount(String sql, Object... args) {
        return getExecutor().queryCount(sql, args);
    }
}
