package com.utkuglsvn.eventinspector.internal

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.utkuglsvn.eventinspector.EventInspector
import com.utkuglsvn.eventinspector.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal object InspectorNotification {
    private const val CHANNEL_ID = "event_inspector"
    private const val NOTIFICATION_ID = 0x0E1A
    private const val DEBOUNCE_MS = 300L
    private const val LINES = 5

    private val handler = Handler(Looper.getMainLooper())
    private val update = Runnable { post() }
    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.US)

    fun onEvent(@Suppress("UNUSED_PARAMETER") event: InspectorEvent) {
        // Notifications are rate limited by the system, so bursts collapse into one update.
        handler.removeCallbacks(update)
        handler.postDelayed(update, DEBOUNCE_MS)
    }

    fun cancel() {
        handler.removeCallbacks(update)
        val context = InspectorContext.app ?: return
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
    }

    @SuppressLint("MissingPermission")
    private fun post() {
        val context = InspectorContext.app ?: return
        if (!EventInspector.showNotification || !canNotify(context)) return
        val events = EventStore.events.value
        if (events.isEmpty()) return
        ensureChannel(context)

        val style = NotificationCompat.InboxStyle()
        events.take(LINES).forEach { style.addLine(line(it)) }
        val total = EventStore.totalCount
        style.setBigContentTitle("Event Inspector · $total events")

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.event_inspector_ic_notification)
            .setContentTitle("$total events")
            .setContentText(line(events.first()))
            .setStyle(style)
            .setOnlyAlertOnce(true)
            .setOngoing(false)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openIntent(context))
            .addAction(0, "Clear", clearIntent(context))
            .build()
        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }

    private fun line(event: InspectorEvent): String {
        val prefix = if (event.type == EventType.USER_PROPERTY) "prop " else ""
        return "${timeFormat.format(Date(event.timestamp))} [${event.source}] $prefix${event.name}"
    }

    private fun canNotify(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) return false
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Event Inspector", NotificationManager.IMPORTANCE_LOW).apply {
                description = "Analytics events recorded in debug builds"
                setShowBadge(false)
            }
        )
    }

    private fun openIntent(context: Context): PendingIntent = PendingIntent.getActivity(
        context, 0, EventInspector.getLaunchIntent(context),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun clearIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context, 1, Intent(context, ClearReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
}

internal class ClearReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        EventInspector.clear()
    }
}
