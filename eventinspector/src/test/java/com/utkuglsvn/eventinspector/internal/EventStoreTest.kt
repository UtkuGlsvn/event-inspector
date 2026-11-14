package com.utkuglsvn.eventinspector.internal

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class EventStoreTest {

    @Before
    fun setUp() {
        EventStore.clear()
        EventStore.maxEvents = EventStore.DEFAULT_MAX_EVENTS
    }

    @After
    fun tearDown() {
        EventStore.clear()
        EventStore.maxEvents = EventStore.DEFAULT_MAX_EVENTS
    }

    @Test
    fun newestEventComesFirst() {
        EventStore.add("Firebase", "first", EventType.EVENT, emptyList())
        EventStore.add("Braze", "second", EventType.EVENT, emptyList())

        assertEquals(listOf("second", "first"), EventStore.events.value.map { it.name })
    }

    @Test
    fun dropsOldestBeyondCapButKeepsTotal() {
        EventStore.maxEvents = 3
        repeat(5) { EventStore.add("Firebase", "e$it", EventType.EVENT, emptyList()) }

        assertEquals(listOf("e4", "e3", "e2"), EventStore.events.value.map { it.name })
        assertEquals(5L, EventStore.totalCount)
    }

    @Test
    fun loweringCapTrimsExistingEvents() {
        repeat(4) { EventStore.add("Firebase", "e$it", EventType.EVENT, emptyList()) }
        EventStore.maxEvents = 2

        assertEquals(listOf("e3", "e2"), EventStore.events.value.map { it.name })
    }

    @Test
    fun clearResetsEventsAndTotal() {
        EventStore.add("Firebase", "e", EventType.EVENT, emptyList())
        EventStore.clear()

        assertEquals(0, EventStore.events.value.size)
        assertEquals(0L, EventStore.totalCount)
    }

    @Test
    fun paramsAreStringifiedWithTypes() {
        val params = mapOf<String, Any?>(
            "price" to 9.99,
            "ids" to intArrayOf(1, 2),
            "tags" to listOf("a", "b"),
            "missing" to null,
        ).toParams()

        assertEquals(
            listOf(
                Param("price", "9.99", "Double"),
                Param("ids", "[1, 2]", "int[]"),
                Param("tags", "[a, b]", "List"),
                Param("missing", "null", "null"),
            ),
            params,
        )
    }
}
