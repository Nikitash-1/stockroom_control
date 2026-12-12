package com.warehouse.models;

public class User {
    private int id;
    private String login;
    private String passwordHash;
    private String fullName;
    private int roleId;

    public User(int id, String login, String passwordHash, String fullName, int roleId) {
        this.id = id;
        this.login = login;
        this.passwordHash = passwordHash;
        this.fullName = fullName;
        this.roleId = roleId;
    }

    public int getId() { return id; }
    public String getLogin() { return login; }
    public String getPasswordHash() { return passwordHash; }
    public String getFullName() { return fullName; }
    public int getRoleId() { return roleId; }
}