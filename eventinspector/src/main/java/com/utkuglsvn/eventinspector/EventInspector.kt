package com.utkuglsvn.eventinspector

import android.content.Context
import android.content.Intent
import android.os.Bundle
import com.utkuglsvn.eventinspector.internal.BundleConverter
import com.utkuglsvn.eventinspector.internal.EventStore
import com.utkuglsvn.eventinspector.internal.EventType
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

    /** Suggested source labels. Any string works. */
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

    /**
     * @param maxEvents how many events to keep; the oldest are dropped first.
     * @param showNotification whether to post the summary notification.
     */
    @JvmStatic
    @JvmOverloads
    fun configure(maxEvents: Int = EventStore.DEFAULT_MAX_EVENTS, showNotification: Boolean = true) {
        EventStore.maxEvents = maxEvents
        this.showNotification = showNotification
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
            if (showNotification) InspectorNotification.onEvent(event)
        } catch (t: Throwable) {
            // A debug tool must never crash the host app.
        }
    }
}
