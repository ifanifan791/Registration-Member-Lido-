package com.example.lidoapps.models;

import com.google.gson.annotations.SerializedName;

public class LoginResponse {
    private String status;
    private String token;
    private String message;
    
    @SerializedName("user_status")
    private String userStatus; // Kunci logika status

    public String getStatus() {
        return status;
    }

    public String getToken() {
        return token;
    }

    public String getMessage() {
        return message;
    }

    public String getUserStatus() {
        return userStatus;
    }
}