package cn.coreqi.snakerflow.config;

import cn.coreqi.snakerflow.service.Completion;
import cn.coreqi.snakerflow.core.IManagerService;
import cn.coreqi.snakerflow.api.INoGenerator;
import cn.coreqi.snakerflow.core.IOrderService;
import cn.coreqi.snakerflow.core.IProcessService;
import cn.coreqi.snakerflow.core.IQueryService;
import cn.coreqi.snakerflow.core.ITaskService;
import cn.coreqi.snakerflow.core.SnakerEngine;
import cn.coreqi.snakerflow.core.impl.SnakerEngineImpl;
import cn.coreqi.snakerflow.service.TaskAccessStrategy;
import cn.coreqi.snakerflow.repository.DBAccess;
import cn.coreqi.snakerflow.repository.dialect.*;
import cn.coreqi.snakerflow.repository.hibernate.HibernateAccess;
import cn.coreqi.snakerflow.repository.jdbc.JdbcAccess;
import cn.coreqi.snakerflow.repository.mybatis.MybatisAccess;
import cn.coreqi.snakerflow.common.cache.CacheManager;
import cn.coreqi.snakerflow.common.cache.ehcache.EhCacheManager;
import cn.coreqi.snakerflow.common.cache.memory.MemoryCacheManager;
import cn.coreqi.snakerflow.api.impl.DefaultNoGenerator;
import cn.coreqi.snakerflow.service.impl.GeneralAccessStrategy;
import cn.coreqi.snakerflow.service.impl.GeneralCompletion;
import cn.coreqi.snakerflow.service.impl.LogInterceptor;
import cn.coreqi.snakerflow.service.impl.SurrogateInterceptor;
import cn.coreqi.snakerflow.service.impl.SchedulerInterceptor;
import cn.coreqi.snakerflow.api.impl.SpelExpression;
import cn.coreqi.snakerflow.common.cache.springcache.SpringCacheManager;
import cn.coreqi.snakerflow.repository.springjdbc.SpringJdbcAccess;
import org.apache.ibatis.session.SqlSessionFactory;
import org.hibernate.SessionFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationListener;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.persistence.EntityManagerFactory;
import javax.sql.DataSource;

@Configuration
@EnableConfigurationProperties(SnakerFlowProperties.class)
public class SnakeFlowConfiguration {
    private static final Logger log = LoggerFactory.getLogger(SnakeFlowConfiguration.class);

    @Bean
    @ConditionalOnMissingBean
    public Dialect snakerDialect(SnakerFlowProperties properties) {
        String dbType = properties.getDbType();
        if (dbType == null) {
            return new MySqlDialect();
        }
        switch (dbType.toLowerCase()) {
            case "oracle":
                return new OracleDialect();
            case "postgresql":
            case "postgres":
                return new PostgresqlDialect();
            case "sqlserver":
                return new SQLServerDialect();
            case "h2":
                return new H2Dialect();
            case "db2":
                return new Db2Dialect();
            case "mysql":
            default:
                return new MySqlDialect();
        }
    }

    @Bean
    @ConditionalOnProperty(prefix = "spring.snakerflow", name = "access-type", havingValue = "hibernate", matchIfMissing = true)
    @ConditionalOnMissingBean(DBAccess.class)
    HibernateAccess hibernateEntityManagerDbAccess(EntityManagerFactory entityManagerFactory, Dialect dialect) {
        HibernateAccess hibernateAccess = new HibernateAccess();
        SessionFactory sessionFactory = entityManagerFactory.unwrap(SessionFactory.class);
        if (sessionFactory == null) {
            throw new IllegalStateException("Unable to unwrap SessionFactory from EntityManagerFactory");
        }
        hibernateAccess.setSessionFactory(sessionFactory);
        hibernateAccess.setDialect(dialect);
        return hibernateAccess;
    }



