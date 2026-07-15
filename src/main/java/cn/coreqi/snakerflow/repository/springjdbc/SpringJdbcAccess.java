package cn.coreqi.snakerflow.repository.springjdbc;

import javax.sql.DataSource;
import cn.coreqi.snakerflow.repository.DBAccess;
import cn.coreqi.snakerflow.repository.jdbc.JdbcAccess;
import cn.coreqi.snakerflow.repository.JdbcExecutor;

/**
 * 基于 Spring {@link org.springframework.jdbc.core.JdbcTemplate} 的 JDBC 数据库访问实现（spring-jdbc）。
 *
 * <p>仅覆写 {@link #createExecutor(DataSource)} 将执行器切换为 {@link JdbcTemplateExecutor}，
 * 其余实体方法与连接/事务管理全部复用 {@link JdbcAccess}（进而复用 {@link cn.coreqi.snakerflow.repository.AbstractDBAccess}），
 * 与原生 {@code JdbcAccess} 的区别仅在于 SQL 执行方式，不再重复实现 5 个执行原语。</p>
 *
 * @author yuqs
 * @since 1.0
 */
public class SpringJdbcAccess extends JdbcAccess implements DBAccess {

    @Override
    protected JdbcExecutor createExecutor(DataSource dataSource) {
        return new JdbcTemplateExecutor(dataSource);
    }
}
