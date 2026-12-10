package com.example.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object StudioNotificationHelper {

    private const val TAG = "StudioNotifications"
    private const val PREFS_NAME = "moments_clicker_system_notifs"
    private const val KEY_DELIVERED_IDS = "delivered_notification_ids"
    private const val MAX_TRACKED_IDS = 200
    private const val RECENT_WINDOW_MS = 15 * 60 * 1000L

    const val CHANNEL_MESSAGES = "moments_direct_messages"
    const val CHANNEL_UPDATES = "moments_studio_updates"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val messagesChannel = NotificationChannel(
            CHANNEL_MESSAGES,
            "Direct Messages",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "In-app messages between Studio Admin and crew"
            enableVibration(true)
            enableLights(true)
            lightColor = 0xFF9D4EDD.toInt()
        }

        val updatesChannel = NotificationChannel(
            CHANNEL_UPDATES,
            "Schedule, Role & Payment Alerts",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Shift assignments, role updates, schedule changes, and UPI payouts"
            enableVibration(true)
            enableLights(true)
            lightColor = 0xFF9D4EDD.toInt()
        }

        manager.createNotificationChannels(listOf(messagesChannel, updatesChannel))
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun syncUnreadNotificationsToSystemBar(
        context: Context,
        userUid: String,
        notifications: List<StudioNotification>,
        isInitialSnapshot: Boolean
    ) {
        if (notifications.isEmpty()) return
        ensureChannels(context)

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val key = "${KEY_DELIVERED_IDS}_$userUid"
        val delivered = prefs.getStringSet(key, emptySet())?.toMutableSet() ?: mutableSetOf()
        val nowMs = System.currentTimeMillis()
        var modified = false

        val canPost = hasNotificationPermission(context)

        // Deliver oldest-first so the newest alert stays on top of the phone shade
        notifications
            .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
            .forEach { notif ->
                if (notif.id.isBlank() || notif.id in delivered) return@forEach

                if (!notif.unread()) {
                    delivered.add(notif.id)
                    modified = true
                    return@forEach
                }

                val createdMs = notif.createdAt?.toDate()?.time
                val isRecent = createdMs == null || (nowMs - createdMs) <= RECENT_WINDOW_MS

                if (isInitialSnapshot && !isRecent) {
                    // Mark old historical unread alerts as already seen on first launch
                    delivered.add(notif.id)
                    modified = true
                } else if (canPost) {
                    postSystemNotification(context, notif)
                    delivered.add(notif.id)
                    modified = true
                }
            }

        if (modified) {
            val trimmed = if (delivered.size > MAX_TRACKED_IDS) {
                delivered.toList().takeLast(MAX_TRACKED_IDS).toSet()
            } else {
                delivered
            }
            prefs.edit().putStringSet(key, trimmed).apply()
        }
    }

    fun postSystemNotification(context: Context, notif: StudioNotification) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)

        val channelId = if (notif.typeEnum() == NotificationType.DIRECT_MESSAGE) {
            CHANNEL_MESSAGES
        } else {
            CHANNEL_UPDATES
        }

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("notification_id", notif.id)
            putExtra("notification_type", notif.type)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notif.id.hashCode(),
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_moments)
            .setContentTitle(notif.title.ifBlank { "Moments Clicker" })
            .setContentText(notif.message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(notif.message))
            .setColor(0xFF9D4EDD.toInt())
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setCategory(
                if (notif.typeEnum() == NotificationType.DIRECT_MESSAGE) {
                    NotificationCompat.CATEGORY_MESSAGE
                } else {
                    NotificationCompat.CATEGORY_EVENT
                }
            )
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        try {
            NotificationManagerCompat.from(context).notify(notif.id.hashCode(), builder.build())
        } catch (e: SecurityException) {
            Log.w(TAG, "Missing POST_NOTIFICATIONS permission; skipping system bar alert", e)
        }
    }

    fun cancelSystemNotification(context: Context, notificationId: String) {
        runCatching {
            NotificationManagerCompat.from(context).cancel(notificationId.hashCode())
        }
    }

    fun cancelAllSystemNotifications(context: Context) {
        runCatching {
            NotificationManagerCompat.from(context).cancelAll()
        }
    }
}

@Composable
fun StudioSystemNotificationBridge(
    userUid: String,
    notificationsState: UiState<List<StudioNotification>>
) {
    val context = LocalContext.current
    val appContext = remember(context) { context.applicationContext }
    var permissionGranted by remember {
        mutableStateOf(StudioNotificationHelper.hasNotificationPermission(appContext))
    }
    var hasSyncedFirstSnapshot by remember(userUid) { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        permissionGranted = granted
    }

    LaunchedEffect(userUid) {
        val shouldPrompt = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            StudioNotificationHelper.ensureChannels(appContext)
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || permissionGranted) {
                false
            } else {
                val prefs = appContext.getSharedPreferences("moments_clicker_system_notifs", Context.MODE_PRIVATE)
                val alreadyPrompted = prefs.getBoolean("prompted_post_notifications", false)
                if (!alreadyPrompted) {
                    prefs.edit().putBoolean("prompted_post_notifications", true).apply()
                    true
                } else {
                    false
                }
            }
        }
        if (shouldPrompt) {
            // Wait for MainActivity window SurfaceSyncGroup transaction to complete before launching system dialog
            kotlinx.coroutines.delay(1200L)
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(notificationsState, permissionGranted) {
        val list = (notificationsState as? UiState.Success)?.data ?: return@LaunchedEffect
        val isInitial = !hasSyncedFirstSnapshot
        hasSyncedFirstSnapshot = true
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            StudioNotificationHelper.syncUnreadNotificationsToSystemBar(
                context = appContext,
                userUid = userUid,
                notifications = list,
                isInitialSnapshot = isInitial
            )
        }
    }
}
