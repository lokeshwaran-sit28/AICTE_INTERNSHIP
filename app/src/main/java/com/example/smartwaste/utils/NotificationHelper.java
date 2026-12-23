package com.example.smartwaste.utils;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import com.example.smartwaste.R;
import com.example.smartwaste.ui.main.MainActivity;

// ═══════════════════════════════════════════════════════════════
//  NotificationHelper
//  Manages two channels:
//    1. OVERFLOW — bin ≥ 80% fill (high priority, heads-up)
//    2. STATUS   — general bin status updates (default priority)
// ═══════════════════════════════════════════════════════════════
public class NotificationHelper {

    private static final String CHANNEL_OVERFLOW = "channel_overflow";
    private static final String CHANNEL_STATUS   = "channel_status";

    private static int notifId = 1000;

    // ── Create channels once (call from Application or MainActivity) ──
    public static void createChannels(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;

        NotificationManager nm = context.getSystemService(NotificationManager.class);

        // Overflow channel — high importance = heads-up banner
        NotificationChannel overflow = new NotificationChannel(
                CHANNEL_OVERFLOW,
                "Bin Overflow Alerts",
                NotificationManager.IMPORTANCE_HIGH);
        overflow.setDescription("Alerts when a bin is full or overflowing");
        overflow.enableVibration(true);
        overflow.setVibrationPattern(new long[]{0, 300, 100, 300});
        nm.createNotificationChannel(overflow);

        // Status channel — default importance
        NotificationChannel status = new NotificationChannel(
                CHANNEL_STATUS,
                "Bin Status Updates",
                NotificationManager.IMPORTANCE_DEFAULT);
        status.setDescription("General bin status change notifications");
        nm.createNotificationChannel(status);
    }

    // ── Show overflow / full alert notification ───────────────────
    public static void notifyBinOverflow(Context ctx, String binId, String location, int fill) {
        String title = "🚨 Bin Overflow: " + binId;
        String body  = (location != null && !location.isEmpty() ? location : binId)
                     + " is " + fill + "% full — needs collection!";
        show(ctx, CHANNEL_OVERFLOW, title, body, NotificationCompat.PRIORITY_HIGH);
    }

    // ── Show warning notification (fill ≥ 50%) ───────────────────
    public static void notifyBinWarning(Context ctx, String binId, String location, int fill) {
        String title = "⚠️ Bin Warning: " + binId;
        String body  = (location != null && !location.isEmpty() ? location : binId)
                     + " is " + fill + "% full.";
        show(ctx, CHANNEL_STATUS, title, body, NotificationCompat.PRIORITY_DEFAULT);
    }

    // ── Show real-time bin update notification ────────────────────
    public static void notifyBinUpdate(Context ctx, String binId, String location, int fill, String status) {
        if (fill >= 80) {
            notifyBinOverflow(ctx, binId, location, fill);
        } else if (fill >= 50) {
            notifyBinWarning(ctx, binId, location, fill);
        }
        // Below 50% → silent, no notification
    }

    // ── Show alert escalation notification ────────────────────────
    public static void notifyAlertEscalation(Context ctx, String binId, String location, int fill, String currentRole, int level) {
        String title = "⚠️ Alert Escalated (" + currentRole + "): " + binId;
        String body  = (location != null && !location.isEmpty() ? location : binId)
                     + " has been neglected! Now escalated to " + currentRole + " (Level " + level + ").";
        show(ctx, CHANNEL_OVERFLOW, title, body, NotificationCompat.PRIORITY_HIGH);
    }

    // ── Show alert resolved/cleared notification ──────────────────
    public static void notifyAlertResolved(Context ctx, String binId, String location, String notifiedOfficers) {
        String title = "✅ Bin Cleared: " + binId;
        String body  = (location != null && !location.isEmpty() ? location : binId)
                     + " has been successfully emptied. Officers notified: " + notifiedOfficers;
        show(ctx, CHANNEL_STATUS, title, body, NotificationCompat.PRIORITY_DEFAULT);
    }

    // ── Show bin emptied notification ─────────────────────────────
    public static void notifyBinEmptied(Context ctx, String binId, String location, int fill) {
        String title = "🔄 Bin Emptied: " + binId;
        String body  = (location != null && !location.isEmpty() ? location : binId)
                     + " has been emptied and is now at " + fill + "% fill level.";
        show(ctx, CHANNEL_STATUS, title, body, NotificationCompat.PRIORITY_DEFAULT);
    }

    // ── Internal: build and post a notification ───────────────────
    private static void show(Context ctx, String channel, String title, String body, int priority) {
        // Tap notification → open MainActivity
        Intent intent = new Intent(ctx, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        PendingIntent pi = PendingIntent.getActivity(
                ctx, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification notification = new NotificationCompat.Builder(ctx, channel)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(priority)
                .setAutoCancel(true)
                .setContentIntent(pi)
                .build();

        try {
            NotificationManagerCompat.from(ctx).notify(notifId++, notification);
        } catch (SecurityException e) {
            // POST_NOTIFICATIONS permission not granted — silently skip
        }
    }
}
