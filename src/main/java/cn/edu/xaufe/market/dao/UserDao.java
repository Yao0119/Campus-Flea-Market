package cn.edu.xaufe.market.dao;

import cn.edu.xaufe.market.util.DomainException;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;

/**
 * 用户数据访问对象。
 * 负责登录认证信息查询、新用户注册、个人资料维护及管理员启停普通账号操作。
 */
public final class UserDao {
    /** 不含密码摘要的公共用户字段投影，避免将口令哈希暴露给视图层。 */
    private static final String PUBLIC_FIELDS = "id, username, nickname, email, phone, role, status, created_at AS createdAt";

    /** 根据用户名查询含密码摘要的认证记录，仅用于登录验证。 */
    public Map<String, Object> authRow(String username) throws SQLException {
        return Sql.use(connection -> Sql.one(connection,
                "SELECT " + PUBLIC_FIELDS + ", password_hash AS passwordHash FROM users WHERE username=?", username));
    }

    /** 按用户编号查询公开用户信息。 */
    public Map<String, Object> find(int id) throws SQLException {
        return Sql.use(connection -> Sql.one(connection, "SELECT " + PUBLIC_FIELDS + " FROM users WHERE id=?", id));
    }

    /** 查询全部用户列表（管理员优先排列），用于后台用户管理。 */
    public List<Map<String, Object>> all() throws SQLException {
        return Sql.use(connection -> Sql.list(connection,
                "SELECT " + PUBLIC_FIELDS + " FROM users ORDER BY role DESC, id ASC"));
    }

    /** 注册新普通用户；若触发 MySQL 唯一索引冲突（错误码 1062），转换为友好的业务异常。 */
    public void register(String username, String hash, String nickname, String email, String phone) throws SQLException {
        try {
            Sql.use(connection -> Sql.update(connection,
                    "INSERT INTO users (username,password_hash,nickname,email,phone) VALUES (?,?,?,?,?)",
                    username, hash, nickname, email, phone));
        } catch (SQLException error) {
            if (error.getErrorCode() == 1062) {
                throw new DomainException("该用户名已被使用。");
            }
            throw error;
        }
    }

    /** 更新用户昵称、邮箱与联系电话。 */
    public void updateProfile(int userId, String nickname, String email, String phone) throws SQLException {
        Sql.use(connection -> Sql.update(connection, "UPDATE users SET nickname=?,email=?,phone=? WHERE id=?",
                nickname, email, phone, userId));
    }

    /**
     * 启停指定普通用户账号状态；在事务内加行锁复核角色，禁止变更管理员账号状态。
     */
    public void setStatus(int userId, String status) throws SQLException {
        Sql.transaction(connection -> {
            Map<String, Object> user = Sql.one(connection, "SELECT role FROM users WHERE id=? FOR UPDATE", userId);
            if (user == null) {
                throw new DomainException(404, "用户不存在。");
            }
            if (!"USER".equals(user.get("role"))) {
                throw new DomainException(403, "不能变更管理员账号的状态。");
            }
            Sql.update(connection, "UPDATE users SET status=? WHERE id=?", status, userId);
            return null;
        });
    }
}
