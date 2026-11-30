package com.utkuglsvn.eventinspector

import android.content.Context
import android.content.Intent
import android.os.Bundle
import com.utkuglsvn.eventinspector.internal.BundleConverter
import com.utkuglsvn.eventinspector.internal.EventStore
import com.utkuglsvn.eventinspector.internal.EventType
import com.utkuglsvn.eventinspector.internal.InspectorEvent
import com.utkuglsvn.eventinspector.internal.InspectorNotification
import com.utkuglsvn.eventinspector.internal.Param
import com.utkuglsvn.eventinspector.internal.toParams
import com.utkuglsvn.eventinspector.ui.EventInspectorActivity

/**
 * Records analytics events in memory and shows them in a notification and a list screen.
 *
 * Add this artifact with `debugImplementation` and `eventinspector-no-op` with
 * `releaseImplementation`. Both expose the same API, so call sites need no build-type checks.
 */
object EventInspector {

    private const val TAG = "EventInspector"

    /**
     * Suggested source labels. These are plain strings, so you can pass any custom source too:
     * `EventInspector.log("MyBackend", "signup_completed")`.
     */
    object Source {
        const val FIREBASE = "Firebase"
        const val BRAZE = "Braze"
        const val ADJUST = "Adjust"
        const val FACEBOOK = "Facebook"
        const val REVENUECAT = "RevenueCat"
    }

    /** True in this artifact, false in the no-op one. */
    @JvmStatic
    val isEnabled: Boolean = true

    @Volatile
    internal var showNotification: Boolean = true
        private set

    @Volatile
    internal var logToLogcat: Boolean = false
        private set

    /**
     * @param maxEvents how many events to keep; the oldest are dropped first.
     * @param showNotification whether to post the summary notification.
     * @param logToLogcat whether to also print each event to Logcat under the `EventInspector` tag.
     */
    @JvmStatic
    @JvmOverloads
    fun configure(
        maxEvents: Int = EventStore.DEFAULT_MAX_EVENTS,
        showNotification: Boolean = true,
        logToLogcat: Boolean = false,
    ) {
        EventStore.maxEvents = maxEvents
        this.showNotification = showNotification
        this.logToLogcat = logToLogcat
        if (!showNotification) InspectorNotification.cancel()
    }

    @JvmStatic
    @JvmOverloads
    fun log(source: String, name: String, params: Map<String, Any?> = emptyMap()) {
        record(source, name, EventType.EVENT, params.toParams())
    }

    @JvmStatic
    fun log(source: String, name: String, params: Bundle?) {
        record(source, name, EventType.EVENT, BundleConverter.convert(params))
    }

    @JvmStatic
    fun logUserProperty(source: String, key: String, value: Any?) {
        record(source, key, EventType.USER_PROPERTY, mapOf("value" to value).toParams())
    }

    @JvmStatic
    fun clear() {
        EventStore.clear()
        InspectorNotification.cancel()
    }

    @JvmStatic
    fun getLaunchIntent(context: Context): Intent =
        Intent(context, EventInspectorActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    private fun record(source: String, name: String, type: EventType, params: List<Param>) {
        try {
            val event = EventStore.add(source, name, type, params)
            if (logToLogcat) android.util.Log.d(TAG, logLine(event))
            if (showNotification) InspectorNotification.onEvent(event)
        } catch (t: Throwable) {
            // A debug tool must never crash the host app.
        }
    }

    private fun logLine(event: InspectorEvent): String = buildString {
        append('[').append(event.source).append("] ")
        if (event.type == EventType.USER_PROPERTY) append("prop ")
        append(event.name)
        if (event.params.isNotEmpty()) {
            append(event.params.joinToString(prefix = " {", postfix = "}") { "${it.key}=${it.value}" })
        }
    }
}
