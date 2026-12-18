package com.warehouse.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DatabaseConnection {
    // Файл базы данных создастся сам в корне проекта.
    // Для тестов можно переопределить через -Dwarehouse.db.url=jdbc:sqlite:test.db
    private static final String DEFAULT_URL = "jdbc:sqlite:warehouse.db";

    public static Connection getConnection() throws SQLException {
        String url = System.getProperty("warehouse.db.url", DEFAULT_URL);
        return DriverManager.getConnection(url);
    }
}