    @Bean
    @ConditionalOnProperty(prefix = "spring.snakerflow", name = "access-type", havingValue = "mybatis")
    @ConditionalOnMissingBean(DBAccess.class)
    MybatisAccess mybatisDbAccessdb(SqlSessionFactory sqlSessionFactory, Dialect dialect) {
        MybatisAccess mybatisAccess = new MybatisAccess();
        mybatisAccess.setSqlSessionFactory(sqlSessionFactory);
        mybatisAccess.setDialect(dialect);
        return mybatisAccess;
    }

    @Bean
    @ConditionalOnProperty(prefix = "spring.snakerflow", name = "access-type", havingValue = "jdbc")
    @ConditionalOnMissingBean(DBAccess.class)
    JdbcAccess jdbcAccess(DataSource dataSource, Dialect dialect) {
        JdbcAccess jdbcAccess = new JdbcAccess();
        jdbcAccess.setDataSource(dataSource);
        jdbcAccess.setDialect(dialect);
        return jdbcAccess;
    }

    @Bean
    @ConditionalOnProperty(prefix = "spring.snakerflow", name = "access-type", havingValue = "spring-jdbc")
    @ConditionalOnMissingBean(DBAccess.class)
    SpringJdbcAccess springJdbcAccess(DataSource dataSource, Dialect dialect) {
        SpringJdbcAccess jdbcAccess = new SpringJdbcAccess();
        jdbcAccess.setDataSource(dataSource);
        jdbcAccess.setDialect(dialect);
        return jdbcAccess;
    }


    @Bean
    @ConditionalOnBean(DBAccess.class)
    @ConditionalOnMissingBean(SnakerEngine.class)
    SnakerEngine snakerEngine(IProcessService processService,
                                    IOrderService orderService,
                                    ITaskService taskService,
                                    IManagerService managerService,
                                    IQueryService queryService) {
        return new SnakerEngineImpl(processService, orderService, taskService, managerService, queryService);
    }

    @Bean("snakerCacheManager")
    @ConditionalOnMissingBean(CacheManager.class)
    CacheManager cacheManager(SnakerFlowProperties properties,
                              @org.springframework.beans.factory.annotation.Autowired(required = false) org.springframework.cache.CacheManager springCacheManager) {
        String cacheType = properties.getCacheType();
        if ("spring".equalsIgnoreCase(cacheType)) {
            // 由 Spring Cache 托管(redis / caffeine 等, 具体取决于 spring.cache.type)
            if (springCacheManager == null) {
                throw new IllegalStateException(
                        "cache-type=spring 需要 Spring 容器中存在 org.springframework.cache.CacheManager" +
                        "(例如配置 spring.cache.type=redis / ehcache), 但当前容器中不存在。");
            }
            return new SpringCacheManager(springCacheManager);
        }
        if ("ehcache".equalsIgnoreCase(cacheType)) {
            // 若 Spring 已托管了 ehcache(CacheManager.create 产生的 EhCacheCacheManager), 优先复用,
            // 避免重复创建 net.sf.ehcache.CacheManager 导致 "Another unnamed CacheManager already exists"
            if (springCacheManager instanceof org.springframework.cache.ehcache.EhCacheCacheManager) {
                return new SpringCacheManager(springCacheManager);
            }
            // 否则使用自身依赖(net.sf.ehcache)按 classpath 下 ehcache.xml 初始化
            return new EhCacheManager();
        }
        // simple / memory(默认): 基于 JVM 内存
        return new MemoryCacheManager();
    }

    @Bean
    @ConditionalOnProperty(prefix = "spring.cache", name = "type", havingValue = "ehcache")
    public org.springframework.cache.CacheManager ehcacheCacheManager() {
        // ehcache 2.x 的匿名 CacheManager 在 JVM 内是全局单例，surefire 单 JVM 内多个 Spring 测试上下文
        // 会各自尝试 new，导致 "Another unnamed CacheManager already exists"。这里改为命名且在已存在时复用，
        // 保证同一 JVM 内只创建一个 CacheManager 实例（覆盖 Spring Boot 默认每次 new 的行为）。
        net.sf.ehcache.CacheManager ehcacheManager = net.sf.ehcache.CacheManager.getCacheManager("snakerflow");
        if (ehcacheManager == null) {
            // CacheManager.create() 会复用已存在的同名实例，避免 new 导致的 "Another unnamed CacheManager already exists"
            ehcacheManager = net.sf.ehcache.CacheManager.create();
        }
        return new org.springframework.cache.ehcache.EhCacheCacheManager(ehcacheManager);
    }

