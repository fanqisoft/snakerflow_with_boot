package cn.coreqi.snakerflow.repository.jdbc;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import javax.sql.DataSource;
import cn.coreqi.snakerflow.repository.JdbcExecutor;
import cn.coreqi.snakerflow.common.exception.SnakerException;
import cn.coreqi.snakerflow.repository.jdbc.JdbcHelper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.datasource.DataSourceUtils;

/**
 * 基于原生 {@link PreparedStatement} 的 JDBC 执行器。
 *
 * <p>连接通过 {@link JdbcHelper#getConnection(DataSource)}（内部委托 Spring {@code DataSourceUtils}）
 * 获取以参与 Spring 声明式事务，不依赖 Spring {@code JdbcTemplate}。</p>
 *
 * @author yuqs
 * @since 2.0
 */
public class PlainJdbcExecutor implements JdbcExecutor {
    private static final Logger log = LoggerFactory.getLogger(PlainJdbcExecutor.class);
    protected final DataSource dataSource;

    public PlainJdbcExecutor(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Connection getConnection() throws SQLException {
        return JdbcHelper.getConnection(dataSource);
    }

    @Override
    public void releaseConnection(Connection conn) {
        if (conn != null) {
            try {
                DataSourceUtils.releaseConnection(conn, dataSource);
            } catch (Exception e) {
                // ignore
            }
        }
    }

    @Override
    public void executeBatch(String sql, List<Object[]> batchArgs, int[] types) {
        if (batchArgs == null || batchArgs.isEmpty()) return;
        if (log.isDebugEnabled()) {
            log.debug("批量增删改数据(plain jdbc)=\n" + sql);
        }
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = getConnection();
            ps = conn.prepareStatement(sql);
            for (Object[] args : batchArgs) {
                setParameters(ps, args, types);
                ps.addBatch();
            }
            ps.executeBatch();
        } catch (SQLException e) {
            throw new SnakerException(e);
        } finally {
            closeQuietly(ps);
            releaseConnection(conn);
        }
    }

    @Override
    public void executeUpdate(String sql, Object[] args, int[] types) {
        if (log.isDebugEnabled()) {
            log.debug("增删改数据(plain jdbc)=\n" + sql);
        }
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = getConnection();
            ps = conn.prepareStatement(sql);
            setParameters(ps, args, types);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new SnakerException(e);
        } finally {
            closeQuietly(ps);
            releaseConnection(conn);
        }
    }

    @Override
    public <T> T queryOne(Class<T> clazz, String sql, Object... args) {
        if (log.isDebugEnabled()) {
            log.debug("查询单条数据=\n" + sql);
        }
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = getConnection();
            ps = conn.prepareStatement(sql);
            setParameters(ps, args, null);
            rs = ps.executeQuery();
            if (rs.next()) {
                if (isSimpleType(clazz)) {
                    return convertScalar(rs.getObject(1), clazz);
                }
                return new BeanPropertyRowMapper<>(clazz).mapRow(rs, 1);
            }
            return null;
        } catch (SQLException e) {
            throw new SnakerException(e);
        } finally {
            closeQuietly(rs);
            closeQuietly(ps);
            releaseConnection(conn);
        }
    }

    @Override
    public <T> List<T> queryList(Class<T> clazz, String sql, Object... args) {
        if (log.isDebugEnabled()) {
            log.debug("查询多条数据=\n" + sql);
        }
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        List<T> result = new ArrayList<>();
        try {
            conn = getConnection();
            ps = conn.prepareStatement(sql);
            setParameters(ps, args, null);
            rs = ps.executeQuery();
            if (isSimpleType(clazz)) {
                while (rs.next()) {
                    result.add(convertScalar(rs.getObject(1), clazz));
                }
            } else {
                BeanPropertyRowMapper<T> mapper = new BeanPropertyRowMapper<>(clazz);
                int rowNum = 0;
                while (rs.next()) {
                    result.add(mapper.mapRow(rs, ++rowNum));
                }
            }
            return result;
        } catch (SQLException e) {
            throw new SnakerException(e);
        } finally {
            closeQuietly(rs);
            closeQuietly(ps);
            releaseConnection(conn);
        }
    }

    @Override
    public Object queryCount(String sql, Object... args) {
        if (log.isDebugEnabled()) {
            log.debug("查询总数=\n" + sql);
        }
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = getConnection();
            ps = conn.prepareStatement(sql);
            setParameters(ps, args, null);
            rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getLong(1);
            }
            return 0L;
        } catch (SQLException e) {
            throw new SnakerException(e);
        } finally {
            closeQuietly(rs);
            closeQuietly(ps);
            releaseConnection(conn);
        }
    }

    /* ---------- 内部工具方法 ---------- */

    protected static boolean isSimpleType(Class<?> clazz) {
        return clazz.isPrimitive()
                || clazz == String.class
                || Number.class.isAssignableFrom(clazz)
                || clazz == Boolean.class || clazz == boolean.class
                || clazz == Character.class || clazz == char.class
                || java.util.Date.class.isAssignableFrom(clazz);
    }

    @SuppressWarnings("unchecked")
    protected static <T> T convertScalar(Object value, Class<T> clazz) {
        if (value == null) return null;
        if (clazz.isInstance(value)) return (T) value;
        if (value instanceof Number) {
            Number n = (Number) value;
            if (clazz == Integer.class) return (T) Integer.valueOf(n.intValue());
            if (clazz == Long.class) return (T) Long.valueOf(n.longValue());
            if (clazz == Double.class) return (T) Double.valueOf(n.doubleValue());
            if (clazz == Float.class) return (T) Float.valueOf(n.floatValue());
            if (clazz == Short.class) return (T) Short.valueOf(n.shortValue());
            if (clazz == Byte.class) return (T) Byte.valueOf(n.byteValue());
        }
        if (clazz == String.class) return (T) value.toString();
        return (T) value;
    }

    protected static void setParameters(PreparedStatement ps, Object[] args, int[] types) throws SQLException {
        if (args == null) return;
        for (int i = 0; i < args.length; i++) {
            Object value = args[i];
            int idx = i + 1;
            if (value == null) {
                int sqlType = (types != null && i < types.length) ? types[i] : Types.VARCHAR;
                ps.setNull(idx, sqlType);
            } else if (value instanceof byte[]) {
                ps.setBytes(idx, (byte[]) value);
            } else if (value instanceof java.sql.Date) {
                ps.setDate(idx, (java.sql.Date) value);
            } else if (value instanceof java.sql.Timestamp) {
                ps.setTimestamp(idx, (java.sql.Timestamp) value);
            } else if (value instanceof java.util.Date) {
                ps.setTimestamp(idx, new java.sql.Timestamp(((java.util.Date) value).getTime()));
            } else {
                ps.setObject(idx, value);
            }
        }
    }

    protected static void closeQuietly(AutoCloseable closeable) {
        if (closeable != null) {
            try {
                closeable.close();
            } catch (Exception e) {
                // ignore
            }
        }
    }
}
