# Public Context: Init Error Notification

## Summary

Design a mechanism to notify VSCode client when server initialization fails. Currently the client polls `/ping` indefinitely when init fails because there's no error indication.

## Recommended Approach

**Extend InitializationTracker + Add error field to PingResponse**

Key decisions:
1. Do NOT add error state to `WorkspaceStateMarker` enum - it semantically tracks "achieved positive states", not errors
2. Track error in `InitializationTracker` which already handles initialization completion
3. Expose via `PingResponse.initializationError: SerializableThrowable?` for clear API

## Key Files

| File | Change |
|------|--------|
| `thorgCore/.../init_tracking/InitializationTracker.kt` | Add `markInitializationFailed()`, `getInitializationError()` |
| `thorgCore/.../init_tracking/InitializationTrackerImpl.kt` | Implement error storage |
| `thorgCore/.../impl/Initializer.kt` | Call `markInitializationFailed()` in catch block |
| `thorgCore/.../ThorgKernel.kt` | Add `initializationTracker()` accessor |
| `kotlin-jvm/.../PingController.kt` | Add `initializationError` to `PingResponse` |

## API Contract

```json
{
  "status": "error",
  "workspacePath": "/path/to/workspace",
  "achievedStates": [...],
  "isReadyForVSC": false,
  "initializationError": {
    "class": "com.thorg.core.exceptions.InstantiationException",
    "message": "Failed to instantiate ThorgKernel",
    "stackTrace": "...",
    "values": [...]
  }
}
```

## Client Logic

```typescript
const response = await fetch('/ping');
const data = await response.json();

if (data.initializationError) {
  // Show error to user, stop polling
  showInitializationError(data.initializationError);
} else if (data.isReadyForVSC) {
  // Server ready, proceed
} else {
  // Still initializing, continue polling
}
```
