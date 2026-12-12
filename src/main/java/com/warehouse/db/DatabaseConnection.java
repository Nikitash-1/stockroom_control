package com.warehouse.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DatabaseConnection {
    // Файл базы данных создастся сам в корне проекта
    private static final String URL = "jdbc:sqlite:warehouse.db";

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL);
    }
}