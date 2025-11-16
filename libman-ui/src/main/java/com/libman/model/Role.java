package com.libman.model;

public enum Role {
    ADMIN("Quản trị viên"),
    READER("Bạn đọc");

    private final String displayName;

    Role(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}


