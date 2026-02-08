package com.thorg.core.shared.sse

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import kotlinx.serialization.json.Json

/** JSON encoder configured to include default values in output. */
private val jsonWithDefaults = Json { encodeDefaults = true }

/**
 * Serialization tests for SseIntegTestEvent.
 *
 * Uses StringSpec (flat structure) for JS target compatibility.
 */
@Suppress("ClassName")
class SseIntegTestEvent__Serialization__Test : StringSpec({

    "eventType SHOULD return SSE_INTEG_TEST_EVENT constant" {
        val event = SseIntegTestEvent(
            eventId = SseEventId(1705555200000L, "ThorgMainWebview", 1L),
            timestampEventCreatedMillis = 1705555200000L,
            payload = "test-payload",
        )

        event.eventType shouldBe SseEventTypes.SSE_INTEG_TEST_EVENT
    }

    "eventType SHOULD equal the string sseIntegTestEvent" {
        val event = SseIntegTestEvent(
            eventId = SseEventId(1705555200000L, "ThorgMainWebview", 1L),
            timestampEventCreatedMillis = 1705555200000L,
            payload = "test-payload",
        )

        event.eventType shouldBe "sseIntegTestEvent"
    }

    "serialization with encodeDefaults SHOULD include eventType field" {
        val event = SseIntegTestEvent(
            eventId = SseEventId(1705555200000L, "ThorgMainWebview", 42L),
            timestampEventCreatedMillis = 1705555200000L,
            payload = "test-payload-123",
        )

        val json = jsonWithDefaults.encodeToString(SseIntegTestEvent.serializer(), event)

        json shouldContain """"eventType":"sseIntegTestEvent""""
        json shouldContain """"payload":"test-payload-123""""
    }

    "serialization round-trip SHOULD preserve all fields" {
        val original = SseIntegTestEvent(
            eventId = SseEventId(1705555200000L, "ThorgMainWebview", 42L),
            timestampEventCreatedMillis = 1705555200000L,
            payload = "test-payload-456",
        )

        val json = jsonWithDefaults.encodeToString(SseIntegTestEvent.serializer(), original)
        val decoded = jsonWithDefaults.decodeFromString(SseIntegTestEvent.serializer(), json)

        decoded shouldBe original
    }

    "serialization SHOULD handle empty payload" {
        val event = SseIntegTestEvent(
            eventId = SseEventId(1705555200000L, "ThorgMainWebview", 42L),
            timestampEventCreatedMillis = 1705555200000L,
            payload = "",
        )

        val json = jsonWithDefaults.encodeToString(SseIntegTestEvent.serializer(), event)
        val decoded = jsonWithDefaults.decodeFromString(SseIntegTestEvent.serializer(), json)

        decoded.payload shouldBe ""
    }
})
