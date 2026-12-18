package cn.edu.xaufe.market.dao;

import cn.edu.xaufe.market.util.DomainException;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 商品与留言数据访问对象。
 * 负责分类查询、集市多条件检索、商品发布/编辑/撤下/删除、管理员审核/下架、图片读取及咨询留言。
 */
public final class ProductDao {
    /** 公开可见的商品状态集合（在售、已预订、已售出）。 */
    private static final Set<String> PUBLIC_STATES = Set.of("ON_SALE", "RESERVED", "SOLD");
    /** 卖家允许编辑的商品状态（已预订与已售出不可修改）。 */
    private static final Set<String> EDITABLE = Set.of("PENDING", "ON_SALE", "REJECTED", "OFF_SHELF");
    /** 卖家可主动撤下的状态。 */
    private static final Set<String> WITHDRAWABLE = Set.of("PENDING", "ON_SALE");
    /** 允许物理删除的状态（仍须结合无历史订单校验）。 */
    private static final Set<String> DELETABLE = Set.of("PENDING", "REJECTED", "OFF_SHELF");

    // 列表和详情查询仅判断 image_data IS NOT NULL，避免批量传输图片二进制大字段
    private static final String PRODUCT_SELECT = """
            SELECT p.id, p.seller_id AS sellerId, u.nickname AS sellerName, u.status AS sellerStatus,
                   p.title, p.category_id AS categoryId, c.name AS categoryName, p.original_price AS originalPrice,
                   p.price, p.production_date AS productionDate, p.item_condition AS `condition`, p.description,
                   p.status, p.review_note AS reviewNote, p.image_data IS NOT NULL AS hasImage,
                   NOT EXISTS(SELECT 1 FROM orders o WHERE o.product_id = p.id) AS noOrders,
                   p.created_at AS createdAt, p.updated_at AS updatedAt
            FROM products p JOIN categories c ON c.id=p.category_id JOIN users u ON u.id=p.seller_id
            """;

    /** 商品发布或编辑表单封装载体。 */
    public record ItemInput(String title, int categoryId, BigDecimal originalPrice, BigDecimal price,
                            LocalDate productionDate, String condition, String description, Image image) {}

    /** 图片字节内容与校验后的 MIME 类型。 */
    public record Image(byte[] bytes, String type) {}

    /** 按排序权重点查询全部分类。 */
    public List<Map<String, Object>> categories() throws SQLException {
        return Sql.use(connection -> Sql.list(connection, "SELECT id, name FROM categories ORDER BY sort_order, id"));
    }

    /**
     * 按关键词、分类、新旧程度、价格区间与排序方式检索在售且卖家启用的商品列表。
     */
    public List<Map<String, Object>> market(String keyword, Integer categoryId, String condition,
                                             BigDecimal minPrice, BigDecimal maxPrice, String sort) throws SQLException {
        StringBuilder query = new StringBuilder(PRODUCT_SELECT + " WHERE p.status='ON_SALE' AND u.status='ACTIVE'");
        List<Object> parameters = new ArrayList<>();
        if (!keyword.isBlank()) {
            // 使用 LOCATE 进行子串匹配，避免用户输入中的 %/_ 被 LIKE 当作通配符
            query.append(" AND (LOCATE(?,p.title)>0 OR LOCATE(?,p.description)>0)");
            parameters.add(keyword);
            parameters.add(keyword);
        }
        if (categoryId != null) {
            query.append(" AND p.category_id=?");
            parameters.add(categoryId);
        }
        if (!condition.isBlank()) {
            query.append(" AND p.item_condition=?");
            parameters.add(condition);
        }
        if (minPrice != null) {
            query.append(" AND p.price>=?");
            parameters.add(minPrice);
        }
        if (maxPrice != null) {
            query.append(" AND p.price<=?");
            parameters.add(maxPrice);
        }
        query.append(switch (sort) {
            case "price_asc" -> " ORDER BY p.price ASC, p.id DESC";
            case "price_desc" -> " ORDER BY p.price DESC, p.id DESC";
            default -> " ORDER BY p.created_at DESC, p.id DESC";
        });
        return Sql.use(connection -> decorate(Sql.list(connection, query.toString(), parameters.toArray())));
    }

    /** 按编号查询单件商品详情。 */
    public Map<String, Object> find(int id) throws SQLException {
        return Sql.use(connection -> decorate(Sql.one(connection, PRODUCT_SELECT + " WHERE p.id=?", id)));
    }

    /** 查询指定卖家名下的全部商品（用于个人中心“我的发布”）。 */
    public List<Map<String, Object>> bySeller(int userId) throws SQLException {
        return Sql.use(connection -> decorate(Sql.list(connection,
                PRODUCT_SELECT + " WHERE p.seller_id=? ORDER BY p.created_at DESC, p.id DESC", userId)));
    }

