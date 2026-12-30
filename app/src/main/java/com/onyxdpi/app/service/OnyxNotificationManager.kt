package com.onyxdpi.app.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.onyxdpi.app.MainActivity
import com.onyxdpi.app.R
import com.onyxdpi.app.model.TurkeyIspProfile

/**
 * Manages the minimalist notification that lets users toggle OnyxDPI ON or OFF
 * directly from the Android notification shade, and respects the in-app visibility toggle.
 */
object OnyxNotificationManager {

    const val CHANNEL_ID = "onyxdpi_control_channel"
    const val UPDATE_CHANNEL_ID = "onyxdpi_updates_channel"
    const val NOTIFICATION_ID = 1001
    const val UPDATE_NOTIFICATION_ID = 1002

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            val controlChannel = NotificationChannel(
                CHANNEL_ID,
                "OnyxDPI Kontrol Bildirimi",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "OnyxDPI durumunu gösterir ve bildirimden tek tuşla açıp kapatmanı sağlar."
                setShowBadge(false)
                enableLights(false)
                enableVibration(false)
                setSound(null, null)
            }
            val updateChannel = NotificationChannel(
                UPDATE_CHANNEL_ID,
                "OnyxDPI Sürüm Güncellemeleri",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "GitHub üzerinde yeni bir OnyxDPI sürümü yayınlandığında bildirir."
            }
            manager.createNotificationChannel(controlChannel)
            manager.createNotificationChannel(updateChannel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun buildActiveNotification(
        context: Context,
        profile: TurkeyIspProfile,
        isConnecting: Boolean = false,
    ): Notification {
        ensureChannel(context)

        val openAppIntent = PendingIntent.getActivity(
            context,
            10,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = PendingIntent.getBroadcast(
            context,
            11,
            Intent(context, NotificationActionReceiver::class.java).apply {
                action = NotificationActionReceiver.ACTION_STOP_FROM_NOTIFICATION
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (isConnecting) "OnyxDPI · Bağlanıyor" else "OnyxDPI · Aktif"
        val content = if (isConnecting) {
            "Yerel DPI motoru başlatılıyor..."
        } else {
            "${profile.displayName} · Şifreli DNS açık"
        }

        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_onyx_shield)
            .setContentTitle(title)
            .setContentText(content)
            .setContentIntent(openAppIntent)
            .setOngoing(true)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .addAction(R.drawable.ic_onyx_power, "Kapat", stopIntent)
            .build()
    }

    fun showStandbyNotification(context: Context, stoppedUnexpectedly: Boolean = false) {
        if (!hasNotificationPermission(context)) return
        ensureChannel(context)

        val openAppIntent = PendingIntent.getActivity(
            context,
            20,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val startIntent = if (TunnelController.hasVpnConsent(context)) {
            PendingIntent.getBroadcast(
                context,
                21,
                Intent(context, NotificationActionReceiver::class.java).apply {
                    action = NotificationActionReceiver.ACTION_START_FROM_NOTIFICATION
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        } else {
            // Android 12+ blocks a receiver from opening the app, so ask for VPN consent directly
            PendingIntent.getActivity(
                context,
                22,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(MainActivity.EXTRA_AUTO_START, true)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_onyx_shield)
            .setContentTitle(if (stoppedUnexpectedly) "OnyxDPI · Bağlantı kesildi" else "OnyxDPI · Kapalı")
            .setContentText(
                if (stoppedUnexpectedly) "Koruma beklenmedik şekilde durdu. Yeniden başlatmak için dokun."
                else "Bildirimden tek dokunuşla DPI aşımını başlat"
            )
            .setContentIntent(openAppIntent)
            .setOngoing(false)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(R.drawable.ic_onyx_power, "Başlat", startIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
        }
    }

    fun showUpdateNotification(context: Context, versionTag: String) {
        if (!hasNotificationPermission(context)) return
        ensureChannel(context)

        val openUpdatesIntent = PendingIntent.getActivity(
            context,
            35,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(MainActivity.EXTRA_OPEN_UPDATES, true)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, UPDATE_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_onyx_shield)
            .setContentTitle("Yeni OnyxDPI Sürümü Hazır ($versionTag)")
            .setContentText("Uygulamayı tek dokunuşla güncellemek için dokun.")
            .setContentIntent(openUpdatesIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(UPDATE_NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
        }
    }

    fun cancelAll(context: Context) {
        try {
            NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
        } catch (_: Exception) {
        }
    }
}
