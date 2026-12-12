package com.warehouse.models;

import java.time.LocalDateTime;

public class Operation {
    private int id;
    private String type; 
    private int productId;
    private int quantity;
    private LocalDateTime date;
    private int userId;

    public Operation(int id, String type, int productId, int quantity, LocalDateTime date, int userId) {
        this.id = id;
        this.type = type;
        this.productId = productId;
        this.quantity = quantity;
        this.date = date;
        this.userId = userId;
    }

    public int getId() { return id; }
    public String getType() { return type; }
    public int getProductId() { return productId; }
    public int getQuantity() { return quantity; }
    public LocalDateTime getDate() { return date; }
    public int getUserId() { return userId; }
}