    /** 查询全站商品列表（待审核优先置顶，用于管理员后台审核）。 */
    public List<Map<String, Object>> all() throws SQLException {
        return Sql.use(connection -> decorate(Sql.list(connection,
                PRODUCT_SELECT + " ORDER BY (p.status='PENDING') DESC, p.created_at DESC, p.id DESC")));
    }

    /**
     * 判断当前访问者是否有权查看商品或读取其图片：管理员、发布者本人或处于公开状态且卖家正常。
     */
    public boolean visible(Map<String, Object> item, int viewerId, boolean admin) {
        return item != null && (admin || number(item, "sellerId") == viewerId
                || PUBLIC_STATES.contains(item.get("status")) && "ACTIVE".equals(item.get("sellerStatus")));
    }

    /** 按可见性规则读取商品图片字节流与媒体类型，不可见或无图时返回 null。 */
    public Image photo(int id, int viewerId, boolean admin) throws SQLException {
        return Sql.use(connection -> {
            Map<String, Object> row = Sql.one(connection, """
                    SELECT p.seller_id AS sellerId, u.status AS sellerStatus, p.status,
                           p.image_data AS bytes, p.image_type AS type
                    FROM products p JOIN users u ON u.id=p.seller_id WHERE p.id=?
                    """, id);
            if (!visible(row, viewerId, admin) || row.get("bytes") == null || row.get("type") == null) {
                return null;
            }
            return new Image((byte[]) row.get("bytes"), (String) row.get("type"));
        });
    }

    /**
     * 新增或保存编辑后的商品。
     * 编辑场景下未上传新图时通过 COALESCE 保留原图，且保存后状态重置为 PENDING 重新送审。
     */
    public int save(int id, int userId, ItemInput item) throws SQLException {
        return Sql.transaction(connection -> {
            if (Sql.one(connection, "SELECT id FROM categories WHERE id=?", item.categoryId()) == null) {
                throw new DomainException("请选择有效的商品分类。");
            }
            if (id == 0) {
                if (item.image() == null) {
                    throw new DomainException("请上传商品图片。");
                }
                return Sql.insert(connection, """
                        INSERT INTO products (seller_id,category_id,title,original_price,price,production_date,
                                              item_condition,description,image_data,image_type)
                        VALUES (?,?,?,?,?,?,?,?,?,?)
                        """, userId, item.categoryId(), item.title(), item.originalPrice(), item.price(),
                        item.productionDate(), item.condition(), item.description(), item.image().bytes(), item.image().type());
            }
            Map<String, Object> locked = ownedForUpdate(connection, id, userId);
            if (!EDITABLE.contains(locked.get("status"))) {
                throw new DomainException(409, "该商品当前不能编辑。");
            }
            if (item.image() == null && !truth(locked.get("hasImage"))) {
                throw new DomainException("请上传商品图片。");
            }
            Sql.update(connection, """
                    UPDATE products
                    SET category_id=?,title=?,original_price=?,price=?,production_date=?,item_condition=?,description=?,
                        image_data=COALESCE(?,image_data),image_type=COALESCE(?,image_type),
                        status='PENDING',review_note=''
                    WHERE id=?
                    """, item.categoryId(), item.title(), item.originalPrice(), item.price(), item.productionDate(),
                    item.condition(), item.description(),
                    item.image() == null ? null : item.image().bytes(), item.image() == null ? null : item.image().type(), id);
            return id;
        });
    }

    /** 发布者主动撤下待审核或在售商品，将其置为 OFF_SHELF。 */
    public void withdraw(int id, int userId) throws SQLException {
        Sql.transaction(connection -> {
            Map<String, Object> item = ownedForUpdate(connection, id, userId);
            if (!WITHDRAWABLE.contains(item.get("status"))) {
                throw new DomainException(409, "该商品当前不能撤下。");
            }
            Sql.update(connection, "UPDATE products SET status='OFF_SHELF', review_note=? WHERE id=?", "发布者主动撤下", id);
            return null;
        });
    }

    /** 删除本人名下无历史订单且处于可删状态的商品。 */
    public void delete(int id, int userId) throws SQLException {
        Sql.transaction(connection -> {
            Map<String, Object> item = ownedForUpdate(connection, id, userId);
            if (!DELETABLE.contains(item.get("status"))) {
                throw new DomainException(409, "请先撤下商品再删除。");
            }
            if (Sql.one(connection, "SELECT id FROM orders WHERE product_id=? LIMIT 1", id) != null) {
                throw new DomainException(409, "有订单记录的商品需要保留。");
            }
            Sql.update(connection, "DELETE FROM products WHERE id=?", id);
            return null;
        });
    }

