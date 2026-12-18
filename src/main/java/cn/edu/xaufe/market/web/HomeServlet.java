package cn.edu.xaufe.market.web;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * 应用根路径（""）入口控制器，将首页默认引导至商品集市页面。
 */
@WebServlet("")
public final class HomeServlet extends BaseServlet {
    @Override
    protected void get(HttpServletRequest request, HttpServletResponse response) {
        redirect(request, response, "/market");
    }
}
