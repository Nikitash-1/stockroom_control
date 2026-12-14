package com.warehouse.repositories;

import com.warehouse.db.DatabaseConnection;
import com.warehouse.models.Role;
import com.warehouse.models.User;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class UserRepository {
    public User findByLogin(String login) {
        String sql = "SELECT * FROM users WHERE login = ?";
        return findUser(sql, login);
    }

    public User findById(int id) {
        String sql = "SELECT * FROM users WHERE id = ?";
        return findUser(sql, id);
    }

    public Role findRoleById(int id) {
        String sql = "SELECT * FROM roles WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, id);
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                return new Role(rs.getInt("id"), rs.getString("name"), rs.getString("permissions"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    private User findUser(String sql, Object param) {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setObject(1, param);
            ResultSet rs = pstmt.executeQuery();
            
            if (rs.next()) {
                return new User(
                    rs.getInt("id"),
                    rs.getString("login"),
                    rs.getString("password_hash"),
                    rs.getString("full_name"),
                    rs.getInt("role_id")
                );
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }
}