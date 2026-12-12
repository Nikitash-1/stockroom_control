package com.warehouse;

import java.sql.Connection;
import java.sql.Statement;
import com.warehouse.db.DatabaseConnection;

public class App {
    public static void main(String[] args) {
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement()) {
            
            System.out.println("Подключение к БД успешно. Создаем таблицы...");

            // Создание таблиц
            stmt.execute("CREATE TABLE IF NOT EXISTS roles (id INTEGER PRIMARY KEY AUTOINCREMENT, name VARCHAR(50), permissions TEXT);");
            stmt.execute("CREATE TABLE IF NOT EXISTS users (id INTEGER PRIMARY KEY AUTOINCREMENT, login VARCHAR(50) UNIQUE, password_hash VARCHAR(255), full_name VARCHAR(100), role_id INTEGER);");
            stmt.execute("CREATE TABLE IF NOT EXISTS products (id INTEGER PRIMARY KEY AUTOINCREMENT, sku VARCHAR(50) UNIQUE, name VARCHAR(100), unit VARCHAR(20), min_quantity INTEGER, quantity INTEGER, price DECIMAL(10,2));");
            stmt.execute("CREATE TABLE IF NOT EXISTS operations (id INTEGER PRIMARY KEY AUTOINCREMENT, type VARCHAR(20), product_id INTEGER, quantity INTEGER, date TIMESTAMP, user_id INTEGER);");
            stmt.execute("CREATE TABLE IF NOT EXISTS purchase_orders (id INTEGER PRIMARY KEY AUTOINCREMENT, created_at TIMESTAMP, manager_id INTEGER);");
            stmt.execute("CREATE TABLE IF NOT EXISTS purchase_order_items (id INTEGER PRIMARY KEY AUTOINCREMENT, order_id INTEGER, product_id INTEGER, quantity INTEGER);");

            // Добавление тестовых данных (чтобы напарнику было что выводить)
            stmt.execute("INSERT OR IGNORE INTO roles (id, name, permissions) VALUES (1, 'Администратор', 'ALL'), (2, 'Кладовщик', 'INCOME,EXPENSE'), (3, 'Менеджер', 'REPORT');");
            stmt.execute("INSERT OR IGNORE INTO users (id, login, password_hash, full_name, role_id) VALUES (1, 'admin', 'hash', 'Иванов', 1), (2, 'kladovshik', 'hash', 'Петров', 2), (3, 'manager', 'hash', 'Сидорова', 3);");
            stmt.execute("INSERT OR IGNORE INTO products (id, sku, name, unit, min_quantity, quantity, price) VALUES (1, 'SKU-001', 'Гвоздь', 'шт', 100, 50, 2.50), (2, 'SKU-002', 'Молоток', 'шт', 5, 10, 450.00);");

            System.out.println("Успех! Таблицы созданы, тестовые данные добавлены.");
            System.out.println("Файл базы: warehouse.db (лежит в корне проекта)");

        } catch (Exception e) {
            System.out.println("Ошибка: " + e.getMessage());
            e.printStackTrace();
        }
    }
}