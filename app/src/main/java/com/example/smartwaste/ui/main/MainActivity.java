package com.example.smartwaste.ui.main;

import android.Manifest;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.NavigationUI;

import com.example.smartwaste.R;
import com.example.smartwaste.data.remote.SocketIOManager;
import com.example.smartwaste.data.repository.WasteRepository;
import com.example.smartwaste.utils.NetworkErrorHandler;
import com.example.smartwaste.utils.NotificationHelper;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import org.json.JSONObject;
import org.json.JSONArray;

public class MainActivity extends AppCompatActivity {

    private NavController navController;
    private AlertDialog   activeErrorDialog;

    // Android 13+ runtime permission launcher for notifications
    private final ActivityResultLauncher<String> notifPermLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.RequestPermission(),
                    granted -> { /* user responded — channels already created */ });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        com.example.smartwaste.data.remote.ApiClient.initialize(this);

        // ── Navigation setup ──────────────────────────────────────
        NavHostFragment navHostFragment = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.nav_host_fragment);
        if (navHostFragment != null) {
            navController = navHostFragment.getNavController();
            BottomNavigationView bottomNav = findViewById(R.id.bottom_nav);
            NavigationUI.setupWithNavController(bottomNav, navController);
        }

        // ── Notification channels (required before any notification) ─
        NotificationHelper.createChannels(this);

        // ── Request POST_NOTIFICATIONS permission on Android 13+ ──
        requestNotificationPermission();

        // ── Socket.IO connection ──────────────────────────────────
        connectSocketIO();

        // ── Global network error observer ─────────────────────────
        WasteRepository.getInstance(this)
                .getError()
                .observe(this, errorMsg -> {
                    if (errorMsg != null && !errorMsg.isEmpty()) {
                        showServerErrorDialog(errorMsg);
                    }
                });

        // ── Socket listener for real-time bin notifications ────────
        SocketIOManager.getInstance().addListener(new SocketIOManager.SocketIOListener() {
            private final java.util.Map<String, Integer> lastNotifiedLevels = new java.util.HashMap<>();
            private final java.util.Map<String, Boolean> binOverflowStates = new java.util.HashMap<>();

            @Override
            public void onBinUpdateReceived(JSONObject liveBins) {
                // Check each bin in the update and fire a notification if transitioning to warning
                try {
                    java.util.Iterator<String> keys = liveBins.keys();
                    while (keys.hasNext()) {
                        String binId = keys.next();
                        JSONObject bin = liveBins.getJSONObject(binId);
                        int fill = bin.optInt("fill", 0);
                        String location = bin.optString("location", binId);

                        Integer prevFill = lastNotifiedLevels.get(binId);
                        boolean shouldNotifyWarning = false;
                        boolean shouldNotifyEmptied = false;

                        // Mark bin as overflowing if current fill is >= 80%
                        if (fill >= 80) {
                            binOverflowStates.put(binId, true);
                        }

                        if (prevFill == null) {
                            // Notify first time if it is in the warning range (50%-79%)
                            shouldNotifyWarning = (fill >= 50 && fill < 80);
                        } else {
                            // Notify if transitioning upwards into the warning range (50%-79%)
                            if (prevFill < 50 && fill >= 50 && fill < 80) {
                                shouldNotifyWarning = true;
                            }
                            // Notify if previously overflowed (>= 80%) and now emptied (< 50%)
                            if (Boolean.TRUE.equals(binOverflowStates.get(binId)) && fill < 50) {
                                shouldNotifyEmptied = true;
                                binOverflowStates.put(binId, false); // Reset overflow state
                            }
                        }
                        lastNotifiedLevels.put(binId, fill);

                        // Only notify when enabled in settings
                        SharedPreferences prefs = getSharedPreferences("smart_waste_prefs", MODE_PRIVATE);
                        boolean notifEnabled = prefs.getBoolean("enable_push_alerts", true);
                        if (notifEnabled) {
                            if (shouldNotifyWarning) {
                                NotificationHelper.notifyBinWarning(
                                        MainActivity.this, binId, location, fill);
                            } else if (shouldNotifyEmptied) {
                                NotificationHelper.notifyBinEmptied(
                                        MainActivity.this, binId, location, fill);
                            }
                        }
                    }
                } catch (Exception ignored) {}
            }

            @Override public void onAlertReceived(JSONObject alert) {
                // Fire a high-priority notification for incoming alerts
                try {
                    SharedPreferences prefs = getSharedPreferences("smart_waste_prefs", MODE_PRIVATE);
                    if (!prefs.getBoolean("enable_push_alerts", true)) return;
                    String binId    = alert.optString("binId", "Bin");
                    String location = alert.optString("location", binId);
                    int fill        = alert.optInt("fill", 100);
                    
                    // Mark bin as overflowing
                    binOverflowStates.put(binId, true);
                    
                    NotificationHelper.notifyBinOverflow(
                            MainActivity.this, binId, location, fill);
                } catch (Exception ignored) {}
            }

            @Override
            public void onAlertEscalated(JSONObject escalation) {
                try {
                    SharedPreferences prefs = getSharedPreferences("smart_waste_prefs", MODE_PRIVATE);
                    if (!prefs.getBoolean("enable_push_alerts", true)) return;
                    String binId           = escalation.optString("binId", "Bin");
                    String location        = escalation.optString("location", binId);
                    int fill               = escalation.optInt("fill", 80);
                    String currentRole     = escalation.optString("currentRole", "Supervisor");
                    int escalationLevel    = escalation.optInt("escalationLevel", 1);

                    // Mark bin as overflowing
                    binOverflowStates.put(binId, true);

                    NotificationHelper.notifyAlertEscalation(
                            MainActivity.this, binId, location, fill, currentRole, escalationLevel);
                } catch (Exception ignored) {}
            }

            @Override
            public void onAlertResolved(JSONObject resolution) {
                try {
                    SharedPreferences prefs = getSharedPreferences("smart_waste_prefs", MODE_PRIVATE);
                    if (!prefs.getBoolean("enable_push_alerts", true)) return;
                    String binId = resolution.optString("binId", "Bin");
                    String location = resolution.optString("location", binId);
                    
                    // Reset overflow state
                    binOverflowStates.put(binId, false);
                    
                    JSONArray officersArr = resolution.optJSONArray("notifiedOfficers");
                    StringBuilder officersSb = new StringBuilder();
                    if (officersArr != null) {
                        for (int i = 0; i < officersArr.length(); i++) {
                            if (i > 0) officersSb.append(", ");
                            officersSb.append(officersArr.getString(i));
                        }
                    } else {
                        officersSb.append("Sanitation Worker");
                    }
                    
                    NotificationHelper.notifyAlertResolved(
                            MainActivity.this, binId, location, officersSb.toString());
                } catch (Exception ignored) {}
            }

            @Override public void onAlertHistoryReceived(JSONArray alertLog) {}
            @Override public void onConnectionStatusChanged(boolean connected) {}
        });
    }

    private void requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            }
        }
    }

    private void connectSocketIO() {
        SharedPreferences prefs = getSharedPreferences("smart_waste_prefs", MODE_PRIVATE);
        String serverUrl = prefs.getString("api_url",
                "https://revolution-floyd-sunshine-wto.trycloudflare.com");
        SocketIOManager.getInstance().connect(serverUrl);
    }

    private void showServerErrorDialog(String errorMsg) {
        if (activeErrorDialog != null && activeErrorDialog.isShowing()) return;
        NetworkErrorHandler.showServerErrorDialog(
                this,
                errorMsg,
                () -> WasteRepository.getInstance(this).getBins(),
                () -> {
                    if (navController != null) {
                        navController.navigate(R.id.navigation_settings);
                    }
                }
        );
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (activeErrorDialog != null) activeErrorDialog.dismiss();
        SocketIOManager.getInstance().disconnect();
    }
}
