package com.example.smartwaste.utils;

import android.content.Context;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public class NetworkErrorHandler {

    public static void showServerErrorDialog(
            Context context,
            String errorMsg,
            Runnable onRetry,
            Runnable onUpdateUrl) {

        // Friendly message — no raw URLs or stack traces
        String message = categorize(errorMsg);

        new MaterialAlertDialogBuilder(context)
                .setIcon(android.R.drawable.ic_dialog_alert)
                .setTitle("Connection Failed")
                .setMessage(message)
                .setCancelable(true)
                .setPositiveButton("Retry", (d, w) -> {
                    d.dismiss();
                    if (onRetry != null) onRetry.run();
                })
                .setNeutralButton("Settings", (d, w) -> {
                    d.dismiss();
                    if (onUpdateUrl != null) onUpdateUrl.run();
                })
                .setNegativeButton("Dismiss", (d, w) -> d.dismiss())
                .show();
    }

    /** Maps raw error strings to user-friendly messages. */
    private static String categorize(String error) {
        if (error == null) return "Unable to reach the server. Please check your connection.";

        String e = error.toLowerCase();

        if (e.contains("unable to resolve host") || e.contains("unknownhost"))
            return "Server not found.\nCheck if the tunnel is active and try again.";

        if (e.contains("failed to connect") || e.contains("connection refused"))
            return "Server is not responding.\nMake sure the server is running.";

        if (e.contains("timeout") || e.contains("timed out") || e.contains("socket"))
            return "Request timed out.\nThe server is taking too long to respond.";

        if (e.contains("ssl") || e.contains("certificate"))
            return "Secure connection failed.\nThere may be an issue with the server certificate.";

        if (e.contains("401") || e.contains("403") || e.contains("unauthorized"))
            return "Access denied.\nYou are not authorised to view this data.";

        if (e.contains("404"))
            return "Data not found on server.\nThe endpoint may have changed.";

        if (e.contains("500") || e.contains("502") || e.contains("503"))
            return "Server error.\nThe server encountered an issue. Try again shortly.";

        return "Unable to reach the server.\nPlease check your connection and try again.";
    }
}
