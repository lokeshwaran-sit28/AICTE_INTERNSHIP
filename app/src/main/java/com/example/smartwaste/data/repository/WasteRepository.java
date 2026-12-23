package com.example.smartwaste.data.repository;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;
import android.os.Handler;
import android.os.Looper;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.smartwaste.data.model.Alert;
import com.example.smartwaste.data.model.Bin;
import com.example.smartwaste.data.model.DashboardStats;
import com.example.smartwaste.data.remote.ApiClient;
import com.example.smartwaste.data.remote.ApiService;
import com.example.smartwaste.data.remote.SocketIOManager;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import org.json.JSONArray;
import org.json.JSONObject;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

// ═══════════════════════════════════════════════════════════════
//  WasteRepository — Single source of truth for the Android app
//  Aligns with BinSense MERN backend (src/app.js):
//    GET  /api/bins    → Map<String, Bin>
//    GET  /api/alerts  → List<Alert>
//    WS   bin-update   → Map<String, Bin>  (Socket.IO)
//    WS   alert-history→ List<Alert>       (Socket.IO)
// ═══════════════════════════════════════════════════════════════

public class WasteRepository implements SocketIOManager.SocketIOListener {
    private static final String TAG = "WasteRepository";
    private static WasteRepository instance;
    private final SharedPreferences prefs;
    private final Gson gson = new Gson();

    // ── LiveData streams observed by ViewModels ──────────────────
    private final MutableLiveData<List<Bin>>          binsLiveData  = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<List<Alert>>        alertsLiveData= new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<DashboardStats>     statsLiveData = new MutableLiveData<>(new DashboardStats(0,0,0,0,0));
    private final MutableLiveData<Boolean>            loadingLiveData = new MutableLiveData<>(false);
    private final MutableLiveData<String>             errorLiveData   = new MutableLiveData<>(null);

    // ── Local cache (last fetched from server) ───────────────────
    private final List<Bin>   cachedBins   = new ArrayList<>();
    private final List<Alert> cachedAlerts = new ArrayList<>();

    // ── GPS coordinate map for Nandambakkam village bins ─────────
    // The MERN Bin model stores coordinates in location.coordinates.lat/lng
    // but the /api/bins legacy endpoint only returns location name (string).
    // We assign GPS here by binId for map display.
    private final Map<String, double[]> coordinatesMap = new HashMap<>();

