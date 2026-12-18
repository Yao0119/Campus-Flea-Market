package cn.edu.xaufe.market.web;

import cn.edu.xaufe.market.dao.TradeDao;
import cn.edu.xaufe.market.util.DomainException;
import cn.edu.xaufe.market.util.Forms;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;

/**
 * 订单管理控制器（/orders）。
 * 展示买家与卖家双视角订单列表，并调度下单（create）、接单（accept）、确认成交（complete）和取消（cancel）。
 */
@WebServlet("/orders")
public final class OrdersServlet extends BaseServlet {
    private final TradeDao trades = new TradeDao();

    @Override
    protected void get(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException, SQLException {
        int userId = userId(request);
        request.setAttribute("buyOrders", trades.purchases(userId));
        request.setAttribute("sellOrders", trades.sales(userId));
        view(request, response, "orders");
    }

    @Override
    protected void post(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException, SQLException {
        String action = Forms.value(request, "action");
        String notice;
        try {
            switch (action) {
                case "create" -> {
                    trades.create(Forms.id(request, "itemId"), userId(request));
                    notice = "已创建订单，等待卖家接单。";
                }
                case "accept", "complete", "cancel" -> {
                    trades.transition(Forms.id(request, "id"), userId(request), action);
                    notice = switch (action) {
                        case "accept" -> "已接单，请与买家沟通校内交接。";
                        case "complete" -> "已确认交接完成。";
                        default -> "订单已取消，商品已恢复在售。";
                    };
                }
                default -> throw new DomainException("未知的订单操作。");
            }
        } catch (DomainException error) {
            feedback(request, response, error);
            get(request, response);
            return;
        }
        AuthFilter.notice(request, notice);
        redirect(request, response, "/orders");
    }
}
