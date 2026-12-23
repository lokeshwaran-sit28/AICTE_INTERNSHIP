package com.example.smartwaste.data.model;

import com.google.gson.annotations.SerializedName;

public class Bin {

    // ── Fields from GET /api/bins (legacy adapter) ───────────────
    // Returns object map: { "BIN_01": { ...fields }, ... }
    // Each bin doc comes from the Reading model:
    // { binId, location, distance, fill, status, timestamp, _id }

    @SerializedName("binId")
    private String binId;

    @SerializedName("location")
    private String location;

    @SerializedName("fill")
    private int fill;           // 0–100 %

    @SerializedName("distance")
    private double distance;    // 0–400 cm

    // New server derives status server-side: EMPTY / MEDIUM / FULL
    @SerializedName("status")
    private String serverStatus;

    // New server uses ISO timestamp field (not lastUpdated string)
    @SerializedName("timestamp")
    private String timestamp;

    // Also keep lastUpdated for old-server compatibility
    @SerializedName("lastUpdated")
    private String lastUpdated;

    // ── GPS assigned locally by binId ────────────────────────────
    private double latitude;
    private double longitude;

    // ── Full constructor (mock / fallback) ───────────────────────
    public Bin(String binId, String location, int fill, double distance,
               double latitude, double longitude, String lastUpdated) {
        this.binId       = binId;
        this.location    = location;
        this.fill        = fill;
        this.distance    = distance;
        this.latitude    = latitude;
        this.longitude   = longitude;
        this.lastUpdated = lastUpdated;
    }

    public Bin() {}

    // ── Getters / Setters ────────────────────────────────────────
    public String getBinId()              { return binId != null ? binId : ""; }
    public void   setBinId(String v)      { this.binId = v; }

    public String getLocation()           { return location != null ? location : binId; }
    public void   setLocation(String v)   { this.location = v; }

    public int    getFill()               { return fill; }
    public void   setFill(int v)          { this.fill = v; }

    public double getDistance()           { return distance; }
    public void   setDistance(double v)   { this.distance = v; }

    public double getLatitude()           { return latitude; }
    public void   setLatitude(double v)   { this.latitude = v; }

    public double getLongitude()          { return longitude; }
    public void   setLongitude(double v)  { this.longitude = v; }

    /** Returns a human-readable last-updated string. */
    public String getLastUpdated() {
        if (lastUpdated != null && !lastUpdated.isEmpty()) return lastUpdated;
        if (timestamp   != null && timestamp.length() >= 16) {
            // ISO 8601 → "HH:MM" display
            try { return timestamp.substring(11, 16); } catch (Exception ignored) {}
        }
        return "--";
    }
    public void setLastUpdated(String v) { this.lastUpdated = v; }

    /**
     * Status — prefer server-side value (EMPTY/MEDIUM/FULL),
     * fall back to client-derived thresholds for old server.
     */
    public String getStatus() {
        if (serverStatus != null && !serverStatus.isEmpty()) {
            // Map new server values → app display values
            switch (serverStatus.toUpperCase()) {
                case "FULL":   return fill >= 95 ? "OVERFLOW" : "FULL";
                case "MEDIUM": return "WARNING";
                case "EMPTY":  return "NORMAL";
            }
        }
        // Client-side fallback (old server / no status field)
        if (fill >= 95) return "OVERFLOW";
        if (fill >= 80) return "FULL";
        if (fill >= 50) return "WARNING";
        return "NORMAL";
    }
}
