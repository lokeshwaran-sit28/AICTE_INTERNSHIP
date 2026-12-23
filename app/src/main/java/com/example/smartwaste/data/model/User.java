package com.example.smartwaste.data.model;

import com.google.gson.annotations.SerializedName;

public class User {
    @SerializedName("email")
    private String email;
    
    @SerializedName("name")
    private String name;
    
    @SerializedName("role")
    private String role;
    
    @SerializedName("zone")
    private String zone;

    public User(String email, String name, String role, String zone) {
        this.email = email;
        this.name = name;
        this.role = role;
        this.zone = zone;
    }

    public String getEmail() {
        return email;
    }

    public String getName() {
        return name;
    }

    public String getRole() {
        return role;
    }

    public String getZone() {
        return zone;
    }
}
