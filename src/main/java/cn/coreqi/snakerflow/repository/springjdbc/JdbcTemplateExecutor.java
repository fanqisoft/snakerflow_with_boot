package cn.coreqi.snakerflow.repository.springjdbc;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import javax.sql.DataSource;
import cn.coreqi.snakerflow.repository.JdbcExecutor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceUtils;

/**
 * 基于 Spring {@link JdbcTemplate} 的 JDBC 执行器（spring-jdbc）。
 *
 * <p>与原生 {@code PlainJdbcExecutor} 的区别仅在于 SQL 执行方式（JdbcTemplate vs 原生 PreparedStatement），
 * 两者共享同一套 SQL 语句与实体映射。通过执行器策略注入，避免再为 JdbcTemplate 写一条平行的访问类。</p>
 *
 * @author yuqs
 * @since 2.0
 */
public class JdbcTemplateExecutor implements JdbcExecutor {
    private static final Logger log = LoggerFactory.getLogger(JdbcTemplateExecutor.class);
    private final JdbcTemplate template;

    public JdbcTemplateExecutor(DataSource dataSource) {
        this.template = new JdbcTemplate(dataSource);
    }

    @Override
    public Connection getConnection() throws SQLException {
        return DataSourceUtils.getConnection(template.getDataSource());
    }

    @Override
    public void releaseConnection(Connection conn) {
        if (conn != null) {
            try {
                DataSourceUtils.releaseConnection(conn, template.getDataSource());
            } catch (Exception e) {
                // ignore
            }
        }
    }

    @Override
    public void executeBatch(String sql, List<Object[]> batchArgs, int[] types) {
        if (batchArgs == null || batchArgs.isEmpty()) return;
        if (log.isDebugEnabled()) {
            log.debug("批量增删改数据(Spring JdbcTemplate)=\n" + sql);
        }
        template.batchUpdate(sql, batchArgs, types);
    }

    @Override
    public void executeUpdate(String sql, Object[] args, int[] types) {
        if (log.isDebugEnabled()) {
            log.debug("增删改数据(Spring JdbcTemplate)=\n" + sql);
        }
        template.update(sql, args, types);
    }

    @Override
    public <T> T queryOne(Class<T> clazz, String sql, Object... args) {
        if (log.isDebugEnabled()) {
            log.debug("查询单条数据=\n" + sql);
        }
        try {
            if (isSimpleType(clazz)) {
                return template.queryForObject(sql, clazz, args);
            }
            return (T) template.queryForObject(sql, args, new BeanPropertyRowMapper<>(clazz));
        } catch (EmptyResultDataAccessException e) {
            // 与 PlainJdbcExecutor 行为保持一致：查询结果为空时返回 null 而非抛异常
            return null;
        }
    }

    @Override
    public <T> List<T> queryList(Class<T> clazz, String sql, Object... args) {
        if (log.isDebugEnabled()) {
            log.debug("查询多条数据=\n" + sql);
        }
        return (List<T>) template.query(sql, args, new BeanPropertyRowMapper<>(clazz));
    }

    @Override
    public Object queryCount(String sql, Object... args) {
        return template.queryForObject(sql, Long.class, args);
    }

    private static boolean isSimpleType(Class<?> clazz) {
        return clazz.isPrimitive()
                || clazz == String.class
                || Number.class.isAssignableFrom(clazz)
                || clazz == Boolean.class || clazz == boolean.class
                || clazz == Character.class || clazz == char.class
                || java.util.Date.class.isAssignableFrom(clazz);
    }
}
