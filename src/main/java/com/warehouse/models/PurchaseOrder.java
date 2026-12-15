package com.warehouse.models;

import java.time.LocalDateTime;
import java.util.List;

public class PurchaseOrder {
    private int id;
    private LocalDateTime createdAt;
    private int managerId;
    private List<PurchaseOrderItem> items;

    public PurchaseOrder(int id, LocalDateTime createdAt, int managerId, List<PurchaseOrderItem> items) {
        this.id = id;
        this.createdAt = createdAt;
        this.managerId = managerId;
        this.items = items;
    }

    public int getId() { return id; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public int getManagerId() { return managerId; }
    public List<PurchaseOrderItem> getItems() { return items; }
}