# Phase 2: Event Type Design

## Objective

Define SSE event types in Kotlin with automatic TypeScript generation via Kotlin/JS.

## Related Decisions

- [d04-event-routing-strategy](../../decisions_why/d04-event-routing-strategy.md)

## Design Goals

1. **Single source of truth**: Event types defined in Kotlin, exported to TypeScript via Kotlin/JS
2. **Compile-time safety**: Type mismatches caught at build time, not runtime
3. **Minimal boilerplate**: Leverage Kotlin/JS `@OmniExport` for automatic TypeScript generation

## Tasks

### 2.1 Create Event Type Location

SSE event types live in `thorgCoreShared` (Kotlin Multiplatform with JS target):

```
thorgCoreShared/
└── src/commonMain/kotlin/com/thorg/core/shared/sse/
    ├── SseEvent.kt           # Sealed interface + base fields
    ├── SseEventTypes.kt      # Discriminator constants
    ├── SseEventId.kt         # Structured event ID
    └── events/
        └── NoteInFocusSseEvent.kt  # Concrete event types
```

### 2.2 Base Interface

```kotlin
// SseEvent.kt
package com.thorg.core.shared.sse

import asgard.core.shared.annotation.OmniExport

@OmniExport
sealed interface SseEvent {
    val eventId: SseEventId
    val timestampMillis: Long
    val eventType: String
}
```

### 2.3 Event Type Constants

```kotlin
// SseEventTypes.kt
package com.thorg.core.shared.sse

import asgard.core.shared.annotation.OmniExport

@OmniExport
object SseEventTypes {
    const val NOTE_IN_FOCUS = "noteInFocus"
    // Add new event types here
}
```

### 2.4 Structured Event ID

```kotlin
// SseEventId.kt
package com.thorg.core.shared.sse

import asgard.core.shared.annotation.OmniExport
import kotlinx.serialization.Serializable

@OmniExport
@Serializable
data class SseEventId(
    val serverStartTimeMillis: Long,  // Set once at server startup
    val streamName: String,           // e.g., "thorg-main-view"
    val sequenceNum: Long,            // Atomic counter per stream
) {
    /** Human-readable format for logs/debugging */
    override fun toString(): String = "$serverStartTimeMillis:$streamName:$sequenceNum"
}
```

**Event ID Properties:**

| Property | Purpose |
|----------|---------|
| `serverStartTimeMillis` | Uniqueness across server restarts |
| `streamName` | Per-stream ordering, no cross-stream ID clashes |
| `sequenceNum` | Monotonic within stream, enables `Last-Event-ID` replay |

### 2.5 Concrete Event Types

```kotlin
// events/NoteInFocusSseEvent.kt
package com.thorg.core.shared.sse.events

import asgard.core.shared.annotation.OmniExport
import com.thorg.core.shared.sse.SseEvent
import com.thorg.core.shared.sse.SseEventId
import com.thorg.core.shared.sse.SseEventTypes

@OmniExport
data class NoteInFocusSseEvent(
    override val eventId: SseEventId,
    override val timestampMillis: Long,
    /** The newly focused note ID (maps from FocusedNoteChangedEvent.newNoteId) */
    val noteId: String,
    /** The previously focused note ID, or null */
    val previousNoteId: String?,
) : SseEvent {
    override val eventType: String = SseEventTypes.NOTE_IN_FOCUS
}
```

### 2.6 SseStreamId Enum

```kotlin
/**
 * Identifies an SSE stream endpoint.
 * Used by listeners to identify themselves and for logging/debugging.
 */
enum class SseStreamId {
  /** Main Thorg webview (note tree, metadata panel) */
  ThorgMainWebview,

  /** VSCode extension host */
  ThorgExtHost,
}
```

### 2.7 Event ID Factory (Server-Side)

```kotlin
// SseEventIdFactory.kt
package com.thorg.core.sse

import com.thorg.core.shared.sse.SseEventId
import jakarta.inject.Singleton
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

@Singleton
class SseEventIdFactory(
    private val serverStartTimeMillis: Long = System.currentTimeMillis()
) {
    private val counters = ConcurrentHashMap<String, AtomicLong>()

    fun nextId(streamName: String): SseEventId = SseEventId(
        serverStartTimeMillis = serverStartTimeMillis,
        streamName = streamName,
        sequenceNum = counters
            .computeIfAbsent(streamName) { AtomicLong(0) }
            .incrementAndGet()
    )
}
```

## TypeScript Generation

Kotlin/JS with `@OmniExport` generates TypeScript declarations automatically in `build/js/packages/ThorgKotlinMP-thorgCoreShared/kotlin/`.

## Adding New Event Types

1. **Kotlin side** (compile-time enforced):
   - Add constant to `SseEventTypes`
   - Create new data class implementing `SseEvent`
   - Mark with `@OmniExport`

2. **TypeScript side** (manual update required):
   - Add handler to `SseEventHandlers` type
   - TypeScript compiler catches type mismatches

## Acceptance Criteria

- [ ] `SseEvent` sealed interface defined
- [ ] `SseEventTypes` constants defined
- [ ] `SseEventId` structured ID defined
- [ ] `NoteInFocusSseEvent` implemented
- [ ] `SseEventIdFactory` implemented
- [ ] Kotlin/JS build generates TypeScript declarations
