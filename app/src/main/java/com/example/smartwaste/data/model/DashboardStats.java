package com.example.smartwaste.data.model;

import com.google.gson.annotations.SerializedName;

public class DashboardStats {
    @SerializedName("totalBins")
    private int totalBins;
    
    @SerializedName("fullBins")
    private int fullBins; // >80%
    
    @SerializedName("overflowBins")
    private int overflowBins; // >=100% or extreme
    
    @SerializedName("avgFillLevel")
    private int avgFillLevel;
    
    @SerializedName("activeAlerts")
    private int activeAlerts;

    public DashboardStats(int totalBins, int fullBins, int overflowBins, int avgFillLevel, int activeAlerts) {
        this.totalBins = totalBins;
        this.fullBins = fullBins;
        this.overflowBins = overflowBins;
        this.avgFillLevel = avgFillLevel;
        this.activeAlerts = activeAlerts;
    }

    public int getTotalBins() {
        return totalBins;
    }

    public int getFullBins() {
        return fullBins;
    }

    public int getOverflowBins() {
        return overflowBins;
    }

    public int getAvgFillLevel() {
        return avgFillLevel;
    }

    public int getActiveAlerts() {
        return activeAlerts;
    }
}
