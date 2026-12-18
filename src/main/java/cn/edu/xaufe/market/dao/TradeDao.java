package cn.edu.xaufe.market.dao;

import cn.edu.xaufe.market.util.DomainException;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

/**
 * 订单与成交记录数据访问对象。
 * 通过事务内行级锁（SELECT ... FOR UPDATE）保证商品预订、接单、确认成交与取消的状态一致性。
 */
public final class TradeDao {
    private static final String ORDER_SELECT = """
            SELECT o.id, o.product_id AS itemId, p.title AS itemTitle,
                   o.buyer_id AS buyerId, buyer.nickname AS buyerName,
                   o.seller_id AS sellerId, seller.nickname AS sellerName,
                   o.price, o.status, o.created_at AS createdAt, o.updated_at AS updatedAt
            FROM orders o JOIN products p ON p.id=o.product_id
            JOIN users buyer ON buyer.id=o.buyer_id JOIN users seller ON seller.id=o.seller_id
            """;

    /**
     * 创建购买订单并预订商品：加行锁防止并发超卖，校验非本人商品且在售、卖家正常后写入订单并将商品置为 RESERVED。
     */
    public int create(int productId, int buyerId) throws SQLException {
        return Sql.transaction(connection -> {
            Map<String, Object> product = Sql.one(connection, """
                    SELECT p.seller_id AS sellerId, p.price, p.status, u.status AS sellerStatus
                    FROM products p JOIN users u ON u.id=p.seller_id WHERE p.id=? FOR UPDATE OF p
                    """, productId);
            if (product == null) {
                throw new DomainException(404, "商品不存在。");
            }
            int sellerId = number(product, "sellerId");
            if (sellerId == buyerId) {
                throw new DomainException(403, "不能购买自己发布的商品。");
            }
            if (!"ON_SALE".equals(product.get("status")) || !"ACTIVE".equals(product.get("sellerStatus"))) {
                throw new DomainException(409, "商品已停止接受订单。");
            }
            // 下单金额直接取自数据库当前商品售价，防止客户端篡改价格
            int orderId = Sql.insert(connection,
                    "INSERT INTO orders (product_id,buyer_id,seller_id,price) VALUES (?,?,?,?)",
                    productId, buyerId, sellerId, product.get("price"));
            Sql.update(connection, "UPDATE products SET status='RESERVED' WHERE id=?", productId);
            return orderId;
        });
    }

    /**
     * 推进订单状态（accept 接单 / complete 确认成交 / cancel 取消）。
     * 按“先锁商品、再锁订单”的固定顺序加锁，避免并发操作产生竞态或死锁。
     */
    public void transition(int id, int userId, String action) throws SQLException {
        Sql.transaction(connection -> {
            Map<String, Object> target = Sql.one(connection, "SELECT product_id AS itemId FROM orders WHERE id=?", id);
            if (target == null) {
                throw new DomainException(404, "没有找到该订单。");
            }
            int productId = number(target, "itemId");
            Map<String, Object> product = Sql.one(connection, "SELECT status FROM products WHERE id=? FOR UPDATE", productId);
            Map<String, Object> order = Sql.one(connection, """
                    SELECT buyer_id AS buyerId,seller_id AS sellerId,status FROM orders WHERE id=? FOR UPDATE
                    """, id);
            boolean buyer = number(order, "buyerId") == userId;
            boolean seller = number(order, "sellerId") == userId;
            if (!buyer && !seller) {
                throw new DomainException(404, "没有找到该订单。");
            }
            String status = (String) order.get("status");
            if (!"RESERVED".equals(product.get("status"))) {
                throw new DomainException(409, "该订单已经结束，或商品状态发生变化。");
            }
            switch (action) {
                case "accept" -> {
                    require(seller && "PENDING".equals(status), "只有卖家可以接单，且订单须处于待接单状态。");
                    updateOrder(connection, id, "ACCEPTED");
                }
                case "complete" -> {
                    require(buyer && "ACCEPTED".equals(status), "只有买家可以确认完成，且卖家须已接单。");
                    updateOrder(connection, id, "COMPLETED");
                    Sql.update(connection, "UPDATE products SET status='SOLD' WHERE id=?", productId);
                    Sql.insert(connection, "INSERT INTO trade_records (order_id) VALUES (?)", id);
                }
                case "cancel" -> {
                    require("PENDING".equals(status) || "ACCEPTED".equals(status), "仅待接单或已接单的订单可以取消。");
                    updateOrder(connection, id, "CANCELLED");
                    // 订单取消后释放预留，商品重新恢复在售
                    Sql.update(connection, "UPDATE products SET status='ON_SALE' WHERE id=?", productId);
                }
                default -> throw new DomainException("未知的订单操作。");
            }
            return null;
        });
    }

    /** 查询用户作为买家发起的全部订单。 */
    public List<Map<String, Object>> purchases(int userId) throws SQLException {
        return Sql.use(connection -> Sql.list(connection, ORDER_SELECT + " WHERE o.buyer_id=? ORDER BY o.id DESC", userId));
    }

    /** 查询用户作为卖家收到的全部订单。 */
    public List<Map<String, Object>> sales(int userId) throws SQLException {
        return Sql.use(connection -> Sql.list(connection, ORDER_SELECT + " WHERE o.seller_id=? ORDER BY o.id DESC", userId));
    }

    /** 查询全站全部订单（管理员后台使用）。 */
    public List<Map<String, Object>> all() throws SQLException {
        return Sql.use(connection -> Sql.list(connection, ORDER_SELECT + " ORDER BY o.id DESC"));
    }

    /** 关联 trade_records 查询已完成的交易记录（管理员后台使用）。 */
    public List<Map<String, Object>> transactions() throws SQLException {
        return Sql.use(connection -> Sql.list(connection, ORDER_SELECT.replace(
                "o.updated_at AS updatedAt", "t.completed_at AS updatedAt, t.completed_at AS completedAt, t.id AS tradeId")
                + " JOIN trade_records t ON t.order_id=o.id ORDER BY t.id DESC"));
    }

    private static void updateOrder(Connection connection, int id, String status) throws SQLException {
        Sql.update(connection, "UPDATE orders SET status=?,updated_at=CURRENT_TIMESTAMP WHERE id=?", status, id);
    }

    /** 状态或权限前置条件不满足时抛出 409 冲突异常。 */
    private static void require(boolean condition, String reason) {
        if (!condition) {
            throw new DomainException(409, reason);
        }
    }

    private static int number(Map<String, Object> row, String key) {
        return ((Number) row.get(key)).intValue();
    }
}
