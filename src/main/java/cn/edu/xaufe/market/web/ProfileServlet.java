package cn.edu.xaufe.market.web;

import cn.edu.xaufe.market.dao.ProductDao;
import cn.edu.xaufe.market.dao.UserDao;
import cn.edu.xaufe.market.util.DomainException;
import cn.edu.xaufe.market.util.Forms;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;

/**
 * 个人中心控制器（/me）。
 * 展示“我的发布”商品列表，并处理个人资料修改、商品主动下架及无订单商品删除。
 */
@WebServlet("/me")
public final class ProfileServlet extends BaseServlet {
    private final UserDao users = new UserDao();
    private final ProductDao products = new ProductDao();

    @Override
    protected void get(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException, SQLException {
        request.setAttribute("myItems", products.bySeller(userId(request)));
        view(request, response, "me");
    }

    @Override
    protected void post(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException, SQLException {
        int id = userId(request);
        String feedback;
        try {
            String action = Forms.value(request, "action");
            switch (action) {
                case "", "profile" -> {
                    users.updateProfile(id, Forms.text(request, "nickname", "昵称", 2, 30),
                            Forms.email(request), Forms.phone(request));
                    feedback = "个人资料已更新。";
                }
                case "withdraw" -> {
                    products.withdraw(Forms.id(request, "id"), id);
                    feedback = "商品已撤下。";
                }
                case "delete" -> {
                    products.delete(Forms.id(request, "id"), id);
                    feedback = "商品已删除。";
                }
                default -> throw new DomainException("未知的个人中心操作。");
            }
        } catch (DomainException error) {
            feedback(request, response, error);
            get(request, response);
            return;
        }
        AuthFilter.notice(request, feedback);
        redirect(request, response, "/me");
    }
}
