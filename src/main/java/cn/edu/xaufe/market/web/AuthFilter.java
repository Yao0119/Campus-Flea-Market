package cn.edu.xaufe.market.web;

import cn.edu.xaufe.market.dao.UserDao;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.annotation.WebFilter;
import javax.servlet.http.Cookie;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.SQLException;
import java.util.Base64;
import java.util.Map;
import java.util.Set;

/**
 * 全站统一安全与访问控制过滤器。
 * 负责设置 UTF-8 编码与安全响应头、校验 Session 与 MARKET_AUTH Cookie 双重认证绑定、
 * 按角色拦截受限路径、校验全站 POST 请求的 CSRF 令牌并分发一次性闪存提示。
 */
@WebFilter("/*")
public final class AuthFilter implements Filter {
    static final String USER = "currentUser";
    static final String FLASH = "market.notice";
    private static final String USER_ID = "market.userId";
    private static final String AUTH_TOKEN = "market.authToken";
    private static final String CSRF_TOKEN = "market.csrf";
    private static final String AUTH_COOKIE = "MARKET_AUTH";
    /** 仅普通用户（USER）可访问的受限路径集合。 */
    private static final Set<String> MEMBER_PATHS = Set.of("/publish", "/me", "/orders");
    private static final SecureRandom RANDOM = new SecureRandom();
    private final UserDao users = new UserDao();

    @Override
    public void doFilter(ServletRequest servletRequest, ServletResponse servletResponse, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) servletRequest;
        HttpServletResponse response = (HttpServletResponse) servletResponse;
        String path = request.getServletPath();
        request.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader("X-Frame-Options", "SAMEORIGIN");
        // 静态资源直接放行，无需认证与会话处理
        if (path.startsWith("/assets/")) {
            chain.doFilter(request, response);
            return;
        }
        if (!"/image".equals(path)) {
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        }

        try {
            response.setHeader("Cache-Control", "no-store");
            boolean post = "POST".equals(request.getMethod());
            Map<String, Object> user = principal(request, response);
            request.setAttribute(USER, user);
            boolean memberRoute = MEMBER_PATHS.contains(path) || "/item".equals(path) && post;
            boolean adminRoute = "/admin".equals(path);
            if (user == null && (memberRoute || adminRoute || "/logout".equals(path))) {
                notice(request, "请先登录，再访问该功能。");
                redirect(request, response, "/login");
                return;
            }
            if (adminRoute && !"ADMIN".equals(user.get("role"))
                    || memberRoute && !"USER".equals(user.get("role"))) {
                fail(request, response, 403, "当前账号没有访问此功能的权限。");
                return;
            }
            if (!"/image".equals(path)) {
                HttpSession session = request.getSession();
                String csrf = (String) session.getAttribute(CSRF_TOKEN);
                if (csrf == null) {
                    csrf = token();
                    session.setAttribute(CSRF_TOKEN, csrf);
                }
                request.setAttribute("csrf", csrf);
                // 对所有页面写请求校验表单隐藏 CSRF 令牌（Multipart 解析前的校验同样适用）
                if (post && !same(csrf, request.getParameter("csrf"))) {
                    fail(request, response, 403, "页面校验已失效，请刷新后重新提交。");
                    return;
                }
                // 仅在 GET 请求消费闪存提示，防止 POST 校验失败原页返回时过早消费
                if (!post && session.getAttribute(FLASH) instanceof String flash) {
                    request.setAttribute("notice", flash);
                    session.removeAttribute(FLASH);
                }
            }
            chain.doFilter(request, response);
        } catch (SQLException error) {
            request.getServletContext().log("Failed to load authenticated user", error);
            fail(request, response, 500, "暂时无法访问数据库，请稍后重试。");
        } catch (IllegalStateException error) {
            // Tomcat 在 Multipart 请求体积超过 @MultipartConfig 阈值时抛出 IllegalStateException
            if ("/publish".equals(path) && !response.isCommitted()) {
                fail(request, response, 400, "商品图片不得超过 5 MiB。请返回表单，选择较小的图片。");
                return;
            }
            throw error;
        }
    }

    /** 登录成功后轮换 Session 防会话固定，并写入会话令牌与 HttpOnly Cookie。 */
    static void logIn(HttpServletRequest request, HttpServletResponse response, int userId) {
        HttpSession prior = request.getSession(false);
        if (prior != null) {
            prior.invalidate();
        }
        HttpSession session = request.getSession(true);
        String auth = token();
        session.setAttribute(USER_ID, userId);
        session.setAttribute(AUTH_TOKEN, auth);
        authCookie(request, response, auth, null);
    }

    /** 销毁当前会话并令浏览器立即清除认证 Cookie。 */
    static void logOut(HttpServletRequest request, HttpServletResponse response) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        authCookie(request, response, "", 0);
    }

    /** 写入跨重定向生效的一次性成功提示文案。 */
    static void notice(HttpServletRequest request, String message) {
        request.getSession().setAttribute(FLASH, message);
    }

    /** 发送 HTTP 303 See Other 重定向响应，确保 POST 后浏览器改用 GET 跳转。 */
    static void redirect(HttpServletRequest request, HttpServletResponse response, String path) {
        response.setStatus(HttpServletResponse.SC_SEE_OTHER);
        response.setHeader("Location", request.getContextPath() + path);
    }

    /** 统一设置错误状态码并转发至 error.jsp 展示提示页面。 */
    static void fail(HttpServletRequest request, HttpServletResponse response, int status, String message)
            throws ServletException, IOException {
        response.setStatus(status);
        request.setAttribute("errorStatus", status);
        request.setAttribute("error", message);
        request.getRequestDispatcher("/WEB-INF/views/error.jsp").forward(request, response);
    }

    /**
     * 核验 Session 与 MARKET_AUTH Cookie 是否双向匹配，并实时查库确认账号仍为 ACTIVE。
     * 若账号被管理员停用或 Cookie 缺失/不匹配，则自动执行登出。
     */
    private Map<String, Object> principal(HttpServletRequest request, HttpServletResponse response) throws SQLException {
        HttpSession session = request.getSession(false);
        if (session == null || !(session.getAttribute(USER_ID) instanceof Integer userId)) {
            return null;
        }
        if (request.isRequestedSessionIdFromCookie() && same((String) session.getAttribute(AUTH_TOKEN), cookie(request))) {
            Map<String, Object> user = users.find(userId);
            if (user != null && "ACTIVE".equals(user.get("status"))) {
                return user;
            }
        }
        logOut(request, response);
        return null;
    }

    private static String cookie(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies != null) {
            for (Cookie cookie : cookies) {
                if (AUTH_COOKIE.equals(cookie.getName())) {
                    return cookie.getValue();
                }
            }
        }
        return null;
    }

    /** 构造携带 HttpOnly 与 SameSite=Lax 属性的认证 Cookie 响应头。 */
    private static void authCookie(HttpServletRequest request, HttpServletResponse response, String value, Integer maxAge) {
        String path = request.getContextPath().isEmpty() ? "/" : request.getContextPath();
        String header = AUTH_COOKIE + "=" + value + "; Path=" + path + "; HttpOnly; SameSite=Lax";
        if (request.isSecure()) {
            header += "; Secure";
        }
        if (maxAge != null) {
            header += "; Max-Age=" + maxAge;
        }
        response.addHeader("Set-Cookie", header);
    }

    private static String token() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /** 恒定时间比较两个令牌字符串，防止时序比对泄露。 */
    private static boolean same(String expected, String received) {
        return expected != null && received != null
                && MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8), received.getBytes(StandardCharsets.UTF_8));
    }
}
