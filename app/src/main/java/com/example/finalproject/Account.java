package com.example.finalproject;

public class Account {
    public final long id;
    public final String username, displayName;

    public Account(long id, String username, String displayName) {
        this.id = id;
        this.username = username;
        this.displayName = displayName;
    }
}
