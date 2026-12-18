package cn.edu.xaufe.market.web;

import cn.edu.xaufe.market.dao.UserDao;
import cn.edu.xaufe.market.util.DomainException;
import cn.edu.xaufe.market.util.Forms;
import cn.edu.xaufe.market.util.Passwords;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;
import java.util.Map;

/**
 * 用户认证控制器，处理登录（/login）、注册（/register）与退出（/logout）。
 */
@WebServlet(urlPatterns = {"/login", "/register", "/logout"})
public final class AuthServlet extends BaseServlet {
    /** 账号不存在时用于占位执行的虚拟摘要，防止通过响应时间差异枚举用户名。 */
    private static final String DUMMY_HASH =
            "120000:YHM/xSLZKTlJl1Ul2AlEhA==:HTyhYSII18Fh7WjU5/2OB43dBSt8s4IPnnF1Df0ji/o=";
    private final UserDao users = new UserDao();

    @Override
    protected void get(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        String path = request.getServletPath();
        // 退出操作仅允许 POST，防止通过图片/链接等 GET 请求被动登出
        if ("/logout".equals(path)) {
            response.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
            return;
        }
        if (user(request) != null) {
            redirect(request, response, admin(request) ? "/admin" : "/market");
            return;
        }
        view(request, response, path.substring(1));
    }

    @Override
    protected void post(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException, SQLException {
        String path = request.getServletPath();
        if ("/logout".equals(path)) {
            AuthFilter.logOut(request, response);
            AuthFilter.notice(request, "已退出登录。");
            redirect(request, response, "/market");
            return;
        }
        if (user(request) != null) {
            redirect(request, response, admin(request) ? "/admin" : "/market");
            return;
        }
        try {
            if ("/register".equals(path)) {
                register(request, response);
            } else {
                login(request, response);
            }
        } catch (DomainException error) {
            feedback(request, response, error);
            view(request, response, path.substring(1));
        }
    }

    /** 校验用户名、口令及账号可用状态，通过后建立认证会话并按角色跳转。 */
    private void login(HttpServletRequest request, HttpServletResponse response) throws SQLException {
        String username = Forms.username(request);
        String password = Forms.password(request);
        Map<String, Object> account = users.authRow(username);
        String hash = account == null ? DUMMY_HASH : (String) account.get("passwordHash");
        boolean valid = Passwords.matches(password, hash);
        if (account == null || !valid) {
            throw new DomainException("用户名或密码不正确。");
        }
        if (!"ACTIVE".equals(account.get("status"))) {
            throw new DomainException(403, "账号已停用，请联系管理员。");
        }
        AuthFilter.logIn(request, response, ((Number) account.get("id")).intValue());
        AuthFilter.notice(request, "登录成功。");
        redirect(request, response, "ADMIN".equals(account.get("role")) ? "/admin" : "/market");
    }

    /** 校验注册字段并保存加盐 PBKDF2 密码摘要，成功后跳转至登录页。 */
    private void register(HttpServletRequest request, HttpServletResponse response) throws SQLException {
        String username = Forms.username(request);
        String password = Forms.password(request);
        if (request.getParameter("confirmPassword") != null && !password.equals(request.getParameter("confirmPassword"))) {
            throw new DomainException("两次输入的密码不一致。");
        }
        String nickname = Forms.text(request, "nickname", "昵称", 2, 30);
        String email = Forms.email(request);
        String phone = Forms.phone(request);
        users.register(username, Passwords.hash(password), nickname, email, phone);
        AuthFilter.notice(request, "注册成功，请使用新账号登录。");
        redirect(request, response, "/login");
    }
}
