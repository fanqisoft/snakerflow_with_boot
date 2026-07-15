package cn.coreqi.snakerflow.test.runner;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit4.SpringRunner;

import cn.coreqi.snakerflow.SnakerflowApplication;
import cn.coreqi.snakerflow.repository.ScriptRunner;

import javax.sql.DataSource;
import java.sql.Connection;

/**
 * 测试ScriptRunner工具
 * @author yuqs
 * @since 2.0
 */
@RunWith(SpringRunner.class)
@SpringBootTest(classes = SnakerflowApplication.class)
public class TestScriptRunner {
    @Autowired
    private DataSource dataSource;

    @Test
    public void test() {
        try (Connection conn = dataSource.getConnection()) {
            ScriptRunner runner = new ScriptRunner(conn, true);
            runner.runScript("db/schema-mysql.sql");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
