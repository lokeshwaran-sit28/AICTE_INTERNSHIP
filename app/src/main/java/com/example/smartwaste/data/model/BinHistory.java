package com.example.smartwaste.data.model;

import com.google.gson.annotations.SerializedName;

public class BinHistory {

    // ── GET /api/history/:binId response (legacy adapter) ────────
    // Returns flat array sorted newest-first:
    // { _id, binId, location, distance, fill, status, timestamp }
    //
    // Also compatible with new GET /history/:binId bucketed response:
    // { bucket, time, avgFill, avgDistance, count }

    @SerializedName("_id")
    private String id;

    @SerializedName("binId")
    private String binId;

    @SerializedName("location")
    private String location;

    @SerializedName("distance")
    private double distance;

    @SerializedName("fill")
    private int fill;

    // New server adds status per reading
    @SerializedName("status")
    private String status;

    // Raw timestamp (ISO string) from legacy /api/history
    @SerializedName("timestamp")
    private String timestamp;

    // Bucketed history uses "time" instead of "timestamp"
    @SerializedName("time")
    private String time;

    // Bucketed history uses avgFill / avgDistance
    @SerializedName("avgFill")
    private double avgFill;

    @SerializedName("avgDistance")
    private double avgDistance;

    @SerializedName("count")
    private int count;

    // ── Getters ──────────────────────────────────────────────────
    public String getId()          { return id; }
    public String getBinId()       { return binId; }
    public String getLocation()    { return location; }
    public double getDistance()    { return distance > 0 ? distance : avgDistance; }
    public int    getFill()        { return fill > 0 ? fill : (int) avgFill; }
    public String getStatus()      { return status; }
    public int    getCount()       { return count; }

    /** Returns whichever timestamp field the server used. */
    public String getTimestamp() {
        return (timestamp != null) ? timestamp : time;
    }
}
