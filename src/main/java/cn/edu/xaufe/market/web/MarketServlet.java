package cn.edu.xaufe.market.web;

import cn.edu.xaufe.market.dao.ProductDao;
import cn.edu.xaufe.market.util.DomainException;
import cn.edu.xaufe.market.util.Forms;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

/**
 * 集市主页（/market）控制器。
 * 接收并校验关键词、分类、新旧程度、价格区间与排序参数，查询在售商品并转发 market.jsp 渲染。
 */
@WebServlet("/market")
public final class MarketServlet extends BaseServlet {
    private final ProductDao products = new ProductDao();

    @Override
    protected void get(HttpServletRequest request, HttpServletResponse response) throws SQLException, ServletException, IOException {
        request.setAttribute("categories", products.categories());
        try {
            String keyword = Forms.text(request, "q", "搜索关键词", 0, 80);
            Integer category = Forms.value(request, "category").isEmpty() ? null : Forms.id(request, "category");
            String condition = Forms.condition(request, true);
            BigDecimal min = Forms.money(request, "minPrice", "最低价", true);
            BigDecimal max = Forms.money(request, "maxPrice", "最高价", true);
            if (min != null && max != null && min.compareTo(max) > 0) {
                throw new DomainException("最低价不能高于最高价。");
            }
            request.setAttribute("items", products.market(keyword, category, condition, min, max, Forms.value(request, "sort")));
        } catch (DomainException error) {
            feedback(request, response, error);
            request.setAttribute("items", List.of());
        }
        view(request, response, "market");
    }
}
