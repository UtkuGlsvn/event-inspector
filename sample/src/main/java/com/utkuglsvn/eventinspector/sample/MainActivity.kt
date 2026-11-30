package com.utkuglsvn.eventinspector.sample

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.utkuglsvn.eventinspector.EventInspector
import com.utkuglsvn.eventinspector.EventInspector.Source

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 0)
        }
        // Mirror every event to Logcat too (tag: EventInspector).
        EventInspector.configure(logToLogcat = true)
        setContent {
            MaterialTheme {
                Column(
                    Modifier.fillMaxSize().padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text("Inspector enabled: ${EventInspector.isEnabled}")
                    Button(onClick = { logFirebasePurchase() }) { Text("Firebase purchase (Bundle)") }
                    Button(onClick = {
                        EventInspector.log(Source.BRAZE, "paywall_viewed", mapOf("placement" to "home", "variant" to 2))
                    }) { Text("Braze event (Map)") }
                    Button(onClick = { EventInspector.log(Source.ADJUST, "abc123") }) { Text("Adjust token") }
                    Button(onClick = {
                        // source is a plain String, so any custom label works.
                        EventInspector.log("MyBackend", "signup_completed", mapOf("method" to "email"))
                    }) { Text("Custom source (String)") }
                    Button(onClick = {
                        EventInspector.logUserProperty(Source.FIREBASE, "zodiac_sign", "leo")
                    }) { Text("User property") }
                    Button(onClick = {
                        repeat(50) { EventInspector.log(Source.FIREBASE, "burst_$it", mapOf("i" to it)) }
                    }) { Text("Burst of 50") }
                    OutlinedButton(onClick = { startActivity(EventInspector.getLaunchIntent(this@MainActivity)) }) {
                        Text("Open inspector")
                    }
                }
            }
        }
    }

    private fun logFirebasePurchase() {
        val item = Bundle().apply {
            putString("item_id", "credits_100")
            putDouble("price", 4.99)
        }
        val params = Bundle().apply {
            putString("currency", "USD")
            putDouble("value", 4.99)
            putParcelableArray("items", arrayOf(item))
        }
        EventInspector.log(Source.FIREBASE, "purchase", params)
    }
}
