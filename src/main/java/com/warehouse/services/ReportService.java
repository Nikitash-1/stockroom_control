package com.warehouse.services;

import com.warehouse.models.ChartData;
import com.warehouse.models.Operation;
import com.warehouse.models.OperationType;
import com.warehouse.models.Product;
import com.warehouse.models.PurchaseOrder;
import com.warehouse.models.PurchaseOrderItem;
import com.warehouse.repositories.OperationRepository;
import com.warehouse.repositories.ProductRepository;
import com.warehouse.repositories.PurchaseOrderRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Сервис отчетов: товары к закупке, статистика, заказы на закупку
public class ReportService {

    private final ProductRepository productRepository = new ProductRepository();
    private final OperationRepository operationRepository = new OperationRepository();
    private final PurchaseOrderRepository purchaseOrderRepository = new PurchaseOrderRepository();

    // Список товаров с остатком ниже минимального порога
    public List<Product> getLowStockProducts() {
        List<Product> lowStock = new ArrayList<>();
        for (Product p : productRepository.findAll()) {
            if (p.getQuantity() <= p.getMinQuantity()) {
                lowStock.add(p);
            }
        }
        return lowStock;
    }

    // Статистика движения товара за период: суммарный приход/расход по дням
    public List<ChartData> getQuantityChart(int productId, LocalDate from, LocalDate to) {
        List<Operation> ops = operationRepository.findByProductAndPeriod(
                productId,
                from.atStartOfDay(),
                to.atTime(LocalTime.MAX));

        Map<LocalDate, int[]> byDay = new LinkedHashMap<>();
        for (Operation op : ops) {
            LocalDate day = op.getDate().toLocalDate();
            int[] sums = byDay.computeIfAbsent(day, d -> new int[2]);
            if (OperationType.INCOME.name().equals(op.getType())) {
                sums[0] += op.getQuantity();
            } else if (OperationType.EXPENSE.name().equals(op.getType())) {
                sums[1] += op.getQuantity();
            }
        }

        List<ChartData> chart = new ArrayList<>();
        for (Map.Entry<LocalDate, int[]> e : byDay.entrySet()) {
            int income = e.getValue()[0];
            int expense = e.getValue()[1];
            chart.add(new ChartData(e.getKey().toString() + " (+" + income + "/-" + expense + ")",
                    income - expense));
        }
        return chart;
    }

    // Формирование заказа на закупку из списка позиций
    public PurchaseOrder createPurchaseOrder(List<PurchaseOrderItem> items, int managerId) {
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("Заказ должен содержать хотя бы одну позицию");
        }
        PurchaseOrder order = new PurchaseOrder(0, LocalDateTime.now(), managerId, items);
        purchaseOrderRepository.save(order);
        return order;
    }

    public List<PurchaseOrder> findAllOrders() {
        return purchaseOrderRepository.findAll();
    }
}