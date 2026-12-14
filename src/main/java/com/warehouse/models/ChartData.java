package com.warehouse.models;

// DTO для передачи данных графика от сервиса к интерфейсу
public class ChartData {
    private String label;
    private int value;

    public ChartData(String label, int value) {
        this.label = label;
        this.value = value;
    }

    public String getLabel() { return label; }
    public int getValue() { return value; }
}