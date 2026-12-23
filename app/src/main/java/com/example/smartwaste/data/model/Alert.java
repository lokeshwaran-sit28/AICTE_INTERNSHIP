package com.example.smartwaste.data.model;

import com.google.gson.annotations.SerializedName;

public class Alert {
    @SerializedName("id")
    private String id;

    @SerializedName("binId")
    private String binId;
    
    @SerializedName("location")
    private String location;
    
    @SerializedName("fill")
    private int fill; // Percentage
    
    @SerializedName("timestamp")
    private String timestamp;

    @SerializedName("escalationLevel")
    private int escalationLevel = 0;

    @SerializedName("currentRole")
    private String currentRole;

    public Alert(String id, String binId, String location, int fill, String timestamp) {
        this.id = id;
        this.binId = binId;
        this.location = location;
        this.fill = fill;
        this.timestamp = timestamp;
    }

    public Alert(String binId, String location, int fill, String timestamp) {
        this.binId = binId;
        this.location = location;
        this.fill = fill;
        this.timestamp = timestamp;
    }

    public Alert(String binId, String location, int fill, String timestamp, int escalationLevel, String currentRole) {
        this.binId = binId;
        this.location = location;
        this.fill = fill;
        this.timestamp = timestamp;
        this.escalationLevel = escalationLevel;
        this.currentRole = currentRole;
    }

    public int getEscalationLevel() {
        return escalationLevel;
    }

    public void setEscalationLevel(int escalationLevel) {
        this.escalationLevel = escalationLevel;
    }

    public String getCurrentRole() {
        return currentRole != null && !currentRole.isEmpty() ? currentRole : "Sanitation Worker";
    }

    public void setCurrentRole(String currentRole) {
        this.currentRole = currentRole;
    }

    public String getBinId() {
        return binId;
    }

    public void setBinId(String binId) {
        this.binId = binId;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public int getFill() {
        return fill;
    }

    public void setFill(int fill) {
        this.fill = fill;
    }

    public String getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(String timestamp) {
        this.timestamp = timestamp;
    }

    // Dynamic Getters for UI Compatibility
    public String getId() {
        if (id != null && !id.isEmpty()) {
            return id;
        }
        // Generate a pseudo alert id based on bin ID and timestamp hash
        return "A-" + binId + "-" + (timestamp != null ? timestamp.hashCode() % 1000 : "000");
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getMessage() {
        return "Bin " + binId + " at " + location + " has exceeded alert threshold (" + fill + "%).";
    }

    public String getPriority() {
        return fill >= 95 ? "CRITICAL" : "WARNING";
    }

    public String getAssignedWorker() {
        // Deterministically assign worker based on bin ID to keep simulation clean
        if (binId != null) {
            int code = binId.hashCode() % 3;
            if (code == 0) return "Ramesh Kumar";
            if (code == 1) return "Priya Sharma";
        }
        return "Suresh Kumar";
    }

    public String getStatus() {
        // All alerts in MERN alertLog are active issues that occurred
        return fill >= 80 ? "ACTIVE" : "RESOLVED";
    }
}
