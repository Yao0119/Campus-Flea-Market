package cn.edu.xaufe.market.web;

import cn.edu.xaufe.market.dao.ProductDao;
import cn.edu.xaufe.market.util.Forms;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;

/**
 * 商品实物图片输出控制器（/image）。
 * 依据商品可见范围校验访问权限，并从数据库输出对应的图片二进制流与 MIME 类型。
 */
@WebServlet("/image")
public final class ImageServlet extends BaseServlet {
    private final ProductDao products = new ProductDao();

    @Override
    protected void get(HttpServletRequest request, HttpServletResponse response) throws IOException, SQLException {
        ProductDao.Image image = products.photo(Forms.id(request, "id"), userId(request), admin(request));
        if (image == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        response.setContentType(image.type());
        response.setContentLength(image.bytes().length);
        response.getOutputStream().write(image.bytes());
    }
}
