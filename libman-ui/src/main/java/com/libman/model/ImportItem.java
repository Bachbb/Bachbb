package com.libman.model;

import java.util.Objects;

public class ImportItem {

    private final Document document;
    private int quantity;
    private double unitPrice;

    public ImportItem(Document document, int quantity, double unitPrice) {
        this.document = Objects.requireNonNull(document, "document is required");
        this.quantity = quantity;
        this.unitPrice = unitPrice;
    }

    public Document getDocument() {
        return document;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public double getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(double unitPrice) {
        this.unitPrice = unitPrice;
    }

    public double getTotalPrice() {
        return unitPrice * quantity;
    }
}



