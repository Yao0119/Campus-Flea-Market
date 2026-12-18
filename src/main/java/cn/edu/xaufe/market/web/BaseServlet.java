package cn.edu.xaufe.market.web;

import cn.edu.xaufe.market.util.DomainException;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;
import java.util.Map;

/**
 * 业务 Servlet 抽象基类。
 * 统一封装 GET/POST 请求分发、领域异常与数据库异常兜底处理，以及视图转发、重定向和当前用户信息读取。
 */
abstract class BaseServlet extends HttpServlet {
    @Override
    protected final void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        run(request, response, false);
    }

    @Override
    protected final void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        run(request, response, true);
    }

    /** 统一调度请求并拦截异常，避免未处理异常直接暴露堆栈信息。 */
    private void run(HttpServletRequest request, HttpServletResponse response, boolean write) throws ServletException, IOException {
        try {
            if (write) {
                post(request, response);
            } else {
                get(request, response);
            }
        } catch (DomainException error) {
            AuthFilter.fail(request, response, error.getStatus(), error.getMessage());
        } catch (SQLException error) {
            getServletContext().log("Database operation failed: " + request.getServletPath(), error);
            AuthFilter.fail(request, response, 500, "数据库暂时不可用，请稍后重试。");
        }
    }

    /** 子类按需覆写以处理 GET 请求，默认返回 405。 */
    protected void get(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException, SQLException {
        response.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
    }

    /** 子类按需覆写以处理 POST 请求，默认返回 405。 */
    protected void post(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException, SQLException {
        response.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
    }

    /** 转发至 WEB-INF/views 下受保护的 JSP 视图。 */
    protected static void view(HttpServletRequest request, HttpServletResponse response, String name)
            throws ServletException, IOException {
        request.getRequestDispatcher("/WEB-INF/views/" + name + ".jsp").forward(request, response);
    }

    /** 以 303 See Other 重定向至应用内目标路径（PRG 模式）。 */
    protected static void redirect(HttpServletRequest request, HttpServletResponse response, String path) {
        AuthFilter.redirect(request, response, path);
    }

    /** 在表单校验失败原页回显时设置错误文案与对应 HTTP 状态码。 */
    protected static void feedback(HttpServletRequest request, HttpServletResponse response, DomainException error) {
        request.setAttribute("error", error.getMessage());
        response.setStatus(error.getStatus());
    }

    /** 获取过滤器注入的当前登录用户信息 Map，未登录返回 null。 */
    @SuppressWarnings("unchecked")
    protected static Map<String, Object> user(HttpServletRequest request) {
        return (Map<String, Object>) request.getAttribute(AuthFilter.USER);
    }

    /** 获取当前登录用户编号，未登录返回 0。 */
    protected static int userId(HttpServletRequest request) {
        Map<String, Object> user = user(request);
        return user == null ? 0 : ((Number) user.get("id")).intValue();
    }

    /** 判断当前登录用户是否为管理员角色。 */
    protected static boolean admin(HttpServletRequest request) {
        Map<String, Object> user = user(request);
        return user != null && "ADMIN".equals(user.get("role"));
    }
}
