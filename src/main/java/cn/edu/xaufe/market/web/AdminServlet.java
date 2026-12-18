package cn.edu.xaufe.market.web;

import cn.edu.xaufe.market.dao.ProductDao;
import cn.edu.xaufe.market.dao.TradeDao;
import cn.edu.xaufe.market.dao.UserDao;
import cn.edu.xaufe.market.util.DomainException;
import cn.edu.xaufe.market.util.Forms;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;
import java.util.Set;

/**
 * 管理员后台控制器（/admin）。
 * 提供商品审核（通过/退回/违规下架）、普通用户启停、全站订单查询及交易记录查看功能。
 */
@WebServlet("/admin")
public final class AdminServlet extends BaseServlet {
    private static final Set<String> TABS = Set.of("items", "users", "orders", "transactions");
    private final ProductDao products = new ProductDao();
    private final UserDao users = new UserDao();
    private final TradeDao trades = new TradeDao();

    @Override
    protected void get(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException, SQLException {
        String tab = Forms.value(request, "tab");
        request.setAttribute("tab", TABS.contains(tab) ? tab : "items");
        request.setAttribute("items", products.all());
        request.setAttribute("users", users.all());
        request.setAttribute("orders", trades.all());
        request.setAttribute("transactions", trades.transactions());
        view(request, response, "admin");
    }

    @Override
    protected void post(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException, SQLException {
        String action = Forms.value(request, "action");
        String section;
        String notice;
        try {
            int id = Forms.id(request, "id");
            switch (action) {
                case "approve", "reject", "remove" -> {
                    // 退回与违规下架必须填写原因，审核通过则清空历史备注
                    String note = "approve".equals(action) ? "" : Forms.text(request, "reason", "原因", 2, 200);
                    products.review(id, action, note);
                    section = "items";
                    notice = switch (action) {
                        case "approve" -> "商品审核通过，已公开展示。";
                        case "reject" -> "商品审核未通过，原因已反馈给发布者。";
                        default -> "违规商品已下架，原因已反馈给发布者。";
                    };
                }
                case "enable", "disable" -> {
                    boolean enable = "enable".equals(action);
                    users.setStatus(id, enable ? "ACTIVE" : "DISABLED");
                    section = "users";
                    notice = enable ? "账号已恢复使用。" : "账号已停用。";
                }
                default -> throw new DomainException("未知的管理操作。");
            }
        } catch (DomainException error) {
            feedback(request, response, error);
            get(request, response);
            return;
        }
        AuthFilter.notice(request, notice);
        redirect(request, response, "/admin?tab=" + section);
    }
}