    private WasteRepository(Context context) {
        this.prefs = context.getApplicationContext()
                .getSharedPreferences("smart_waste_prefs", Context.MODE_PRIVATE);
        initializeCoordinates();

        // Register for real-time Socket.IO events from BinSense backend
        SocketIOManager.getInstance().addListener(this);

        // Start simulation background poller (polls every 5s if simulation is active)
        final Handler handler = new Handler(Looper.getMainLooper());
        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (ApiClient.isSimulationActive()) {
                    Log.d(TAG, "Simulation Mode Polling: refreshing mock data");
                    fetchBinsFromServer();
                    fetchAlertsFromServer();
                }
                handler.postDelayed(this, 5000);
            }
        }, 5000);
    }

    public static synchronized WasteRepository getInstance(Context context) {
        if (instance == null) {
            instance = new WasteRepository(context);
        }
        return instance;
    }

    // ── Nandambakkam village, Kundrathur block GPS coordinates ───
    private void initializeCoordinates() {
        coordinatesMap.put("BIN_01", new double[]{12.9803, 80.0644}); // Main Road Junction
        coordinatesMap.put("BIN_02", new double[]{12.9820, 80.0658}); // Panchayat Office
        coordinatesMap.put("BIN_03", new double[]{12.9788, 80.0632}); // Bus Stop
        coordinatesMap.put("BIN_04", new double[]{12.9812, 80.0620}); // Murugan Kovil
        coordinatesMap.put("BIN_05", new double[]{12.9795, 80.0665}); // Village Market
    }

    // ── Public API ───────────────────────────────────────────────

    public LiveData<List<Bin>>      getBins()    { fetchBinsFromServer();   return binsLiveData; }
    public LiveData<List<Alert>>    getAlerts()  { fetchAlertsFromServer(); return alertsLiveData; }
    public LiveData<DashboardStats> getStats()   { recalculateStats();      return statsLiveData; }
    public LiveData<Boolean>        isLoading()  { return loadingLiveData; }
    public LiveData<String>         getError()   { return errorLiveData; }

    // ── Fetch from server: GET /api/bins ─────────────────────────
    private void fetchBinsFromServer() {
        loadingLiveData.postValue(true);
        ApiClient.getApiService().getBins().enqueue(new Callback<Map<String, Bin>>() {
            @Override
            public void onResponse(Call<Map<String, Bin>> call, Response<Map<String, Bin>> response) {
                loadingLiveData.postValue(false);
                if (response.isSuccessful() && response.body() != null) {
                    processBinData(response.body());
                    errorLiveData.postValue(null);
                } else {
                    Log.e(TAG, "Bins API error: HTTP " + response.code());
                    errorLiveData.postValue("Server returned error " + response.code());
                }
            }
            @Override
            public void onFailure(Call<Map<String, Bin>> call, Throwable t) {
                loadingLiveData.postValue(false);
                Log.e(TAG, "Bins API network failure", t);
                errorLiveData.postValue("Network error: " + t.getMessage());
            }
        });
    }

    // ── Fetch from server: GET /api/alerts ───────────────────────
    private void fetchAlertsFromServer() {
        ApiClient.getApiService().getAlerts().enqueue(new Callback<List<Alert>>() {
            @Override
            public void onResponse(Call<List<Alert>> call, Response<List<Alert>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    List<Alert> alerts = response.body();
                    cachedAlerts.clear();
                    cachedAlerts.addAll(alerts);
                    alertsLiveData.postValue(new ArrayList<>(alerts));
                    recalculateStats();
                } else {
                    Log.e(TAG, "Alerts API error: HTTP " + response.code());
                }
            }
            @Override
            public void onFailure(Call<List<Alert>> call, Throwable t) {
                Log.e(TAG, "Alerts API network failure", t);
            }
        });
    }

    // ── Process raw bin map from server ──────────────────────────
    // Server response shape:
    //   { "BIN_01": { binId, location, distance, fill, lastUpdated } }
    // The binId field is already included in the value by the legacy endpoint.
    private void processBinData(Map<String, Bin> rawMap) {
        List<Bin> parsed = new ArrayList<>();
        for (Map.Entry<String, Bin> entry : rawMap.entrySet()) {
            String key = entry.getKey();
            Bin    bin = entry.getValue();

            // Ensure binId is set (should already come from server, but guard anyway)
            if (bin.getBinId() == null || bin.getBinId().isEmpty()) {
                bin.setBinId(key);
            }

            // Assign GPS coordinates from local lookup
            double[] coords = coordinatesMap.get(key);
            if (coords != null) {
                bin.setLatitude(coords[0]);
                bin.setLongitude(coords[1]);
            } else {
                // Unknown bin — scatter near village centre
                bin.setLatitude(12.9803 + (Math.random() - 0.5) * 0.008);
                bin.setLongitude(80.0644 + (Math.random() - 0.5) * 0.008);
            }
            parsed.add(bin);
        }

        cachedBins.clear();
        cachedBins.addAll(parsed);
        binsLiveData.postValue(new ArrayList<>(parsed));
        recalculateStats();
        Log.d(TAG, "Loaded " + parsed.size() + " bins from server");
    }

    // ── Resolve an alert (marks it resolved locally + triggers refresh) ──
    public void resolveAlert(String alertId, SimpleCallback callback) {
        String binId = null;
        String location = "Unknown";
        for (Alert a : cachedAlerts) {
            if (a.getId().equals(alertId)) {
                binId = a.getBinId();
                location = a.getLocation();
                break;
            }
        }

        if (binId != null) {
            // Clear on the server (setting fill to 0% automatically marks alert resolved in DB)
            emptyBin(binId, location, callback);
        } else {
            // Fallback: Remove locally and refresh
            cachedAlerts.removeIf(a -> a.getId().equals(alertId));
            alertsLiveData.postValue(new ArrayList<>(cachedAlerts));
            recalculateStats();
            callback.onComplete(true);
            fetchAlertsFromServer();
        }
    }

    // ── Empty / Collect a bin (sends update with fill: 0) ──────────
    public void emptyBin(String binId, String location, SimpleCallback callback) {
        loadingLiveData.postValue(true);
        ApiClient.getApiService().updateBinStatus(binId, location, 50.0, 0).enqueue(new Callback<okhttp3.ResponseBody>() {
            @Override
            public void onResponse(Call<okhttp3.ResponseBody> call, Response<okhttp3.ResponseBody> response) {
                loadingLiveData.postValue(false);
                if (response.isSuccessful()) {
                    // Update local cache immediately
                    for (Bin bin : cachedBins) {
                        if (bin.getBinId().equals(binId)) {
                            bin.setFill(0);
                            bin.setDistance(50.0);
                            bin.setLastUpdated("Just now");
                            break;
                        }
                    }
                    binsLiveData.postValue(new ArrayList<>(cachedBins));
                    
                    // Clear matching alerts locally
                    cachedAlerts.removeIf(a -> a.getBinId().equals(binId));
                    alertsLiveData.postValue(new ArrayList<>(cachedAlerts));
                    
                    recalculateStats();
                    callback.onComplete(true);
                    
                    // Trigger sync from server
                    fetchBinsFromServer();
                    fetchAlertsFromServer();
                } else {
                    Log.e(TAG, "Empty bin error: HTTP " + response.code());
                    callback.onComplete(false);
                }
            }

            @Override
            public void onFailure(Call<okhttp3.ResponseBody> call, Throwable t) {
                loadingLiveData.postValue(false);
                Log.e(TAG, "Empty bin network failure", t);
                callback.onComplete(false);
            }
        });
    }

    // ── Recalculate dashboard stats from cached bins ──────────────
    private void recalculateStats() {
        List<Bin>   bins   = binsLiveData.getValue();
        List<Alert> alerts = alertsLiveData.getValue();
        if (bins   == null) bins   = new ArrayList<>();
        if (alerts == null) alerts = new ArrayList<>();

        int total = bins.size(), full = 0, overflow = 0, sumFill = 0;
        for (Bin b : bins) {
            sumFill += b.getFill();
            if (b.getFill() >= 80) full++;
            if (b.getFill() >= 95) overflow++;
        }
        int avg = total > 0 ? sumFill / total : 0;

        int activeAlerts = 0;
        for (Alert a : alerts) {
            if ("ACTIVE".equalsIgnoreCase(a.getStatus())) activeAlerts++;
        }

        statsLiveData.postValue(new DashboardStats(total, full, overflow, avg, activeAlerts));
    }

    // ── Socket.IO real-time callbacks ────────────────────────────
    // BinSense backend emits 'bin-update' with the full bins map on every sensor reading

    @Override
    public void onBinUpdateReceived(JSONObject liveBins) {
        try {
            Type type = new TypeToken<Map<String, Bin>>(){}.getType();
            Map<String, Bin> rawMap = gson.fromJson(liveBins.toString(), type);
            processBinData(rawMap);
            Log.d(TAG, "Socket bin-update received: " + rawMap.size() + " bins");
        } catch (Exception e) {
            Log.e(TAG, "Failed parsing Socket bin-update", e);
        }
    }

    @Override
    public void onAlertReceived(JSONObject alertJson) {
        try {
            Alert alert = gson.fromJson(alertJson.toString(), Alert.class);
            cachedAlerts.add(0, alert);
            alertsLiveData.postValue(new ArrayList<>(cachedAlerts));
            recalculateStats();
            Log.d(TAG, "Socket alert received for bin: " + alert.getBinId());
        } catch (Exception e) {
            Log.e(TAG, "Failed parsing Socket alert", e);
        }
    }

    @Override
    public void onAlertHistoryReceived(JSONArray alertLogJson) {
        // BinSense emits 'alert-history' on connect with unresolved alerts
        try {
            Type type = new TypeToken<List<Alert>>(){}.getType();
            List<Alert> alerts = gson.fromJson(alertLogJson.toString(), type);
            cachedAlerts.clear();
            cachedAlerts.addAll(alerts);
            alertsLiveData.postValue(new ArrayList<>(alerts));
            recalculateStats();
            Log.d(TAG, "Socket alert-history received: " + alerts.size() + " alerts");
        } catch (Exception e) {
            Log.e(TAG, "Failed parsing Socket alert-history", e);
        }
    }

    @Override
    public void onAlertEscalated(JSONObject escalation) {
        try {
            String alertId = escalation.optString("id");
            String binId = escalation.optString("binId");
            int level = escalation.optInt("escalationLevel", 0);
            String role = escalation.optString("currentRole", "Sanitation Worker");

            boolean updated = false;
            for (Alert alert : cachedAlerts) {
                boolean isMatch = false;
                if (alertId != null && !alertId.isEmpty()) {
                    isMatch = alert.getId().equals(alertId);
                }
                if (!isMatch) {
                    isMatch = alert.getBinId().equals(binId) && "ACTIVE".equalsIgnoreCase(alert.getStatus());
                }
                if (isMatch) {
                    alert.setEscalationLevel(level);
                    alert.setCurrentRole(role);
                    updated = true;
                }
            }
            if (updated) {
                alertsLiveData.postValue(new ArrayList<>(cachedAlerts));
                recalculateStats();
                Log.d(TAG, "Socket alert-escalated updated locally for bin: " + binId + " to " + role);
            }
        } catch (Exception e) {
            Log.e(TAG, "Failed parsing Socket alert-escalated", e);
        }
    }

    @Override
    public void onAlertResolved(JSONObject resolution) {
        try {
            String alertId = resolution.optString("id");
            String binId = resolution.optString("binId");
            int fill = resolution.optInt("fill", 0);

            boolean updated = false;
            for (Alert alert : cachedAlerts) {
                boolean isMatch = false;
                if (alertId != null && !alertId.isEmpty()) {
                    isMatch = alert.getId().equals(alertId);
                }
                if (!isMatch) {
                    isMatch = alert.getBinId().equals(binId) && "ACTIVE".equalsIgnoreCase(alert.getStatus());
                }
                if (isMatch) {
                    alert.setFill(fill); // this updates status dynamically based on fill percentage
                    updated = true;
                }
            }
            if (updated) {
                alertsLiveData.postValue(new ArrayList<>(cachedAlerts));
                recalculateStats();
                Log.d(TAG, "Socket alert-resolved processed for bin: " + binId + " (ID: " + alertId + ")");
            }
        } catch (Exception e) {
            Log.e(TAG, "Failed parsing Socket alert-resolved", e);
        }
    }

    @Override
    public void onConnectionStatusChanged(boolean connected) {
        Log.d(TAG, "Socket.IO " + (connected ? "CONNECTED" : "DISCONNECTED"));
        if (connected) {
            // Server sends bin-update + alert-history on connect automatically
            Log.d(TAG, "Real-time connection established with BinSense server");
        }
    }

    public interface SimpleCallback {
        void onComplete(boolean success);
    }
}
