package com.libman.model;

import java.util.Objects;

public class User {

    private final int id;
    private final String username;
    private final Role role;

    public User(int id, String username, Role role) {
        this.id = id;
        this.username = Objects.requireNonNull(username, "username is required");
        this.role = Objects.requireNonNull(role, "role is required");
    }

    public int getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public Role getRole() {
        return role;
    }

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }
}


