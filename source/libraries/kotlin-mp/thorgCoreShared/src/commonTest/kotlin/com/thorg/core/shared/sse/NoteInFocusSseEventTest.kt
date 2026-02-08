package com.thorg.core.shared.sse

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import kotlinx.serialization.json.Json

/** JSON encoder configured to include default values in output. */
private val jsonWithDefaults = Json { encodeDefaults = true }

/**
 * Tests for NoteInFocusSseEvent.
 *
 * Uses StringSpec (flat structure) for JS target compatibility.
 */
@Suppress("ClassName")
class NoteInFocusSseEvent__eventType__Test : StringSpec({

    "eventType SHOULD return NOTE_IN_FOCUS constant" {
        val event = NoteInFocusSseEvent(
            eventId = SseEventId(1705555200000L, "ThorgMainWebview", 1L),
            timestampEventCreatedMillis = 1705555200000L,
            noteId = "note-123",
            previousNoteId = null,
        )

        event.eventType shouldBe SseEventTypes.NOTE_IN_FOCUS
    }

    "eventType SHOULD equal the string noteInFocus" {
        val event = NoteInFocusSseEvent(
            eventId = SseEventId(1705555200000L, "ThorgMainWebview", 1L),
            timestampEventCreatedMillis = 1705555200000L,
            noteId = "note-123",
            previousNoteId = "note-456",
        )

        event.eventType shouldBe "noteInFocus"
    }
})

@Suppress("ClassName")
class NoteInFocusSseEvent__previousNoteId__Test : StringSpec({

    "previousNoteId SHOULD be nullable and accept null" {
        val event = NoteInFocusSseEvent(
            eventId = SseEventId(1705555200000L, "ThorgMainWebview", 1L),
            timestampEventCreatedMillis = 1705555200000L,
            noteId = "note-123",
            previousNoteId = null,
        )

        event.previousNoteId shouldBe null
    }

    "previousNoteId SHOULD accept non-null value" {
        val event = NoteInFocusSseEvent(
            eventId = SseEventId(1705555200000L, "ThorgMainWebview", 1L),
            timestampEventCreatedMillis = 1705555200000L,
            noteId = "note-123",
            previousNoteId = "note-456",
        )

        event.previousNoteId shouldBe "note-456"
    }
})

@Suppress("ClassName")
class NoteInFocusSseEvent__serialization__Test : StringSpec({

    "serialization with encodeDefaults SHOULD include eventType field" {
        val event = NoteInFocusSseEvent(
            eventId = SseEventId(1705555200000L, "ThorgMainWebview", 42L),
            timestampEventCreatedMillis = 1705555200000L,
            noteId = "note-123",
            previousNoteId = "note-456",
        )

        val json = jsonWithDefaults.encodeToString(NoteInFocusSseEvent.serializer(), event)

        json shouldContain """"eventType":"noteInFocus""""
        json shouldContain """"noteId":"note-123""""
        json shouldContain """"previousNoteId":"note-456""""
    }

    "serialization round-trip SHOULD preserve all fields" {
        val original = NoteInFocusSseEvent(
            eventId = SseEventId(1705555200000L, "ThorgMainWebview", 42L),
            timestampEventCreatedMillis = 1705555200000L,
            noteId = "note-123",
            previousNoteId = "note-456",
        )

        val json = jsonWithDefaults.encodeToString(NoteInFocusSseEvent.serializer(), original)
        val decoded = jsonWithDefaults.decodeFromString(NoteInFocusSseEvent.serializer(), json)

        decoded shouldBe original
    }

    "serialization SHOULD handle null previousNoteId" {
        val event = NoteInFocusSseEvent(
            eventId = SseEventId(1705555200000L, "ThorgMainWebview", 42L),
            timestampEventCreatedMillis = 1705555200000L,
            noteId = "note-123",
            previousNoteId = null,
        )

        val json = jsonWithDefaults.encodeToString(NoteInFocusSseEvent.serializer(), event)

        json shouldContain """"noteId":"note-123""""
        json shouldContain """"previousNoteId":null"""
        json shouldContain """"eventType":"noteInFocus""""
    }
})
