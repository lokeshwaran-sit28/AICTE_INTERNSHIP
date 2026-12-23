package com.example.smartwaste.data.remote;

import com.example.smartwaste.data.model.Alert;
import com.example.smartwaste.data.model.Bin;
import com.example.smartwaste.data.model.BinHistory;
import com.example.smartwaste.data.model.User;

import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.http.Field;
import retrofit2.http.FormUrlEncoded;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface ApiService {

    // ── Login (local bypass — server has no auth) ─────────────────
    @FormUrlEncoded
    @POST("login")
    Call<User> login(
        @Field("email") String email,
        @Field("password") String password
    );

    // ── GET /api/bins (legacy adapter) ────────────────────────────
    // Returns: { "BIN_01": { binId, location, distance, fill, status, timestamp }, ... }
    @GET("api/bins")
    Call<Map<String, Bin>> getBins();

    // ── GET /api/alerts ───────────────────────────────────────────
    // Returns: [ { binId, location, fill, timestamp }, ... ]
    @GET("api/alerts")
    Call<List<Alert>> getAlerts();

    // ── GET /api/history/:binId (legacy adapter) ──────────────────
    // Returns flat array sorted newest-first:
    // [ { _id, binId, location, distance, fill, status, timestamp } ]
    @GET("api/history/{binId}")
    Call<List<BinHistory>> getBinHistory(
        @Path("binId") String binId,
        @Query("limit") int limit       // e.g. 100
    );

    // ── GET /stats/:binId (new endpoint) ──────────────────────────
    // Returns: { binId, currentFill, currentStatus, fillRatePerHour,
    //            hoursUntilFull, statusPercent, readingsInWindow }
    @GET("stats/{binId}")
    Call<Map<String, Object>> getBinStats(
        @Path("binId") String binId,
        @Query("hours") int hours       // e.g. 24
    );

    @FormUrlEncoded
    @POST("update")
    Call<okhttp3.ResponseBody> updateBinStatus(
        @Field("binId") String binId,
        @Field("location") String location,
        @Field("distance") double distance,
        @Field("fill") int fill
    );
}
