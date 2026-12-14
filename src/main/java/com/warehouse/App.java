package com.warehouse;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.Statement;
import com.warehouse.db.DatabaseConnection;
import com.warehouse.services.AuthService;
import com.warehouse.web.WebServer;

public class App {
    public static void main(String[] args) throws Exception {
        initDatabase();
        new WebServer().start();

        // Приложение — это веб-сервер: он работает, пока открыта консоль.
        // Браузер открывается автоматически, но можно и вручную: http://localhost:8080
        System.out.println();
        System.out.println("==================================================");
        System.out.println("  Приложение работает. Не закрывайте это окно!");
        System.out.println("  Откройте в браузере: http://localhost:8080");
        System.out.println("  Вход: admin/admin, kladovshik/kladovshik, manager/manager");
        System.out.println("  Остановка: Ctrl+C");
        System.out.println("==================================================");
        System.out.println();
        System.out.flush();
        openBrowser("http://localhost:8080");
    }

    private static void openBrowser(String url) {
        try {
            if (java.awt.Desktop.isDesktopSupported()
                    && java.awt.Desktop.getDesktop().isSupported(java.awt.Desktop.Action.BROWSE)) {
                java.awt.Desktop.getDesktop().browse(java.net.URI.create(url));
            }
        } catch (Exception ignored) {
            // Если браузер открыть не удалось — просто откроем вручную
        }
    }


