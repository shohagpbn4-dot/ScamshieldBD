package com.scamshieldbd.app

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat

object NotificationHelper {

    const val CHANNEL_ID = "scam_alerts_high"
    const val EXTRA_SCAN_TEXT = "extra_scan_text"
    const val EXTRA_SENDER = "extra_sender"

    private const val CHANNEL_NAME = "Scam Alerts"
    private const val NOTIFICATION_ID_BASE = 7001

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val manager = context.getSystemService(
            Context.NOTIFICATION_SERVICE
        ) as NotificationManager

        val existing = manager.getNotificationChannel(CHANNEL_ID)
        if (existing != null) return

        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description =
                "High-priority alerts for suspicious and scam SMS messages"
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 300, 150, 300)
            lockscreenVisibility = NotificationCompat.VISIBILITY_PRIVATE
        }

        manager.createNotificationChannel(channel)
    }

    fun showScamAlert(
        context: Context,
        result: ScanResult,
        sender: String? = result.sender,
        sourceApp: String = "SMS"
    ) {
        ensureChannel(context)

        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra(EXTRA_SCAN_TEXT, result.text)
            putExtra(EXTRA_SENDER, sender ?: "")
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            Math.floorMod(result.text.hashCode(), 100_000),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                PendingIntent.FLAG_IMMUTABLE
        )

        val cleanSource = sourceApp.trim().ifBlank { "SMS" }
        val title = if (result.status == ScanStatus.SCAM) {
            "🚨 Scam Alert ($cleanSource) • স্ক্যাম সতর্কতা"
        } else {
            "⚠️ Suspicious $cleanSource • সন্দেহজনক মেসেজ"
        }

        val reasonsText = buildString {
            append("Risk Score: ${result.riskScore}/100\n")

            if (result.reasons.isNotEmpty()) {
                append("\n")
                result.reasons.forEach { reason ->
                    append("• ")
                    append(reason)
                    append("\n")
                }
            }

            if (!sender.isNullOrBlank()) {
                append("\nFrom: ")
                append(sender)
                append("\n")
            }

            if (result.detectedUrls.isNotEmpty()) {
                append("\nDetected link:\n")
                result.detectedUrls.forEach { url ->
                    append(url)
                    append("\n")
                }
            }
        }.trim()

        val notification = NotificationCompat.Builder(
            context,
            CHANNEL_ID
        )
            .setSmallIcon(android.R.drawable.stat_sys_warning)
            .setContentTitle(title)
            .setContentText(
                "Risk: ${result.riskScore}/100 • " +
                    (result.reasons.firstOrNull() ?: "Suspicious SMS detected")
            )
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(reasonsText)
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setColor(0xFFD32F2F.toInt())
            .setVibrate(longArrayOf(0, 300, 150, 300))
            .setAutoCancel(true)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setContentIntent(pendingIntent)
            .addAction(
                android.R.drawable.ic_dialog_info,
                "View Details • বিস্তারিত দেখুন",
                pendingIntent
            )
            .build()

        val manager = context.getSystemService(
            Context.NOTIFICATION_SERVICE
        ) as NotificationManager

        val notificationId = NOTIFICATION_ID_BASE +
            Math.floorMod(result.text.hashCode(), 10_000)

        try {
            manager.notify(notificationId, notification)
        } catch (e: SecurityException) {
            // Notification permission may have been revoked.
        }
    }
}
