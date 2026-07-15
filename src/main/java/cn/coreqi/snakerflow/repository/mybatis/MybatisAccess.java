package cn.coreqi.snakerflow.repository.mybatis;

import javax.sql.DataSource;
import org.apache.ibatis.session.SqlSessionFactory;
import cn.coreqi.snakerflow.repository.DBAccess;
import cn.coreqi.snakerflow.repository.JdbcExecutor;
import cn.coreqi.snakerflow.repository.jdbc.JdbcAccess;

/**
 * MyBatis 方式的数据库访问。
 *
 * <p>继承 {@link JdbcAccess} 获得全部实体增删改查能力，仅通过覆写 {@link #createExecutor(DataSource)}
 * 将执行器切换为 {@link MybatisExecutor}（连接取自 MyBatis {@link SqlSession}），从而与原生 JDBC
 * 共享同一套 SQL 语句与实体映射，并参与 Spring 声明式事务。无需再单独维护一套执行逻辑。</p>
 *
 * @author yuqs
 * @since 1.0
 */
public class MybatisAccess extends JdbcAccess implements DBAccess {
    private SqlSessionFactory sqlSessionFactory;

    public void setSqlSessionFactory(SqlSessionFactory sqlSessionFactory) {
        this.sqlSessionFactory = sqlSessionFactory;
        this.executor = createExecutor(getDataSource());
    }

    @Override
    protected JdbcExecutor createExecutor(DataSource dataSource) {
        return new MybatisExecutor(sqlSessionFactory);
    }

    public void initialize(Object accessObject) {
        if (accessObject == null) return;
        if (accessObject instanceof SqlSessionFactory) {
            setSqlSessionFactory((SqlSessionFactory) accessObject);
            DataSource ds = this.sqlSessionFactory.getConfiguration().getEnvironment().getDataSource();
            if (ds != null) {
                setDataSource(ds);
            }
        }
    }
}
