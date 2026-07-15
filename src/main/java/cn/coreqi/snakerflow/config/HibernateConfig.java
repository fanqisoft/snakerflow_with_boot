package cn.coreqi.snakerflow.config;

import org.hibernate.SessionFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.orm.hibernate5.HibernateTransactionManager;
import org.springframework.transaction.PlatformTransactionManager;

import javax.persistence.EntityManagerFactory;

/**
 * Hibernate 访问方式下的事务装配。
 *
 * <p>关键点：Snakerflow 的 DBAccess 通过 {@code sessionFactory.getCurrentSession()} 获取会话，
 * 而 Hibernate 的 {@code SpringSessionContext} 是按 <b>SessionFactory</b> 维度在
 * {@link org.springframework.transaction.support.TransactionSynchronizationManager} 中查找当前会话的。
 * 若沿用 Spring Boot 默认注入的 {@code JpaTransactionManager}，它只会把会话绑定在
 * {@code EntityManagerFactory} 维度，导致 {@code getCurrentSession()} 找不到事务内会话、
 * 回退到非事务的 {@code openSession()}（save 永不提交）。</p>
 *
 * <p>因此这里显式提供一个 {@link HibernateTransactionManager} 并绑定到与 JPA 同一个
 * Hibernate {@link SessionFactory}（由 {@code EntityManagerFactory.unwrap} 得到），
 * 这样既保证 DDL/实体扫描仍由 Spring Boot 的 JPA 自动配置完成，又让 {@code @Transactional}
 * 方法内的 {@code getCurrentSession()} 能拿到会被提交的事务会话。该 bean 会覆盖 Spring Boot
 * 自动配置的 {@code JpaTransactionManager}（其条件为 {@code @ConditionalOnMissingBean}）。</p>
 *
 * <p>注意：事务管理器直接依赖 {@code EntityManagerFactory} 并在方法内 unwrap，避免再声明一个
 * 独立的 {@code SessionFactory} bean 而形成 “sessionFactory -> EntityManagerFactory -> transactionManager”
 * 的循环依赖。</p>
 */
@Configuration
public class HibernateConfig {

    @Bean
    @Primary
    public PlatformTransactionManager transactionManager(EntityManagerFactory entityManagerFactory) {
        SessionFactory sessionFactory = entityManagerFactory.unwrap(SessionFactory.class);
        return new HibernateTransactionManager(sessionFactory);
    }
}
