package com.utkuglsvn.eventinspector.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.utkuglsvn.eventinspector.EventInspector
import com.utkuglsvn.eventinspector.internal.EventStore
import com.utkuglsvn.eventinspector.internal.EventType
import com.utkuglsvn.eventinspector.internal.InspectorEvent
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal class EventInspectorActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val dark = isSystemInDarkTheme()
            MaterialTheme(colorScheme = if (dark) darkColorScheme() else lightColorScheme()) {
                InspectorApp(onClose = ::finish)
            }
        }
    }
}

private val timeFormat = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)

@Composable
private fun InspectorApp(onClose: () -> Unit) {
    val events by EventStore.events.collectAsStateWithLifecycle()
    var selectedId by rememberSaveable { mutableStateOf<Long?>(null) }
    val selected = selectedId?.let { id -> events.firstOrNull { it.id == id } }

    if (selected != null) {
        BackHandler { selectedId = null }
        EventDetail(selected, onBack = { selectedId = null })
    } else {
        EventList(events, onSelect = { selectedId = it.id }, onClose = onClose)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EventList(
    events: List<InspectorEvent>,
    onSelect: (InspectorEvent) -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    var query by rememberSaveable { mutableStateOf("") }
    var source by rememberSaveable { mutableStateOf<String?>(null) }
    val sources = remember(events) { events.map { it.source }.distinct().sorted() }
    val filtered = events.filter { event ->
        (source == null || event.source == source) &&
            (query.isBlank() || event.name.contains(query, ignoreCase = true) ||
                event.params.any { it.key.contains(query, true) || it.value.contains(query, true) })
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Events (${filtered.size})") },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Close")
                    }
                },
                actions = {
                    IconButton(onClick = { share(context, filtered) }, enabled = filtered.isNotEmpty()) {
                        Icon(Icons.Filled.Share, contentDescription = "Share")
                    }
                    IconButton(onClick = { EventInspector.clear() }, enabled = events.isNotEmpty()) {
                        Icon(Icons.Filled.Delete, contentDescription = "Clear all")
                    }
                },
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                placeholder = { Text("Search name, key or value") },
                singleLine = true,
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Filled.Clear, contentDescription = "Clear search")
                        }
                    }
                },
            )
            if (sources.size > 1) {
                Row(
                    Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(selected = source == null, onClick = { source = null }, label = { Text("All") })
                    sources.forEach { s ->
                        FilterChip(
                            selected = source == s,
                            onClick = { source = if (source == s) null else s },
                            label = { Text(s) },
                        )
                    }
                }
            }
            if (filtered.isEmpty()) {
                Text(
                    if (events.isEmpty()) "No events yet." else "No events match.",
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            LazyColumn(contentPadding = PaddingValues(bottom = 16.dp)) {
                items(filtered, key = { it.id }) { event ->
                    EventRow(event, onClick = { onSelect(event) })
                    HorizontalDivider()
                }
            }
        }
    }
}

@Composable
private fun EventRow(event: InspectorEvent, onClick: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                event.source,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            if (event.type == EventType.USER_PROPERTY) {
                Spacer(Modifier.width(6.dp))
                Text("user property", style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.tertiary)
            }
            Spacer(Modifier.weight(1f))
            Text(timeFormat.format(Date(event.timestamp)), style = MaterialTheme.typography.labelSmall)
        }
        Text(
            event.name,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (event.params.isNotEmpty()) {
            Text(
                event.params.joinToString { "${it.key}=${it.value}" },
                style = MaterialTheme.typography.bodySmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EventDetail(event: InspectorEvent, onBack: () -> Unit) {
    val context = LocalContext.current
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(event.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    TextButton(onClick = { copy(context, event.toText()) }) { Text("Copy") }
                },
            )
        },
    ) { padding ->
        SelectionContainer(Modifier.padding(padding)) {
            LazyColumn(contentPadding = PaddingValues(16.dp)) {
                item {
                    Text("${event.source} · ${if (event.type == EventType.EVENT) "event" else "user property"}",
                        style = MaterialTheme.typography.labelLarge)
                    Text(timeFormat.format(Date(event.timestamp)), style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.padding(8.dp))
                    if (event.params.isEmpty()) Text("No parameters", style = MaterialTheme.typography.bodyMedium)
                }
                items(event.params) { p ->
                    Column(Modifier.padding(vertical = 6.dp)) {
                        Row {
                            Text(p.key, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                            Spacer(Modifier.width(6.dp))
                            Text(p.type, style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(p.value, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodyMedium)
                    }
                    HorizontalDivider()
                }
            }
        }
    }
}

private fun InspectorEvent.toText(): String = buildString {
    append(timeFormat.format(Date(timestamp))).append(" [").append(source).append("] ")
    if (type == EventType.USER_PROPERTY) append("user property ")
    append(name)
    params.forEach { append("\n  ").append(it.key).append(" = ").append(it.value) }
}

private fun copy(context: Context, text: String) {
    val clipboard = context.getSystemService(ClipboardManager::class.java) ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText("event", text))
    Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show()
}

private fun share(context: Context, events: List<InspectorEvent>) {
    val text = events.joinToString("\n\n") { it.toText() }
    val intent = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    context.startActivity(Intent.createChooser(intent, "Share events"))
}
