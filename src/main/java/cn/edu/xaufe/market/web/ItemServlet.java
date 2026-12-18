package cn.edu.xaufe.market.web;

import cn.edu.xaufe.market.dao.ProductDao;
import cn.edu.xaufe.market.util.DomainException;
import cn.edu.xaufe.market.util.Forms;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;
import java.util.Map;

/**
 * 商品详情与咨询留言控制器（/item）。
 * GET 按当前用户可见范围展示商品与留言；POST 由登录普通用户提交新留言并重定向回留言区。
 */
@WebServlet("/item")
public final class ItemServlet extends BaseServlet {
    private final ProductDao products = new ProductDao();

    @Override
    protected void get(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException, SQLException {
        load(request, response, Forms.id(request, "id"));
    }

    @Override
    protected void post(HttpServletRequest request, HttpServletResponse response) throws SQLException, ServletException, IOException {
        int id = Forms.id(request, "id");
        try {
            products.message(id, userId(request), Forms.text(request, "body", "留言", 1, 400));
        } catch (DomainException error) {
            feedback(request, response, error);
            load(request, response, id);
            return;
        }
        AuthFilter.notice(request, "留言已发送。");
        redirect(request, response, "/item?id=" + id + "#messages");
    }

    /** 加载商品详情及留言列表，校验不可见商品时返回 404。 */
    private void load(HttpServletRequest request, HttpServletResponse response, int id)
            throws SQLException, ServletException, IOException {
        Map<String, Object> item = products.find(id);
        if (!products.visible(item, userId(request), admin(request))) {
            throw new DomainException(404, "商品不存在或暂未公开。");
        }
        request.setAttribute("item", item);
        request.setAttribute("messages", products.messages(id));
        view(request, response, "item");
    }
}
