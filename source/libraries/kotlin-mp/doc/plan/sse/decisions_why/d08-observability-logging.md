# D08: Logging Sufficient for Observability

## Decision

Start with **structured logging only**—no Micrometer metrics or custom counters.

## Logged Events

| Event | Description |
|-------|-------------|
| `sse_connection_opened` | New SSE connection established |
| `sse_connection_closed` | Connection closed (normal or error) |
| `sse_event_dropped` | Event could not be delivered (backpressure) |
| `sse_stream_started` | Stream began |
| `sse_stream_completed` | Stream ended normally |

## Rationale

1. **Localhost single-client**: Simple scenario doesn't warrant metrics infrastructure
2. **Logs queryable**: Can grep/jq logs if analysis needed
3. **YAGNI**: Add metrics later if monitoring needs arise

## Optional ValTypes

For better log analysis, consider adding:

```kotlin
// In ValType.kt
SSE_CONNECTION_ID(UserSpecificity.USER_AGNOSTIC_UNLESS_MANUALLY_OVERWRITTEN, String::class),
SSE_EVENT_COUNT(UserSpecificity.USER_AGNOSTIC, Int::class),
SSE_STREAM_DURATION_MS(UserSpecificity.USER_AGNOSTIC, Long::class),
```
