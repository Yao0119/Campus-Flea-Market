package cn.edu.xaufe.market.dao;

import cn.edu.xaufe.market.util.Database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 包级轻量 JDBC 执行与事务辅助类。
 * 统一封装连接生命周期管理（try-with-resources）、手动事务提交/回滚及参数化 SQL 执行。
 */
final class Sql {
    private Sql() {}

    /** 在持有数据库连接的上下文中执行操作的函数式接口。 */
    @FunctionalInterface
    interface Work<T> {
        T run(Connection connection) throws SQLException;
    }

    /** 打开连接执行单次数据库工作，结束后自动关闭连接。 */
    static <T> T use(Work<T> work) throws SQLException {
        try (Connection connection = Database.open()) {
            return work.run(connection);
        }
    }

    /**
     * 在显式事务中执行数据库操作：成功提交，发生异常时自动回滚并保留抑制异常信息。
     */
    static <T> T transaction(Work<T> work) throws SQLException {
        return use(connection -> {
            connection.setAutoCommit(false);
            try {
                T result = work.run(connection);
                connection.commit();
                return result;
            } catch (SQLException | RuntimeException error) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackError) {
                    error.addSuppressed(rollbackError);
                }
                throw error;
            }
        });
    }

    /** 执行参数化查询，将每行结果按列别名映射为顺序保持的 Map 列表。 */
    static List<Map<String, Object>> list(Connection connection, String sql, Object... parameters) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            bind(statement, parameters);
            try (ResultSet result = statement.executeQuery()) {
                List<Map<String, Object>> rows = new ArrayList<>();
                ResultSetMetaData meta = result.getMetaData();
                while (result.next()) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    for (int index = 1; index <= meta.getColumnCount(); index++) {
                        // 使用 getColumnLabel 以识别 SQL 中的 AS 别名
                        row.put(meta.getColumnLabel(index), result.getObject(index));
                    }
                    rows.add(row);
                }
                return rows;
            }
        }
    }

    /** 查询单行记录，无匹配结果时返回 null。 */
    static Map<String, Object> one(Connection connection, String sql, Object... parameters) throws SQLException {
        List<Map<String, Object>> rows = list(connection, sql, parameters);
        return rows.isEmpty() ? null : rows.get(0);
    }

    /** 执行 INSERT/UPDATE/DELETE 语句并返回受影响行数。 */
    static int update(Connection connection, String sql, Object... parameters) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            bind(statement, parameters);
            return statement.executeUpdate();
        }
    }

    /** 执行 INSERT 语句并返回数据库自增生成的主键编号。 */
    static int insert(Connection connection, String sql, Object... parameters) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(statement, parameters);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        }
        throw new SQLException("Database did not return an inserted record ID");
    }

    /** 按顺序为 PreparedStatement 绑定参数，防止 SQL 注入。 */
    private static void bind(PreparedStatement statement, Object[] parameters) throws SQLException {
        for (int index = 0; index < parameters.length; index++) {
            statement.setObject(index + 1, parameters[index]);
        }
    }
}
