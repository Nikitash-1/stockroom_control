package com.warehouse.models;

import java.math.BigDecimal;

public class Product {
    private int id;
    private String sku;
    private String name;
    private String unit;
    private int minQuantity;
    private int quantity;
    private BigDecimal price;

    public Product(int id, String sku, String name, String unit, int minQuantity, int quantity, BigDecimal price) {
        this.id = id;
        this.sku = sku;
        this.name = name;
        this.unit = unit;
        this.minQuantity = minQuantity;
        this.quantity = quantity;
        this.price = price;
    }

    public int getId() { return id; }
    public String getSku() { return sku; }
    public String getName() { return name; }
    public String getUnit() { return unit; }
    public int getMinQuantity() { return minQuantity; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; } // Сеттер нужен для изменения остатка
    public BigDecimal getPrice() { return price; }
}