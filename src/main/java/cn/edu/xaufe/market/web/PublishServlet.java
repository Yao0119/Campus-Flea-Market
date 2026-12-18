package cn.edu.xaufe.market.web;

import cn.edu.xaufe.market.dao.ProductDao;
import cn.edu.xaufe.market.util.DomainException;
import cn.edu.xaufe.market.util.Forms;

import javax.servlet.ServletException;
import javax.servlet.annotation.MultipartConfig;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.Part;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 商品发布与编辑控制器（/publish）。
 * 支持 multipart/form-data 图片上传（上限 5 MiB），通过文件头魔数校验 JPG/PNG/WebP 后保存待审。
 */
@WebServlet("/publish")
@MultipartConfig(fileSizeThreshold = 262_144, maxFileSize = 5_242_880L, maxRequestSize = 5_308_416L)
public final class PublishServlet extends BaseServlet {
    private static final long MAX_IMAGE_SIZE = 5_242_880L;
    private static final List<String> FORM_FIELDS = List.of("title", "categoryId", "originalPrice", "price",
            "productionDate", "condition", "description");
    private final ProductDao products = new ProductDao();

    @Override
    protected void get(HttpServletRequest request, HttpServletResponse response)
            throws SQLException, ServletException, IOException {
        int id = productId(request);
        render(request, response, editable(request, id));
    }

    @Override
    protected void post(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException, SQLException {
        int id = productId(request);
        Map<String, Object> item = editable(request, id);
        // 暂存本次表单输入，校验失败返回原页时优先回填用户输入
        Map<String, String> form = new LinkedHashMap<>();
        for (String field : FORM_FIELDS) {
            form.put(field, Forms.value(request, field));
        }
        request.setAttribute("form", form);
        try {
            String action = Forms.value(request, "action");
            if (!action.isBlank() && !"save".equals(action)) {
                throw new DomainException("未知的发布操作。");
            }
            BigDecimal original = Forms.money(request, "originalPrice", "原价", false);
            BigDecimal price = Forms.money(request, "price", "售价", false);
            if (price.compareTo(original) > 0) {
                throw new DomainException("售价不能高于原价。");
            }
            ProductDao.ItemInput input = new ProductDao.ItemInput(
                    Forms.text(request, "title", "商品标题", 2, 80), Forms.id(request, "categoryId"), original, price,
                    Forms.productionDate(request), Forms.condition(request, false),
                    Forms.text(request, "description", "物品简介", 4, 600), readImage(request));
            products.save(id, userId(request), input);
        } catch (DomainException error) {
            feedback(request, response, error);
            render(request, response, item);
            return;
        }
        AuthFilter.notice(request, id == 0 ? "商品已提交，请等待管理员审核。" : "商品已更新并重新提交审核。");
        redirect(request, response, "/me");
    }

    /** 准备分类选项与当前日期上限并转发至 publish.jsp。 */
    private void render(HttpServletRequest request, HttpServletResponse response, Map<String, Object> item)
            throws SQLException, ServletException, IOException {
        request.setAttribute("item", item);
        request.setAttribute("categories", products.categories());
        request.setAttribute("today", LocalDate.now(ZoneId.of("Asia/Shanghai")).toString());
        view(request, response, "publish");
    }

    /** 编辑模式下查询商品并核验发布者归属及可编辑状态；新增返回 null。 */
    private Map<String, Object> editable(HttpServletRequest request, int id) throws SQLException {
        if (id == 0) {
            return null;
        }
        Map<String, Object> item = products.find(id);
        if (item == null || ((Number) item.get("sellerId")).intValue() != userId(request)) {
            throw new DomainException(404, "没有找到可管理的商品。");
        }
        if (!Boolean.TRUE.equals(item.get("canEdit"))) {
            throw new DomainException(409, "该商品当前不能编辑。");
        }
        return item;
    }

    private static int productId(HttpServletRequest request) {
        return Forms.value(request, "id").isBlank() ? 0 : Forms.id(request, "id");
    }

    /**
     * 读取上传图片并通过文件头（及 JPEG 尾标）魔数识别真实格式，防止伪造扩展名或 Content-Type。
     */
    private static ProductDao.Image readImage(HttpServletRequest request) throws IOException, ServletException {
        Part part = request.getPart("image");
        if (part == null || part.getSize() == 0) {
            return null;
        }
        if (part.getSize() > MAX_IMAGE_SIZE) {
            throw new DomainException("商品图片不得超过 5 MiB。");
        }
        byte[] bytes;
        try (InputStream input = part.getInputStream()) {
            bytes = input.readAllBytes();
        }
        String type;
        if (matches(bytes, 0, 0xff, 0xd8, 0xff)
                && matches(bytes, bytes.length - 2, 0xff, 0xd9)) {
            type = "image/jpeg";
        } else if (matches(bytes, 0, 0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a)
                && matches(bytes, 12, 'I', 'H', 'D', 'R')) {
            type = "image/png";
        } else if (matches(bytes, 0, 'R', 'I', 'F', 'F') && matches(bytes, 8, 'W', 'E', 'B', 'P')
                && matches(bytes, 12, 'V', 'P', '8')) {
            type = "image/webp";
        } else {
            throw new DomainException("图片文件格式有误，请选择 JPG、PNG 或 WebP 图片。");
        }
        return new ProductDao.Image(bytes, type);
    }

    /** 按无符号字节比对文件魔数签名。 */
    private static boolean matches(byte[] bytes, int offset, int... signature) {
        if (offset < 0 || bytes.length < offset + signature.length) {
            return false;
        }
        for (int index = 0; index < signature.length; index++) {
            if (Byte.toUnsignedInt(bytes[offset + index]) != signature[index]) {
                return false;
            }
        }
        return true;
    }
}