    @Bean
    Completion completion() {
        return new GeneralCompletion();
    }

    @Bean
    TaskAccessStrategy taskAccessStrategy() {
        return new GeneralAccessStrategy();
    }

    @Bean
    INoGenerator noGenerator() {
        return new DefaultNoGenerator();
    }

    @Bean
    LogInterceptor logInterceptor() {
        return new LogInterceptor();
    }

    @Bean
    SurrogateInterceptor surrogateInterceptor() {
        return new SurrogateInterceptor();
    }

    @Bean
    SchedulerInterceptor schedulerInterceptor() {
        return new SchedulerInterceptor();
    }

    @Bean
    SpelExpression spelExpression() {
        return new SpelExpression();
    }

    @Bean
    @org.springframework.boot.autoconfigure.condition.ConditionalOnClass(org.quartz.Scheduler.class)
    @ConditionalOnProperty(prefix = "spring.snakerflow", name = "scheduler-type", havingValue = "spring", matchIfMissing = true)
    @org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean(cn.coreqi.snakerflow.scheduling.IScheduler.class)
    cn.coreqi.snakerflow.scheduling.IScheduler springQuartzScheduler(ApplicationContext ctx) {
        String[] beanNames = ctx.getBeanNamesForType(org.quartz.Scheduler.class);
        if (beanNames.length > 0) {
            org.quartz.Scheduler springQuartzScheduler = ctx.getBean(org.quartz.Scheduler.class);
            return new cn.coreqi.snakerflow.scheduling.quartz.QuartzScheduler(springQuartzScheduler);
        }
        return new cn.coreqi.snakerflow.scheduling.quartz.QuartzScheduler();
    }

    @Bean
    @ConditionalOnProperty(prefix = "spring.snakerflow", name = "scheduler-type", havingValue = "native")
    @org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean(cn.coreqi.snakerflow.scheduling.IScheduler.class)
    cn.coreqi.snakerflow.scheduling.IScheduler nativeQuartzScheduler() {
        return new cn.coreqi.snakerflow.scheduling.quartz.QuartzScheduler();
    }

    /**
     * 流程节点解析器（Parser）统一以 {@code @Component("标签名")} 形式注册到 Spring 容器，
     * 不再逐个声明 @Bean。运行时由 {@link cn.coreqi.snakerflow.parser.ModelParser}
     * 通过 {@code SpringContextHolder.getBeansOfType(NodeParser.class)} 以 Map（bean 名=标签名）形式集合获取。
     */

    @Bean
    public org.springframework.context.ApplicationListener<ApplicationReadyEvent> snakerFlowProcessAutoDeployer(
            SnakerEngine engine,
            SnakerFlowProperties properties,
            ApplicationContext context) {
        return event -> {
            if (!properties.isAutoDeploy()) {
                return;
            }
            if (properties.getProcessLocations() != null) {
                for (String location : properties.getProcessLocations()) {
                    try {
                        org.springframework.core.io.Resource[] resources = context.getResources(location);
                        for (org.springframework.core.io.Resource resource : resources) {
                            if (resource.exists()) {
                                try (java.io.InputStream in = resource.getInputStream()) {
                                    engine.process().deploy(in);
                                } catch (Exception e) {
                                    log.warn("Process deployment failed for {}", resource, e);
                                }
                            }
                        }
                    } catch (Exception e) {
                        log.warn("Auto deploy search failed for location {}", location, e);
                    }
                }
            }
        };
    }

    @Bean
    @ConditionalOnProperty(prefix = "spring.snakerflow", name = "auto-schema", havingValue = "true")
    public ApplicationListener<ApplicationReadyEvent> snakerFlowSchemaInitializer(DBAccess dbAccess) {
        return event -> {
            try {
                dbAccess.runScript();
            } catch (Exception e) {
                log.warn("Auto schema initialization failed", e);
            }
        };
    }
}
