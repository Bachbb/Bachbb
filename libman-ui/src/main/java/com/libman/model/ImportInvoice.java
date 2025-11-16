package com.libman.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public class ImportInvoice {

    private final String id;
    private final Supplier supplier;
    private final LocalDateTime createdAt;
    private final List<ImportItem> items;

    public ImportInvoice(String id, Supplier supplier, List<ImportItem> items) {
        this(id, supplier, LocalDateTime.now(), items);
    }

    public ImportInvoice(String id, Supplier supplier, LocalDateTime createdAt, List<ImportItem> items) {
        this.id = Objects.requireNonNull(id, "id is required");
        this.supplier = Objects.requireNonNull(supplier, "supplier is required");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt is required");
        this.items = new ArrayList<>(Objects.requireNonNull(items, "items are required"));
    }

    public String getId() {
        return id;
    }

    public Supplier getSupplier() {
        return supplier;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public List<ImportItem> getItems() {
        return Collections.unmodifiableList(items);
    }

    public void addItem(ImportItem item) {
        items.add(Objects.requireNonNull(item));
    }

    public double getTotalAmount() {
        return items.stream().mapToDouble(ImportItem::getTotalPrice).sum();
    }
}


