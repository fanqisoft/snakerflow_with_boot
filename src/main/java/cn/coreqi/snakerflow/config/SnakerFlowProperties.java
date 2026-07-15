package cn.coreqi.snakerflow.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "spring.snakerflow")
public class SnakerFlowProperties {
    private String dbType = "mysql";
    private String accessType = "hibernate";
    private String schedulerType = "spring";
    private boolean autoSchema = false;
    private boolean autoDeploy = false;
    private String cacheType = "memory"; // 可选值: simple(或 memory) / ehcache / spring(由 Spring Cache 托管, 如 redis)
    private String[] processLocations = new String[]{"classpath*:flows/*.snaker"};

    public String getDbType() {
        return dbType;
    }

    public void setDbType(String dbType) {
        this.dbType = dbType;
    }

    public String getAccessType() {
        return accessType;
    }

    public void setAccessType(String accessType) {
        this.accessType = accessType;
    }

    public String getSchedulerType() {
        return schedulerType;
    }

    public void setSchedulerType(String schedulerType) {
        this.schedulerType = schedulerType;
    }

    public boolean isAutoSchema() {
        return autoSchema;
    }

    public void setAutoSchema(boolean autoSchema) {
        this.autoSchema = autoSchema;
    }

    public boolean isAutoDeploy() {
        return autoDeploy;
    }

    public void setAutoDeploy(boolean autoDeploy) {
        this.autoDeploy = autoDeploy;
    }

    public String getCacheType() {
        return cacheType;
    }

    public void setCacheType(String cacheType) {
        this.cacheType = cacheType;
    }

    public String[] getProcessLocations() {
        return processLocations;
    }

    public void setProcessLocations(String[] processLocations) {
        this.processLocations = processLocations;
    }
}
