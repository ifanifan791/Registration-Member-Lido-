package com.example.lidoapps.models;

import com.google.gson.annotations.SerializedName;

public class Location {
    // Digunakan untuk pendaftaran (POST /auth/register)
    private int id; 
    
    // Digunakan untuk tampilan (Multi-select list)
    private String name;

    // Konstruktor
    public Location(int id, String name) {
        this.id = id;
        this.name = name;
    }

    // Getter dan Setter
    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    // Metode ini penting untuk menampilkan nama cabang di Multi-select dialog
    @Override
    public String toString() {
        return name;
    }
}