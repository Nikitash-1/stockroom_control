package com.warehouse.services;

import com.warehouse.BaseRepositoryTest;
import com.warehouse.models.ChartData;
import com.warehouse.models.PurchaseOrder;
import com.warehouse.models.PurchaseOrderItem;
import com.warehouse.repositories.OperationRepository;
import com.warehouse.repositories.ProductRepository;
import com.warehouse.repositories.PurchaseOrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.sql.Connection;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class ReportServiceTest extends BaseRepositoryTest {

    private final ReportService service = new ReportService();

    @BeforeEach
    void setup() throws Exception {
        inject("productRepository", new ProductRepository());
        inject("operationRepository", new OperationRepository());
        inject("purchaseOrderRepository", new PurchaseOrderRepository());

        try (Connection conn = com.warehouse.db.DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement()) {
            // Товар ниже минимума и товар в норме
            stmt.execute("INSERT INTO products (id, sku, name, unit, min_quantity, quantity, price) VALUES "
                    + "(1, 'SKU-001', 'Гвоздь', 'шт', 100, 50, 2.50), "
                    + "(2, 'SKU-002', 'Молоток', 'шт', 5, 10, 450.00);");
            // Операции сегодня: приход 100 и расход 30 по товару 1
            stmt.execute("INSERT INTO operations (type, product_id, quantity, date, user_id) VALUES "
                    + "('INCOME', 1, 100, '" + LocalDate.now() + "T10:00:00', 1), "
                    + "('EXPENSE', 1, 30, '" + LocalDate.now() + "T15:00:00', 1);");
        }
    }

    @Test
    void lowStockShouldReturnOnlyDeficitProducts() {
        List<com.warehouse.models.Product> low = service.getLowStockProducts();
        assertEquals(1, low.size());
        assertEquals("Гвоздь", low.get(0).getName());
    }

    @Test
    void chartShouldSumIncomeAndExpensePerDay() {
        List<ChartData> chart = service.getQuantityChart(1, LocalDate.now(), LocalDate.now());
        assertEquals(1, chart.size());
        // +100 приход, -30 расход => значение 70
        assertEquals(70, chart.get(0).getValue());
        assertTrue(chart.get(0).getLabel().contains("100"));
    }

    @Test
    void chartShouldBeEmptyForPeriodWithoutOperations() {
        LocalDate yesterday = LocalDate.now().minusDays(1);
        assertTrue(service.getQuantityChart(1, yesterday, yesterday).isEmpty());
    }

    @Test
    void createPurchaseOrderShouldSaveOrderWithItems() {
        PurchaseOrder order = service.createPurchaseOrder(
                List.of(new PurchaseOrderItem(0, 1, 100), new PurchaseOrderItem(0, 2, 5)), 1);
        assertNotNull(order);

        List<PurchaseOrder> orders = service.findAllOrders();
        assertEquals(1, orders.size());
        assertEquals(1, orders.get(0).getManagerId());
        assertEquals(2, orders.get(0).getItems().size());
    }

    @Test
    void createPurchaseOrderShouldRejectEmptyItems() {
        assertThrows(IllegalArgumentException.class, () -> service.createPurchaseOrder(List.of(), 1));
    }

    private void inject(String fieldName, Object value) throws Exception {
        Field field = service.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(service, value);
    }
}