    /** 管理员执行商品审核（approve/reject）或违规下架（remove）。 */
    public void review(int id, String action, String note) throws SQLException {
        if ("remove".equals(action)) {
            removeViolating(id, note);
            return;
        }
        String nextStatus = switch (action) {
            case "approve" -> "ON_SALE";
            case "reject" -> "REJECTED";
            default -> throw new DomainException("未知的审核操作。");
        };
        int changed = Sql.use(connection -> Sql.update(connection,
                "UPDATE products SET status=?,review_note=? WHERE id=? AND status='PENDING'", nextStatus, note, id));
        if (changed != 1) {
            throw new DomainException(409, "商品状态有变化，请刷新后重试。");
        }
    }

    /**
     * 管理员违规下架在售或已预订商品；若商品已预订，在同一事务中联动取消未完成订单。
     */
    private void removeViolating(int id, String note) throws SQLException {
        Sql.transaction(connection -> {
            Map<String, Object> product = Sql.one(connection, "SELECT status FROM products WHERE id=? FOR UPDATE", id);
            if (product == null || !Set.of("ON_SALE", "RESERVED").contains(product.get("status"))) {
                throw new DomainException(409, "商品状态有变化，请刷新后重试。");
            }
            if ("RESERVED".equals(product.get("status"))) {
                Sql.update(connection, """
                        UPDATE orders SET status='CANCELLED',updated_at=CURRENT_TIMESTAMP
                        WHERE product_id=? AND status IN ('PENDING','ACCEPTED')
                        """, id);
            }
            Sql.update(connection, "UPDATE products SET status='OFF_SHELF',review_note=? WHERE id=?", note, id);
            return null;
        });
    }

    /** 查询指定商品下的咨询留言列表（按留言编号升序）。 */
    public List<Map<String, Object>> messages(int productId) throws SQLException {
        return Sql.use(connection -> Sql.list(connection, """
                SELECT m.id, m.author_id AS authorId, u.nickname AS authorName, m.body, m.created_at AS createdAt
                FROM messages m JOIN users u ON u.id=m.author_id WHERE m.product_id=? ORDER BY m.id
                """, productId));
    }

    /** 事务内锁定商品行并校验在售与卖家启用状态后写入留言。 */
    public void message(int productId, int userId, String body) throws SQLException {
        Sql.transaction(connection -> {
            Map<String, Object> item = Sql.one(connection, """
                    SELECT p.status, u.status AS sellerStatus
                    FROM products p JOIN users u ON u.id=p.seller_id WHERE p.id=? FOR UPDATE OF p
                    """, productId);
            if (item == null || !"ON_SALE".equals(item.get("status")) || !"ACTIVE".equals(item.get("sellerStatus"))) {
                throw new DomainException(409, "当前商品无法接受留言。");
            }
            Sql.update(connection, "INSERT INTO messages (product_id,author_id,body) VALUES (?,?,?)", productId, userId, body);
            return null;
        });
    }

    /** 加行锁查询商品并校验其归属于当前卖家。 */
    private static Map<String, Object> ownedForUpdate(Connection connection, int id, int userId) throws SQLException {
        Map<String, Object> item = Sql.one(connection,
                "SELECT seller_id AS sellerId, status, image_data IS NOT NULL AS hasImage FROM products WHERE id=? FOR UPDATE", id);
        if (item == null || number(item, "sellerId") != userId) {
            throw new DomainException(404, "没有找到可管理的商品。");
        }
        return item;
    }

    /** 为视图层补充布尔操作标志位（hasImage、canEdit、canWithdraw、canDelete）。 */
    private static Map<String, Object> decorate(Map<String, Object> item) {
        if (item != null) {
            item.put("hasImage", truth(item.get("hasImage")));
            item.put("canEdit", EDITABLE.contains(item.get("status")));
            item.put("canWithdraw", WITHDRAWABLE.contains(item.get("status")));
            item.put("canDelete", DELETABLE.contains(item.get("status")) && truth(item.remove("noOrders")));
        }
        return item;
    }

    private static List<Map<String, Object>> decorate(List<Map<String, Object>> items) {
        items.forEach(ProductDao::decorate);
        return items;
    }

    private static int number(Map<String, Object> row, String key) {
        return ((Number) row.get(key)).intValue();
    }

    /** 兼容 JDBC 返回 Boolean 或数字（0/1）两种布尔表达式类型。 */
    private static boolean truth(Object value) {
        return Boolean.TRUE.equals(value) || value instanceof Number number && number.intValue() != 0;
    }
}
