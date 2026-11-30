package com.utkuglsvn.eventinspector

import android.content.Context
import android.content.Intent
import android.os.Bundle

/** No-op twin of the debug artifact. Same API, does nothing. */
@Suppress("UNUSED_PARAMETER")
object EventInspector {

    object Source {
        const val FIREBASE = "Firebase"
        const val BRAZE = "Braze"
        const val ADJUST = "Adjust"
        const val FACEBOOK = "Facebook"
        const val REVENUECAT = "RevenueCat"
    }

    @JvmStatic
    val isEnabled: Boolean = false

    @JvmStatic
    @JvmOverloads
    fun configure(
        maxEvents: Int = 500,
        showNotification: Boolean = true,
        logToLogcat: Boolean = false,
    ) = Unit

    @JvmStatic
    @JvmOverloads
    fun log(source: String, name: String, params: Map<String, Any?> = emptyMap()) = Unit

    @JvmStatic
    fun log(source: String, name: String, params: Bundle?) = Unit

    @JvmStatic
    fun logUserProperty(source: String, key: String, value: Any?) = Unit

    @JvmStatic
    fun clear() = Unit

    @JvmStatic
    fun getLaunchIntent(context: Context): Intent = Intent()
}
