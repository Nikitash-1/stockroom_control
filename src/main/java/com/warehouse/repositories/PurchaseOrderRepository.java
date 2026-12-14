package com.warehouse.repositories;

import com.warehouse.db.DatabaseConnection;
import com.warehouse.models.PurchaseOrder;
import com.warehouse.models.PurchaseOrderItem;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class PurchaseOrderRepository {

    public List<PurchaseOrder> findAll() {
        List<PurchaseOrder> orders = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection()) {
            Map<Integer, List<PurchaseOrderItem>> itemsByOrder = new java.util.HashMap<>();
            try (PreparedStatement pstmt = conn.prepareStatement(
                    "SELECT * FROM purchase_order_items ORDER BY id");
                 ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    int orderId = rs.getInt("order_id");
                    itemsByOrder.computeIfAbsent(orderId, k -> new ArrayList<>())
                            .add(new PurchaseOrderItem(rs.getInt("id"),
                                    rs.getInt("product_id"), rs.getInt("quantity")));
                }
            }
            try (PreparedStatement pstmt = conn.prepareStatement(
                    "SELECT * FROM purchase_orders ORDER BY id");
                 ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    int orderId = rs.getInt("id");
                    orders.add(new PurchaseOrder(
                            orderId,
                            LocalDateTime.parse(rs.getString("created_at")),
                            rs.getInt("manager_id"),
                            itemsByOrder.getOrDefault(orderId, new ArrayList<>())));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return orders;
    }

    public void save(PurchaseOrder order) {
        String sqlOrder = "INSERT INTO purchase_orders (created_at, manager_id) VALUES (?, ?)";
        String sqlItem = "INSERT INTO purchase_order_items (order_id, product_id, quantity) VALUES (?, ?, ?)";
        
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false); // Транзакция
            
            try (PreparedStatement pstmtOrder = conn.prepareStatement(sqlOrder, Statement.RETURN_GENERATED_KEYS)) {
                pstmtOrder.setString(1, LocalDateTime.now().toString());
                pstmtOrder.setInt(2, order.getManagerId());
                pstmtOrder.executeUpdate();
                
                ResultSet rs = pstmtOrder.getGeneratedKeys();
                int orderId = 0;
                if (rs.next()) {
                    orderId = rs.getInt(1);
                }
                
                try (PreparedStatement pstmtItem = conn.prepareStatement(sqlItem)) {
                    for (PurchaseOrderItem item : order.getItems()) {
                        pstmtItem.setInt(1, orderId);
                        pstmtItem.setInt(2, item.getProductId());
                        pstmtItem.setInt(3, item.getQuantity());
                        pstmtItem.addBatch();
                    }
                    pstmtItem.executeBatch();
                }
                
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}