# Private Context: Init Error Notification

## Analysis Notes

### Why NOT to use WorkspaceStateMarker for error

The user suggested adding error state to `WorkspaceStateMarker`, but this is problematic:

1. **Semantic mismatch**: `AchievedWorkspaceStates` with `markers: Set<WorkspaceStateMarker>` semantically represents "states the workspace has achieved". An error is NOT an achieved state - it's a failure condition.

2. **Mixed concerns**: Mixing success markers with error markers in the same collection violates SRP. Client code would need to filter/check for error differently than success states.

3. **Compile-time principle**: Adding an error enum value means any `when` expressions on `WorkspaceStateMarker` would need to handle it, even if irrelevant to the context (e.g., state transitions).

### Why InitializationTracker is the right place

1. **Responsibility alignment**: `InitializationTracker` already tracks initialization completion (flags). Tracking initialization failure is a natural extension.

2. **Already used by Initializer**: `Initializer` already has `initializationTracker` as a dependency and calls `markFlagAsComplete()`. Adding `markInitializationFailed()` follows the same pattern.

3. **Clear lifecycle**: Error is set once during initialization and never changes. `InitializationTracker` has this same lifecycle pattern.

### Why expose via ThorgKernel

1. **`PingController` has `ThorgKernel`**: Direct dependency is already there.

2. **Initialization is kernel-level**: The error occurs during kernel initialization, not workspace-level operations.

3. **Avoid polluting Workspace**: `Workspace` is focused on workspace data (notes, vaults, states). Initialization errors are infrastructure concerns.

### Thread Safety Consideration

`InitializationTrackerImpl` currently uses `SyncFlags` for thread-safe flag management. For the error, we have two options:

1. **Simple `@Volatile`**: Since error is write-once, read-many, `@Volatile` is sufficient.

2. **AtomicReference**: More explicit thread-safe container.

Recommend `@Volatile` for simplicity - the write-once pattern doesn't need CAS operations.

### Test Strategy

Existing test: `ThorgKernelImplNotParserThrowsIntegTest`
- Already tests that `InstantiationErrorEvent` is received
- Should be extended to verify `PingResponse.initializationError` is populated
- Should verify `isReadyForVSC` remains `false` when error occurs

New unit tests needed:
- `InitializationTrackerImpl` error tracking methods
- `PingResponse` serialization with error field

## Alternative Considered: Event Listener in PingController

Could have `PingController` register as `EventListener` for `InstantiationError`:

```kotlin
@Controller("/ping")
class PingController(...) : EventListener {
  private var initError: SerializableThrowable? = null
  
  override val eventTypes = setOf(EventType.InstantiationError)
  override val eventHandler: suspend (Event) -> Unit = { event ->
    initError = event.toInstantiationErrorEvent().error
  }
}
```

**Why rejected**:
- Violates SRP - controller shouldn't be an event listener
- Requires controller registration with EventSystem (lifecycle complexity)
- Error state belongs in core, not server layer

## Code Snippets for Implementation

### InitializationTracker.kt additions
```kotlin
/** Mark initialization as failed with the given error. */
suspend fun markInitializationFailed(error: SerializableThrowable)

/** Get initialization error if one occurred, null otherwise. */
suspend fun getInitializationError(): SerializableThrowable?
```

### InitializationTrackerImpl.kt additions
```kotlin
@Volatile
private var initializationError: SerializableThrowable? = null

override suspend fun markInitializationFailed(error: SerializableThrowable) {
  initializationError = error
  out.error("Initialization failed", Val(error.message, ValType.ERROR_MESSAGE))
}

override suspend fun getInitializationError(): SerializableThrowable? = initializationError
```

### Initializer.kt modification
```kotlin
} catch (exc: Exception) {
  out.fatal("Initializer Failed to initialize ThorgKernel", Val(exc, ValType.THROWABLE_KT))

  val serializableError = InstantiationException(
    MessageWithValues("Failed to instantiate ThorgKernel"),
    exc,
  ).toSerializableThrowable()
  
  initializationTracker.markInitializationFailed(serializableError)  // ADD THIS LINE
  
  eventSystem.enqueueEventForEmission(InstantiationErrorEvent(serializableError))
}
```

### ThorgKernel.kt addition
```kotlin
/** Get the initialization tracker for checking initialization status/errors. */
fun initializationTracker(): InitializationTracker
```

### PingResponse modification
```kotlin
@Serdeable
data class PingResponse(
  val status: String,
  val workspacePath: String,
  val achievedStates: List<WorkspaceStateMarker>,
  val isReadyForVSC: Boolean,
  val initializationError: SerializableThrowable? = null,
) {
  companion object {
    suspend fun forWorkspace(
      workspace: Workspace,
      initTracker: InitializationTracker,
    ): PingResponse {
      val achievedStates = workspace.achievedStates().markers.toList()
      val initError = initTracker.getInitializationError()

      return PingResponse(
        status = if (initError != null) "error" else "healthy",
        workspacePath = workspace.directoryWorkspace.path.absoluteNormalizedPathStr,
        achievedStates = achievedStates,
        isReadyForVSC = initError == null &&
          achievedStates.contains(WorkspaceStateMarker.SearchIsReady) &&
          achievedStates.contains(WorkspaceStateMarker.DirectoriesAreBeingMonitored),
        initializationError = initError,
      )
    }
  }
}
```

### PingController modification
```kotlin
@Get(produces = [MediaType.APPLICATION_JSON])
suspend fun index(): PingResponse = withRequestContext(out) {
  forWorkspace(
    this.thorgKernel.workspace(),
    this.thorgKernel.initializationTracker()
  )
}
```