    // Создание таблиц БД и тестовых данных при первом запуске
    private static void initDatabase() throws Exception {
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement()) {

            System.out.println("Подключение к БД успешно. Создаем таблицы...");

            stmt.execute("CREATE TABLE IF NOT EXISTS roles (id INTEGER PRIMARY KEY AUTOINCREMENT, name VARCHAR(50), permissions TEXT);");
            stmt.execute("CREATE TABLE IF NOT EXISTS users (id INTEGER PRIMARY KEY AUTOINCREMENT, login VARCHAR(50) UNIQUE, password_hash VARCHAR(255), full_name VARCHAR(100), role_id INTEGER);");
            stmt.execute("CREATE TABLE IF NOT EXISTS products (id INTEGER PRIMARY KEY AUTOINCREMENT, sku VARCHAR(50) UNIQUE, name VARCHAR(100), unit VARCHAR(20), min_quantity INTEGER, quantity INTEGER, price DECIMAL(10,2));");
            stmt.execute("CREATE TABLE IF NOT EXISTS operations (id INTEGER PRIMARY KEY AUTOINCREMENT, type VARCHAR(20), product_id INTEGER, quantity INTEGER, date TIMESTAMP, user_id INTEGER);");
            stmt.execute("CREATE TABLE IF NOT EXISTS purchase_orders (id INTEGER PRIMARY KEY AUTOINCREMENT, created_at TIMESTAMP, manager_id INTEGER);");
            stmt.execute("CREATE TABLE IF NOT EXISTS purchase_order_items (id INTEGER PRIMARY KEY AUTOINCREMENT, order_id INTEGER, product_id INTEGER, quantity INTEGER);");

            stmt.execute("INSERT OR IGNORE INTO roles (id, name, permissions) VALUES (1, 'Администратор', 'ALL'), (2, 'Кладовщик', 'INCOME,EXPENSE'), (3, 'Менеджер', 'REPORT,ORDER');");

            // Пароли хранятся в виде SHA-256 хеша
            insertUser(stmt, 1, "admin", "admin", "Иванов И.И.", 1);
            insertUser(stmt, 2, "kladovshik", "kladovshik", "Петров П.П.", 2);
            insertUser(stmt, 3, "manager", "manager", "Сидорова С.С.", 3);

            stmt.execute("INSERT OR IGNORE INTO products (id, sku, name, unit, min_quantity, quantity, price) VALUES (1, 'SKU-001', 'Гвоздь 50мм', 'шт', 100, 50, 2.50), (2, 'SKU-002', 'Молоток', 'шт', 5, 10, 450.00), (3, 'SKU-003', 'Шурупы 4x40', 'уп', 20, 15, 180.00), (4, 'SKU-004', 'Изолента', 'шт', 10, 40, 60.00);");

            seedDemoHistory(conn);

            System.out.println("Успех! Таблицы созданы, тестовые данные добавлены.");
            System.out.println("Пользователи: admin/admin, kladovshik/kladovshik, manager/manager");

        } catch (Exception e) {
            System.out.println("Ошибка: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // Демонстрационная история операций за последние 7 дней (только существующие товары).
    // Запускается один раз: если операций уже достаточно, ничего не меняет.
    private static void seedDemoHistory(Connection conn) throws Exception {
        try (Statement st = conn.createStatement();
             var rs = st.executeQuery("SELECT COUNT(*) FROM operations")) {
            if (rs.next() && rs.getInt(1) >= 20) {
                return;
            }
        }

        try (Statement st = conn.createStatement()) {
            st.execute("DELETE FROM operations");
            st.execute("DELETE FROM purchase_order_items");
            st.execute("DELETE FROM purchase_orders");
            // Возвращаем исходные остатки перед применением истории
            st.execute("UPDATE products SET quantity = CASE id "
                    + "WHEN 1 THEN 50 WHEN 2 THEN 10 WHEN 3 THEN 15 WHEN 4 THEN 40 ELSE quantity END");
        }

        // {дней назад, тип, productId, количество}
        Object[][] history = {
                {6, "INCOME",  1, 150}, {6, "EXPENSE", 2, 2},
                {5, "INCOME",  3, 30},  {5, "EXPENSE", 4, 10},
                {4, "EXPENSE", 1, 120}, {4, "INCOME",  2, 5},
                {3, "INCOME",  4, 20},  {3, "EXPENSE", 3, 25},
                {2, "EXPENSE", 1, 60},  {2, "INCOME",  2, 10},
                {1, "EXPENSE", 3, 15},  {1, "EXPENSE", 4, 25},
                {0, "INCOME",  1, 80},  {0, "EXPENSE", 2, 8},
        };

        String insertOp = "INSERT INTO operations (type, product_id, quantity, date, user_id) VALUES (?, ?, ?, ?, ?)";
        String updateQty = "UPDATE products SET quantity = quantity + ? WHERE id = ?";

        try (PreparedStatement op = conn.prepareStatement(insertOp);
             PreparedStatement qty = conn.prepareStatement(updateQty)) {
            int hour = 9;
            for (Object[] row : history) {
                int daysAgo = (int) row[0];
                String type = (String) row[1];
                int productId = (int) row[2];
                int quantity = (int) row[3];
                int delta = "INCOME".equals(type) ? quantity : -quantity;

                java.time.LocalDateTime date = java.time.LocalDateTime.now()
                        .minusDays(daysAgo).withHour(hour).withMinute(15).withSecond(0).withNano(0);
                hour = hour == 9 ? 15 : 9; // чередуем время операций

                op.setString(1, type);
                op.setInt(2, productId);
                op.setInt(3, quantity);
                op.setString(4, date.toString());
                op.setInt(5, 2); // кладовщик
                op.executeUpdate();

                qty.setInt(1, delta);
                qty.setInt(2, productId);
                qty.executeUpdate();
            }
        }

        // Пара демонстрационных заказов на закупку
        try (PreparedStatement order = conn.prepareStatement(
                "INSERT INTO purchase_orders (created_at, manager_id) VALUES (?, ?)",
                Statement.RETURN_GENERATED_KEYS);
             PreparedStatement item = conn.prepareStatement(
                     "INSERT INTO purchase_order_items (order_id, product_id, quantity) VALUES (?, ?, ?)")) {

            createOrder(order, item, 4, 3, new int[][]{{1, 100}, {3, 30}});
            createOrder(order, item, 0, 3, new int[][]{{3, 20}});
        }

        System.out.println("Демо-история за 7 дней добавлена.");
    }

    private static void createOrder(PreparedStatement order, PreparedStatement item,
                                    int daysAgo, int managerId, int[][] items) throws Exception {
        java.time.LocalDateTime date = java.time.LocalDateTime.now().minusDays(daysAgo);
        order.setString(1, date.toString());
        order.setInt(2, managerId);
        order.executeUpdate();

        int orderId;
        try (var keys = order.getGeneratedKeys()) {
            keys.next();
            orderId = keys.getInt(1);
        }
        for (int[] row : items) {
            item.setInt(1, orderId);
            item.setInt(2, row[0]);
            item.setInt(3, row[1]);
            item.executeUpdate();
        }
    }

    private static void insertUser(Statement stmt, int id, String login, String password,
                                   String fullName, int roleId) throws Exception {
        // ON CONFLICT: обновляем пароль/данные, если пользователь уже был создан ранее
        String sql = "INSERT INTO users (id, login, password_hash, full_name, role_id) VALUES (?, ?, ?, ?, ?) "
                + "ON CONFLICT(login) DO UPDATE SET password_hash=excluded.password_hash, "
                + "full_name=excluded.full_name, role_id=excluded.role_id";
        try (PreparedStatement pstmt = stmt.getConnection().prepareStatement(sql)) {
            pstmt.setInt(1, id);
            pstmt.setString(2, login);
            pstmt.setString(3, AuthService.hash(password));
            pstmt.setString(4, fullName);
            pstmt.setInt(5, roleId);
            pstmt.executeUpdate();
        }
    }
}