package com.example.smartwaste.data.remote;

import com.example.smartwaste.data.model.Alert;
import com.example.smartwaste.data.model.Bin;
import com.example.smartwaste.data.model.BinHistory;
import com.example.smartwaste.data.model.User;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import retrofit2.Call;

public class MockApiService implements ApiService {

    private final Map<String, Bin> mockBins = new HashMap<>();
    private final List<Alert> mockAlerts = new ArrayList<>();

    public MockApiService() {
        // Bin 1: Normal fill level
        Bin bin1 = new Bin("BIN_01", "Nandambakkam High Street, Sector 3", 34, 33.0, 12.9803, 80.0644, "Just now");
        mockBins.put("BIN_01", bin1);

        // Bin 2: Warning fill level (Active Alert)
        Bin bin2 = new Bin("BIN_02", "Panchayat Office, Main Road", 85, 7.5, 12.9820, 80.0658, "2 mins ago");
        mockBins.put("BIN_02", bin2);

        // Bin 3: Overflow fill level (Active Alert)
        Bin bin3 = new Bin("BIN_03", "Village Market Junction", 96, 2.0, 12.9795, 80.0665, "5 mins ago");
        mockBins.put("BIN_03", bin3);

        // Alerts (Alert.java calculates status dynamically: fill >= 80 ? ACTIVE : RESOLVED)
        // Alert 1 (Active Warning)
        Alert alert1 = new Alert("BIN_02", "Panchayat Office", 85, "10:15 AM");
        mockAlerts.add(alert1);

        // Alert 2 (Active Critical)
        Alert alert2 = new Alert("BIN_03", "Village Market Junction", 96, "10:45 AM");
        mockAlerts.add(alert2);

        // Alert 3 (Resolved Normal)
        Alert alert3 = new Alert("BIN_01", "Nandambakkam High Street", 34, "09:00 AM");
        mockAlerts.add(alert3);
    }

    @Override
    public Call<User> login(String email, String password) {
        User user;
        if (email.contains("collector")) {
            user = new User(email, "Collector Lokeshwaran", "Collector", "Nandambakkam");
        } else {
            user = new User(email, "Officer Lokeshwaran", "Supervisor", "Nandambakkam");
        }
        return new MockCall<>(user);
    }

    @Override
    public Call<Map<String, Bin>> getBins() {
        return new MockCall<>(mockBins);
    }

    private long lastMockCheckTime = System.currentTimeMillis();

    @Override
    public Call<List<Alert>> getAlerts() {
        return new MockCall<>(mockAlerts);
    }

    @Override
    public Call<List<BinHistory>> getBinHistory(String binId, int limit) {
        StringBuilder sb = new StringBuilder();
        sb.append("[");
        long now = System.currentTimeMillis();
        int baseFill = 34;
        if ("BIN_02".equals(binId)) baseFill = 85;
        if ("BIN_03".equals(binId)) baseFill = 96;

        for (int i = 0; i < limit; i++) {
            long time = now - (long) i * 10 * 60 * 1000; // 10 min intervals
            int fill = Math.max(0, Math.min(100, baseFill - (i * 2) + (int)(Math.sin(i) * 10)));
            double distance = Math.max(0, 50.0 - (fill * 50.0 / 100.0));

            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault());
            String timestampStr = sdf.format(new Date(time));

            if (i > 0) sb.append(",");
            sb.append("{")
                    .append("\"_id\":\"h").append(i).append("\",")
                    .append("\"binId\":\"").append(binId).append("\",")
                    .append("\"location\":\"Mock Location\",")
                    .append("\"fill\":").append(fill).append(",")
                    .append("\"distance\":").append(distance).append(",")
                    .append("\"timestamp\":\"").append(timestampStr).append("\"")
                    .append("}");
        }
        sb.append("]");

        Gson gson = new Gson();
        Type type = new TypeToken<List<BinHistory>>(){}.getType();
        List<BinHistory> history = gson.fromJson(sb.toString(), type);

        return new MockCall<>(history);
    }

    @Override
    public Call<Map<String, Object>> getBinStats(String binId, int hours) {
        Map<String, Object> stats = new HashMap<>();
        stats.put("binId", binId);
        stats.put("hours", hours);
        stats.put("readingsInWindow", 12);
        Bin bin = mockBins.get(binId);
        stats.put("currentFill", bin != null ? bin.getFill() : 0);
        stats.put("currentStatus", bin != null ? (bin.getFill() >= 80 ? "FULL" : "MEDIUM") : "EMPTY");
        stats.put("fillRatePerHour", 2.5);
        stats.put("hoursUntilFull", 4.0);
        return new MockCall<>(stats);
    }

    @Override
    public Call<okhttp3.ResponseBody> updateBinStatus(String binId, String location, double distance, int fill) {
        Bin bin = mockBins.get(binId);
        if (bin != null) {
            bin.setFill(fill);
            bin.setDistance(distance);
            bin.setLastUpdated("Just now");
        }
        
        // Remove active alerts for this bin if fill is 0
        if (fill < 80) {
            mockAlerts.removeIf(alert -> alert.getBinId().equals(binId));
        } else {
            // Otherwise, update or create alert
            boolean exists = false;
            for (Alert alert : mockAlerts) {
                if (alert.getBinId().equals(binId)) {
                    alert.setFill(fill);
                    exists = true;
                    break;
                }
            }
            if (!exists) {
                mockAlerts.add(0, new Alert(binId, location, fill, "Just now", 0, "Sanitation Worker"));
            }
        }
        
        return new MockCall<>(null);
    }
}
