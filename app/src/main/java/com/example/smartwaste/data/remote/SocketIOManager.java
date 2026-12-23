package com.example.smartwaste.data.remote;

import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.List;

import io.socket.client.IO;
import io.socket.client.Socket;
import io.socket.emitter.Emitter;

public class SocketIOManager {
    private static final String TAG = "SocketIOManager";
    private static SocketIOManager instance = null;

    private Socket socket;
    private final List<SocketIOListener> listeners;
    private String currentServerUrl = "https://revolution-floyd-sunshine-wto.trycloudflare.com"; // Default Cloudflare Tunnel URL

    public interface SocketIOListener {
        void onBinUpdateReceived(JSONObject liveBins);
        void onAlertReceived(JSONObject alert);
        void onAlertHistoryReceived(JSONArray alertLog);
        void onConnectionStatusChanged(boolean connected);
        default void onAlertEscalated(JSONObject escalation) {}
        default void onAlertResolved(JSONObject resolution) {}
    }

    private SocketIOManager() {
        this.listeners = new ArrayList<>();
    }

    public static synchronized SocketIOManager getInstance() {
        if (instance == null) {
            instance = new SocketIOManager();
        }
        return instance;
    }

    public synchronized void addListener(SocketIOListener listener) {
        if (!listeners.contains(listener)) {
            listeners.add(listener);
        }
        listener.onConnectionStatusChanged(isConnected());
    }

    public synchronized void removeListener(SocketIOListener listener) {
        listeners.remove(listener);
    }

    public boolean isConnected() {
        return socket != null && socket.connected();
    }

    public void connect(String serverUrl) {
        if (serverUrl == null || serverUrl.trim().isEmpty()) return;

        // Clean up trailing slash for socket.io
        if (serverUrl.endsWith("/")) {
            serverUrl = serverUrl.substring(0, serverUrl.length() - 1);
        }

        if (isConnected() && serverUrl.equals(currentServerUrl)) {
            Log.d(TAG, "Socket already connected to target URL.");
            return;
        }

        disconnect();
        this.currentServerUrl = serverUrl;

        try {
            Log.d(TAG, "Connecting to Socket.IO server: " + currentServerUrl);
            IO.Options opts = new IO.Options();
            opts.forceNew = true;
            opts.reconnection = true;

            socket = IO.socket(currentServerUrl, opts);

            // Connection states listeners
            socket.on(Socket.EVENT_CONNECT, args -> {
                Log.d(TAG, "Socket connected successfully");
                notifyStatusChanged(true);
            });

            socket.on(Socket.EVENT_DISCONNECT, args -> {
                Log.d(TAG, "Socket disconnected");
                notifyStatusChanged(false);
            });

            socket.on(Socket.EVENT_CONNECT_ERROR, args -> {
                Log.e(TAG, "Socket connection error: " + (args.length > 0 ? args[0].toString() : ""));
                notifyStatusChanged(false);
            });

            // MERN Real-time Events
            socket.on("bin-update", args -> {
                if (args.length > 0 && args[0] instanceof JSONObject) {
                    JSONObject data = (JSONObject) args[0];
                    Log.d(TAG, "WebSocket bin-update received: " + data.toString());
                    notifyBinUpdate(data);
                }
            });

            socket.on("alert", args -> {
                if (args.length > 0 && args[0] instanceof JSONObject) {
                    JSONObject data = (JSONObject) args[0];
                    Log.d(TAG, "WebSocket alert received: " + data.toString());
                    notifyAlert(data);
                }
            });

            socket.on("alert-history", args -> {
                if (args.length > 0 && args[0] instanceof JSONArray) {
                    JSONArray data = (JSONArray) args[0];
                    Log.d(TAG, "WebSocket alert-history received: " + data.toString());
                    notifyAlertHistory(data);
                }
            });

            socket.on("alert-escalated", args -> {
                if (args.length > 0 && args[0] instanceof JSONObject) {
                    JSONObject data = (JSONObject) args[0];
                    Log.d(TAG, "WebSocket alert-escalated received: " + data.toString());
                    notifyAlertEscalated(data);
                }
            });

            socket.on("alert-resolved", args -> {
                if (args.length > 0 && args[0] instanceof JSONObject) {
                    JSONObject data = (JSONObject) args[0];
                    Log.d(TAG, "WebSocket alert-resolved received: " + data.toString());
                    notifyAlertResolved(data);
                }
            });

            socket.connect();
        } catch (URISyntaxException e) {
            Log.e(TAG, "Socket URL syntax exception", e);
            notifyStatusChanged(false);
        }
    }

    public void disconnect() {
        if (socket != null) {
            socket.disconnect();
            socket.off();
            socket = null;
            notifyStatusChanged(false);
            Log.d(TAG, "Socket.IO client disconnected and cleared");
        }
    }

    private synchronized void notifyStatusChanged(boolean connected) {
        for (SocketIOListener listener : listeners) {
            listener.onConnectionStatusChanged(connected);
        }
    }

    private synchronized void notifyBinUpdate(JSONObject liveBins) {
        for (SocketIOListener listener : listeners) {
            listener.onBinUpdateReceived(liveBins);
        }
    }

    private synchronized void notifyAlert(JSONObject alert) {
        for (SocketIOListener listener : listeners) {
            listener.onAlertReceived(alert);
        }
    }

    private synchronized void notifyAlertHistory(JSONArray alertLog) {
        for (SocketIOListener listener : listeners) {
            listener.onAlertHistoryReceived(alertLog);
        }
    }

    private synchronized void notifyAlertEscalated(JSONObject escalation) {
        for (SocketIOListener listener : listeners) {
            listener.onAlertEscalated(escalation);
        }
    }

    private synchronized void notifyAlertResolved(JSONObject resolution) {
        for (SocketIOListener listener : listeners) {
            listener.onAlertResolved(resolution);
        }
    }
}
