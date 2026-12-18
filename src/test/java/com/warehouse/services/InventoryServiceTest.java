package com.warehouse.services;

import com.warehouse.BaseRepositoryTest;
import com.warehouse.models.User;
import com.warehouse.repositories.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.sql.Connection;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.*;

public class InventoryServiceTest extends BaseRepositoryTest {

    private final InventoryService service = new InventoryService();

    @BeforeEach
    void injectRepositories() throws Exception {
        inject(service, "productRepository", new ProductRepository());
    }

    @BeforeEach
    void seedData() throws Exception {
        try (Connection conn = com.warehouse.db.DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute("INSERT INTO users (id, login, password_hash, full_name, role_id) "
                    + "VALUES (1, 'admin', '" + AuthService.hash("admin") + "', 'Иванов', 1);");
            stmt.execute("INSERT INTO products (id, sku, name, unit, min_quantity, quantity, price) "
                    + "VALUES (1, 'SKU-001', 'Гвоздь', 'шт', 10, 100, 2.50);");
        }
    }

    @Test
    void registerIncomeShouldIncreaseQuantity() {
        service.registerIncome(1, 50, 1);
        assertEquals(150, new ProductRepository().findById(1).getQuantity());
    }

    @Test
    void registerExpenseShouldDecreaseQuantity() {
        service.registerExpense(1, 30, 1);
        assertEquals(70, new ProductRepository().findById(1).getQuantity());
    }

    @Test
    void registerExpenseShouldFailWhenNotEnoughStock() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> service.registerExpense(1, 1000, 1));
        assertTrue(e.getMessage().contains("Недостаточно товара"));
        // Остаток не должен измениться
        assertEquals(100, new ProductRepository().findById(1).getQuantity());
    }

    @Test
    void shouldRejectNonPositiveQuantity() {
        assertThrows(IllegalArgumentException.class, () -> service.registerIncome(1, 0, 1));
        assertThrows(IllegalArgumentException.class, () -> service.registerExpense(1, -5, 1));
    }

    @Test
    void shouldFailOnUnknownProduct() {
        assertThrows(IllegalArgumentException.class, () -> service.registerIncome(999, 1, 1));
    }

    @Test
    void adjustStockShouldSetExactQuantity() {
        service.adjustStock(1, 42, 1);
        assertEquals(42, new ProductRepository().findById(1).getQuantity());
    }

    @Test
    void adjustStockShouldRejectNegative() {
        assertThrows(IllegalArgumentException.class, () -> service.adjustStock(1, -1, 1));
    }

    @Test
    void loginShouldWorkWithHashedPassword() {
        User user = new AuthService().login("admin", "admin");
        assertNotNull(user);
        assertEquals(1, user.getId());
    }

    @Test
    void loginShouldFailWithWrongPassword() {
        assertNull(new AuthService().login("admin", "wrong"));
        assertNull(new AuthService().login("nosuchuser", "admin"));
    }

    private static void inject(Object target, String fieldName, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }
}