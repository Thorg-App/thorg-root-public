# D06: Integrate with Existing Shutdown Endpoint

## Decision

Hook SSE termination into the existing `AdminController.shutdownServer` endpoint (`anchor_point.SZjln9peuiPkAbMQ2bYLh6iS`).

## Implementation

Before `embeddedServer.stop()`, broadcast a `ServerShuttingDownSseEvent` to all SSE connections:

```kotlin
// In AdminController.shutdownServer - modified shutdown thread
Thread({
  runBlocking {
    try {
      // 1. Broadcast shutdown event to all SSE connections FIRST
      sseConnectionManager.broadcastShutdownEvent(
        ServerShuttingDownSseEvent(
          eventId = sseEventIdFactory.nextId("system"),
          timestampMillis = System.currentTimeMillis(),
          reason = "Server shutdown requested",
          expectedDowntimeMs = null
        )
      )

      // 2. Existing delay - now also gives SSE event time to flush
      val delayBeforeStopMs: Long = 100
      out.info("EmbeddedServer will be stopped in [${delayBeforeStopMs}ms]")
      Thread.sleep(delayBeforeStopMs)

      embeddedServer.stop()
    } catch (e: Exception) {
      // ... existing error handling
    }
  }
}, "AdminControllerSpawnedShutdownThread").apply { isDaemon = true }.start()
```

## Rationale

1. **Single shutdown path**: All graceful shutdowns go through one place
2. **Reuses existing delay**: The 100ms delay already exists for HTTP response flush — SSE events ride along
3. **No new listeners**: Avoids `@PreDestroy` / `ServerShutdownEvent` complexity
4. **Client gets intent**: TypeScript knows shutdown is intentional, not a crash

## Crash Fallback

Crashes won't send the event — client uses heartbeat-based stale detection (60s no-heartbeat threshold) as fallback.
