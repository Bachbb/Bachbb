package com.libman.model;

import java.util.Objects;

public class Supplier {

    private final String id;
    private String name;
    private String taxCode;
    private String phone;
    private String email;
    private String address;

    public Supplier(String id, String name) {
        this(id, name, "", "", "", "");
    }

    public Supplier(String id,
                    String name,
                    String taxCode,
                    String phone,
                    String email,
                    String address) {
        this.id = Objects.requireNonNull(id, "id is required");
        this.name = Objects.requireNonNull(name, "name is required");
        this.taxCode = taxCode;
        this.phone = phone;
        this.email = email;
        this.address = address;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getTaxCode() {
        return taxCode;
    }

    public void setTaxCode(String taxCode) {
        this.taxCode = taxCode;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    @Override
    public String toString() {
        return name;
    }
}



