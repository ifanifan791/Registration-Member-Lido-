package com.example.lidoapps.models;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public class RegisterRequest {
    // Parameter Register sesuai spesifikasi
    private String name;
    @SerializedName("id_type")
    private String idType;
    @SerializedName("id_number")
    private String idNumber;
    @SerializedName("address_date") // Tempat Lahir
    private String addressDate; 
    @SerializedName("birth_date")
    private String birthDate;
    private String phone;
    @SerializedName("address_text")
    private String addressText;
    private Double latitude;
    private Double longitude;
    @SerializedName("lido_locations")
    private List<Integer> lidoLocations; // Array ID
    @SerializedName("is_active")
    private Boolean isActive;

    @SerializedName("id_photo_url") // Pastikan menggunakan SerializedName jika menggunakan Retrofit
    private final String idPhotoUrl;

    public RegisterRequest(String name, String idType, String idNumber, String addressDate, String birthDate, String phone, String addressText, Double latitude, Double longitude, List<Integer> lidoLocations, Boolean isActive, String idPhotoUrl) {
        this.name = name;
        this.idType = idType;
        this.idNumber = idNumber;
        this.addressDate = addressDate;
        this.birthDate = birthDate;
        this.phone = phone;
        this.addressText = addressText;
        this.latitude = latitude;
        this.longitude = longitude;
        this.lidoLocations = lidoLocations;
        this.isActive = isActive;
        this.idPhotoUrl = idPhotoUrl;
    }
}