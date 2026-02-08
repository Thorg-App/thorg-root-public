package com.thorg.core.shared.sse

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import kotlinx.serialization.json.Json

/**
 * Tests for SseEventId.
 *
 * Uses StringSpec (flat structure) for JS target compatibility.
 */
@Suppress("ClassName")
class SseEventId__toString__Test : StringSpec({

    "toString SHOULD produce format serverStartTimeMillis:streamName:sequenceNum" {
        val eventId = SseEventId(
            serverStartTimeMillis = 1705555200000L,
            streamName = "ThorgMainWebview",
            sequenceNum = 42L,
        )

        eventId.toString() shouldBe "1705555200000:ThorgMainWebview:42"
    }

    "toString SHOULD handle zero sequence number" {
        val eventId = SseEventId(
            serverStartTimeMillis = 1705555200000L,
            streamName = "ThorgExtHost",
            sequenceNum = 0L,
        )

        eventId.toString() shouldBe "1705555200000:ThorgExtHost:0"
    }
})

@Suppress("ClassName")
class SseEventId__serialization__Test : StringSpec({

    "serialization round-trip SHOULD preserve all fields" {
        val original = SseEventId(
            serverStartTimeMillis = 1705555200000L,
            streamName = "ThorgMainWebview",
            sequenceNum = 42L,
        )

        val json = Json.encodeToString(SseEventId.serializer(), original)
        val decoded = Json.decodeFromString(SseEventId.serializer(), json)

        decoded shouldBe original
    }

    "serialization SHOULD produce expected JSON format" {
        val eventId = SseEventId(
            serverStartTimeMillis = 1705555200000L,
            streamName = "ThorgMainWebview",
            sequenceNum = 42L,
        )

        val json = Json.encodeToString(SseEventId.serializer(), eventId)

        json shouldBe """{"serverStartTimeMillis":1705555200000,"streamName":"ThorgMainWebview","sequenceNum":42}"""
    }
})
