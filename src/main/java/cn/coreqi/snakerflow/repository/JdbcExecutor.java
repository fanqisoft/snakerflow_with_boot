package cn.coreqi.snakerflow.repository;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/**
 * JDBC 执行器抽象。
 *
 * <p>将“如何执行一条 SQL / 查询”与具体访问实现解耦，使 {@code JdbcAccess} 等类只需持有
 * 一个执行器即可切换底层执行方式（原生 PreparedStatement / Spring JdbcTemplate / MyBatis SqlSession），
 * 而无需为每种方式各写一套平行的访问类。</p>
 *
 * <p>仅涵盖 JDBC 风格的操作（SQL 文本 + 参数）。ORM 特有的“按对象持久化”不在本接口内，
 * 由访问基类的 {@code persistEntity} 单独承载（JDBC 实现为空操作，Hibernate 实现为 session.merge）。</p>
 *
 * @author yuqs
 * @since 2.0
 */
public interface JdbcExecutor {

    /**
     * 获取数据库连接（由执行器按自身策略决定，通常参与 Spring 声明式事务）。
     */
    Connection getConnection() throws SQLException;

    /**
     * 释放连接（在 Spring 托管事务下通常并不真正关闭）。
     */
    void releaseConnection(Connection conn);

    /**
     * 执行 INSERT / UPDATE / DELETE。
     */
    void executeUpdate(String sql, Object[] args, int[] types);

    /**
     * 批量执行同一 SQL、多组参数的 INSERT / UPDATE / DELETE。
     * 非 ORM 执行器使用 JDBC addBatch/executeBatch 减少网络往返。
     */
    void executeBatch(String sql, List<Object[]> batchArgs, int[] types);

    /**
     * 查询单条记录并映射为 clazz 类型对象。
     */
    <T> T queryOne(Class<T> clazz, String sql, Object... args);

    /**
     * 查询多条记录并映射为 clazz 类型对象列表。
     */
    <T> List<T> queryList(Class<T> clazz, String sql, Object... args);

    /**
     * 查询总数（count）。
     */
    Object queryCount(String sql, Object... args);
}
