package com.warehouse.repositories;

import com.warehouse.db.DatabaseConnection;
import com.warehouse.models.Operation;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class OperationRepository {

    public void save(Operation op) {
        String sql = "INSERT INTO operations (type, product_id, quantity, date, user_id) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, op.getType());
            pstmt.setInt(2, op.getProductId());
            pstmt.setInt(3, op.getQuantity());
            pstmt.setString(4, LocalDateTime.now().toString());
            pstmt.setInt(5, op.getUserId());
            pstmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public List<Operation> findAll() {
        List<Operation> ops = new ArrayList<>();
        String sql = "SELECT * FROM operations ORDER BY id DESC LIMIT 50";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {
            while (rs.next()) {
                ops.add(mapRow(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return ops;
    }

    public List<Operation> findByProductAndPeriod(int productId, LocalDateTime from, LocalDateTime to) {
        List<Operation> ops = new ArrayList<>();
        String sql = "SELECT * FROM operations WHERE product_id = ? AND date BETWEEN ? AND ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setInt(1, productId);
            pstmt.setString(2, from.toString());
            pstmt.setString(3, to.toString());
            
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                ops.add(mapRow(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return ops;
    }

    private Operation mapRow(ResultSet rs) throws SQLException {
        return new Operation(
            rs.getInt("id"),
            rs.getString("type"),
            rs.getInt("product_id"),
            rs.getInt("quantity"),
            LocalDateTime.parse(rs.getString("date")),
            rs.getInt("user_id")
        );
    }
}