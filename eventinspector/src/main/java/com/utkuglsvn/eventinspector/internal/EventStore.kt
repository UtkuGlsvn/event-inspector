package com.utkuglsvn.eventinspector.internal

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicLong

internal enum class EventType { EVENT, USER_PROPERTY }

internal data class Param(val key: String, val value: String, val type: String)

internal data class InspectorEvent(
    val id: Long,
    val timestamp: Long,
    val source: String,
    val name: String,
    val type: EventType,
    val params: List<Param>,
)

/** In-memory ring buffer, newest first. */
internal object EventStore {
    const val DEFAULT_MAX_EVENTS = 500

    private val nextId = AtomicLong(1)
    private val _events = MutableStateFlow<List<InspectorEvent>>(emptyList())
    val events: StateFlow<List<InspectorEvent>> = _events.asStateFlow()

    /** Total recorded since the last clear, including events dropped by the cap. */
    @Volatile
    var totalCount: Long = 0
        private set

    @Volatile
    var maxEvents: Int = DEFAULT_MAX_EVENTS
        set(value) {
            field = value.coerceAtLeast(1)
            synchronized(this) { _events.value = _events.value.take(field) }
        }

    var clock: () -> Long = System::currentTimeMillis

    fun add(source: String, name: String, type: EventType, params: List<Param>): InspectorEvent {
        val event = InspectorEvent(nextId.getAndIncrement(), clock(), source, name, type, params)
        synchronized(this) {
            _events.value = (listOf(event) + _events.value).take(maxEvents)
            totalCount++
        }
        return event
    }

    fun find(id: Long): InspectorEvent? = _events.value.firstOrNull { it.id == id }

    fun clear() {
        synchronized(this) {
            _events.value = emptyList()
            totalCount = 0
        }
    }
}

internal fun Map<String, Any?>.toParams(): List<Param> = map { (key, value) -> param(key, value) }

internal fun param(key: String, value: Any?): Param = Param(key, stringify(value), typeName(value))

internal fun stringify(value: Any?): String = when (value) {
    null -> "null"
    is Array<*> -> value.joinToString(prefix = "[", postfix = "]") { stringify(it) }
    is IntArray -> value.joinToString(prefix = "[", postfix = "]")
    is LongArray -> value.joinToString(prefix = "[", postfix = "]")
    is DoubleArray -> value.joinToString(prefix = "[", postfix = "]")
    is FloatArray -> value.joinToString(prefix = "[", postfix = "]")
    is BooleanArray -> value.joinToString(prefix = "[", postfix = "]")
    is Iterable<*> -> value.joinToString(prefix = "[", postfix = "]") { stringify(it) }
    is Map<*, *> -> value.entries.joinToString(prefix = "{", postfix = "}") { "${it.key}=${stringify(it.value)}" }
    else -> value.toString()
}

internal fun typeName(value: Any?): String = when (value) {
    null -> "null"
    is Array<*> -> "Array"
    is Iterable<*> -> "List"
    is Map<*, *> -> "Map"
    else -> value::class.java.simpleName
}
