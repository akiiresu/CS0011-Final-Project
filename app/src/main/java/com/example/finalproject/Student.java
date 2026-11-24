package com.example.finalproject;

public class Student {
    // for context: 0 = not marked, 1 = present, 2 = late, 3 = absent
    public final long id;
    public final String name;
    public int status;

    public Student(long id, String name, int status) {
        this.id = id;
        this.name = name;
        this.status = status;
    }
}