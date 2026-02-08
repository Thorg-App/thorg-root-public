package com.thorg.core.shared.sse

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import kotlinx.serialization.json.Json

/** JSON encoder configured to include default values in output. */
private val jsonWithDefaults = Json { encodeDefaults = true }

/**
 * Tests for SseErrorEvent.
 *
 * Uses StringSpec (flat structure) for JS target compatibility.
 */
@Suppress("ClassName")
class SseErrorEvent__eventType__Test : StringSpec({

    "eventType SHOULD return ERROR constant" {
        val event = SseErrorEvent(
            eventId = SseEventId(1705555200000L, "ThorgMainWebview", 1L),
            timestampEventCreatedMillis = 1705555200000L,
            code = "stream_error",
            message = "Test error message",
        )

        event.eventType shouldBe SseEventTypes.ERROR
    }

    "eventType SHOULD equal the string error" {
        val event = SseErrorEvent(
            eventId = SseEventId(1705555200000L, "ThorgMainWebview", 1L),
            timestampEventCreatedMillis = 1705555200000L,
            code = "stream_error",
            message = "Test error message",
        )

        event.eventType shouldBe "error"
    }
})

@Suppress("ClassName")
class SseErrorEvent__fields__Test : StringSpec({

    "code SHOULD store the error code" {
        val event = SseErrorEvent(
            eventId = SseEventId(1705555200000L, "ThorgMainWebview", 1L),
            timestampEventCreatedMillis = 1705555200000L,
            code = "broadcast_failed",
            message = "Test error message",
        )

        event.code shouldBe "broadcast_failed"
    }

    "message SHOULD store the error message" {
        val event = SseErrorEvent(
            eventId = SseEventId(1705555200000L, "ThorgMainWebview", 1L),
            timestampEventCreatedMillis = 1705555200000L,
            code = "stream_error",
            message = "Something went wrong",
        )

        event.message shouldBe "Something went wrong"
    }
})

@Suppress("ClassName")
class SseErrorEvent__serialization__Test : StringSpec({

    "serialization with encodeDefaults SHOULD include eventType field" {
        val event = SseErrorEvent(
            eventId = SseEventId(1705555200000L, "ThorgMainWebview", 42L),
            timestampEventCreatedMillis = 1705555200000L,
            code = "stream_error",
            message = "Test error",
        )

        val json = jsonWithDefaults.encodeToString(SseErrorEvent.serializer(), event)

        json shouldContain """"eventType":"error""""
        json shouldContain """"code":"stream_error""""
        json shouldContain """"message":"Test error""""
    }

    "serialization round-trip SHOULD preserve all fields" {
        val original = SseErrorEvent(
            eventId = SseEventId(1705555200000L, "ThorgMainWebview", 42L),
            timestampEventCreatedMillis = 1705555200000L,
            code = "broadcast_failed",
            message = "Failed to broadcast event",
        )

        val json = jsonWithDefaults.encodeToString(SseErrorEvent.serializer(), original)
        val decoded = jsonWithDefaults.decodeFromString(SseErrorEvent.serializer(), json)

        decoded shouldBe original
    }

    "serialization SHOULD handle empty message" {
        val event = SseErrorEvent(
            eventId = SseEventId(1705555200000L, "ThorgMainWebview", 42L),
            timestampEventCreatedMillis = 1705555200000L,
            code = "timeout",
            message = "",
        )

        val json = jsonWithDefaults.encodeToString(SseErrorEvent.serializer(), event)

        json shouldContain """"code":"timeout""""
        json shouldContain """"message":""""
        json shouldContain """"eventType":"error""""
    }
})
