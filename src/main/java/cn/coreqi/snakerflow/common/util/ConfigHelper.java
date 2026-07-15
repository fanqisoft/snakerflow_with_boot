package cn.coreqi.snakerflow.common.util;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 配置属性帮助类
 * @author yuqs
 * @since 1.0
 */
public class ConfigHelper
{
    private static final transient Logger log = LoggerFactory.getLogger(ConfigHelper.class);
    
    /**
     * 可动态指定的配置文件名（默认 snaker.properties）。
     * 通过 {@link #setPropertiesFilename(String)} 在首次 {@link #getProperties()} 之前设置，
     * 即可从 classpath 中加载其它名称的属性文件。
     */
    private static String propertiesFilename = "snaker.properties";
    /**
     * 配置属性对象静态化
     */
    private static Properties properties;

    /**
     * 动态设置自动加载时使用的属性文件名（仅对 classpath 内资源生效）。
     * 需在首次调用 {@link #getProperties()} 前设置；之后调用 {@link #loadProperties(Properties)} 或
     * {@link #loadProperties(File)} 仍可直接以任意来源覆盖。
     * @param filename classpath 下的属性文件名
     */
    public static void setPropertiesFilename(String filename) {
        if (filename != null && !filename.trim().isEmpty()) {
            propertiesFilename = filename.trim();
        }
    }

    public static String getPropertiesFilename() {
        return propertiesFilename;
    }

    public static Properties getProperties() {
        if(properties == null) {
            synchronized (ConfigHelper.class) {
                if(properties == null) {
                    loadProperties(propertiesFilename);
                }
            }
        }
        return properties;
	}

    /**
     * 根据key获取配置的字符串value值
     * @param key
     * @return
     */
    public static String getProperty(String key) {
        if (key == null) {
            return null;
        }
        return getProperties().getProperty(key);
    }
    
    /**
     * 根据key获取配置的数字value值
     * @param key
     * @return
     */
    public static int getNumerProperty(String key) {
        String value = getProperties().getProperty(key);
        if (value == null || value.isEmpty()) {
            return 0;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            // 如果解析失败，说明不是合法数字
            return 0;
        }
    }

    public static void loadProperties(Properties props) {
        properties = props;
    }
    
    /**
     * 根据指定的文件名称，从类路径中加载属性文件，构造Properties对象
     * @param filename 属性文件名称
     */
    public static void loadProperties(String filename) {
    	InputStream in = null;
        ClassLoader threadContextClassLoader = Thread.currentThread().getContextClassLoader();
        properties = new Properties();
        if (threadContextClassLoader != null) {
        	in = threadContextClassLoader.getResourceAsStream(filename);
        }
        if (in == null) {
        	in = ConfigHelper.class.getResourceAsStream(filename);
            if (in == null) {
                log.warn("No properties file found in the classpath by filename " + filename);
            }
        } else {
            try {
                properties.load(in);
                log.info("Properties read " + properties);
            } catch (Exception e) {
                log.error("Error reading from " + filename, e);
            } finally {
                try {
                    in.close();
                } catch (IOException e) {
                    log.warn("IOException while closing InputStream: " + e.getMessage());
                }
            }
        }
    }

    /**
     * 从任意文件系统路径加载属性文件，覆盖当前配置。
     * 适用于 classpath 之外的外部化配置（如容器挂载的配置目录、运维指定的独立配置文件）。
     * @param file 属性文件
     * @throws IOException 文件读取失败
     */
    public static void loadProperties(File file) throws IOException {
        InputStream in = new FileInputStream(file);
        try {
            Properties p = new Properties();
            p.load(in);
            properties = p;
            log.info("Properties read from file " + file);
        } finally {
            try {
                in.close();
            } catch (IOException e) {
                log.warn("IOException while closing InputStream: " + e.getMessage());
            }
        }
    }

}
