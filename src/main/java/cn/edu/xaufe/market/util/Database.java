package cn.edu.xaufe.market.util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * JDBC 数据库连接工具类。
 * 通过环境变量读取连接地址与凭据，未配置时回退到本地默认开发配置。
 */
public final class Database {
    private static final String DEFAULT_URL = "jdbc:mysql://127.0.0.1:3306/campus_market"
            + "?useUnicode=true&characterEncoding=UTF-8&connectionTimeZone=Asia/Shanghai";

    static {
        try {
            // 显式加载 MySQL 8.x JDBC 驱动，确保 Tomcat 等容器环境下可用
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException error) {
            throw new ExceptionInInitializerError(error);
        }
    }

    private Database() {}

    /**
     * 打开一个新的 JDBC 数据库连接，由调用方负责关闭。
     */
    public static Connection open() throws SQLException {
        return DriverManager.getConnection(
                config("MARKET_DB_URL", DEFAULT_URL),
                config("MARKET_DB_USER", "root"),
                config("MARKET_DB_PASSWORD", ""));
    }

    /** 读取环境变量配置，未设置时返回默认值。 */
    private static String config(String key, String fallback) {
        String value = System.getenv(key);
        return value == null ? fallback : value;
    }
}
