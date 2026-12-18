package com.warehouse;

import com.warehouse.db.DatabaseConnection;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.Statement;

// Базовый класс для тестов: поднимает изолированную SQLite-базу
// в временной папке, чтобы тесты не трогали рабочую warehouse.db
public abstract class BaseRepositoryTest {

    @TempDir
    static Path tempDir;

    @BeforeEach
    void initTestDatabase() throws Exception {
        String url = "jdbc:sqlite:" + tempDir.resolve("test.db").toAbsolutePath();
        System.setProperty("warehouse.db.url", url);

        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement()) {
            // Каждый тест получает чистую схему
            stmt.execute("DROP TABLE IF EXISTS purchase_order_items;");
            stmt.execute("DROP TABLE IF EXISTS purchase_orders;");
            stmt.execute("DROP TABLE IF EXISTS operations;");
            stmt.execute("DROP TABLE IF EXISTS products;");
            stmt.execute("DROP TABLE IF EXISTS users;");
            stmt.execute("DROP TABLE IF EXISTS roles;");

            stmt.execute("CREATE TABLE IF NOT EXISTS roles (id INTEGER PRIMARY KEY AUTOINCREMENT, name VARCHAR(50), permissions TEXT);");
            stmt.execute("CREATE TABLE IF NOT EXISTS users (id INTEGER PRIMARY KEY AUTOINCREMENT, login VARCHAR(50) UNIQUE, password_hash VARCHAR(255), full_name VARCHAR(100), role_id INTEGER);");
            stmt.execute("CREATE TABLE IF NOT EXISTS products (id INTEGER PRIMARY KEY AUTOINCREMENT, sku VARCHAR(50) UNIQUE, name VARCHAR(100), unit VARCHAR(20), min_quantity INTEGER, quantity INTEGER, price DECIMAL(10,2));");
            stmt.execute("CREATE TABLE IF NOT EXISTS operations (id INTEGER PRIMARY KEY AUTOINCREMENT, type VARCHAR(20), product_id INTEGER, quantity INTEGER, date TIMESTAMP, user_id INTEGER);");
            stmt.execute("CREATE TABLE IF NOT EXISTS purchase_orders (id INTEGER PRIMARY KEY AUTOINCREMENT, created_at TIMESTAMP, manager_id INTEGER);");
            stmt.execute("CREATE TABLE IF NOT EXISTS purchase_order_items (id INTEGER PRIMARY KEY AUTOINCREMENT, order_id INTEGER, product_id INTEGER, quantity INTEGER);");
        }
    }
}