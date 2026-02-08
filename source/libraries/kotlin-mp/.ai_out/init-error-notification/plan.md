# Plan: Init Error Notification for VSCode Client

## Problem Statement

When server initialization fails:
1. The client polls `/ping` endpoint waiting for `isReadyForVSC: true`
2. If initialization fails, `InstantiationErrorEvent` is emitted internally
3. The client has no way to know about this failure - it keeps polling indefinitely

## Solution: Extend InitializationTracker + Add Error to PingResponse

Store the initialization error in `InitializationTracker` and expose it through `PingResponse`.

### Design Rationale

**Why NOT use WorkspaceStateMarker enum:**
- `WorkspaceStateMarker` semantically represents "achieved positive states" not error states
- Adding error to `AchievedWorkspaceStates` is semantically confusing ("achieved" an error?)
- Violates SRP - mixing success states with error states
- Forces client to search through markers list for an error state

**Why InitializationTracker is the right place:**
- Already deals with initialization lifecycle (completion flags)
- Natural fit to also track initialization failure
- `Initializer` already has `initializationTracker` as dependency

**Why expose via ThorgKernel:**
- `ThorgKernelImpl` already has `initializationTracker` as a property (line 52)
- Initialization is kernel-level concern, not workspace-level
- `PingController` already has access to `ThorgKernel`

## Implementation Steps

### Step 1: Extend InitializationTracker Interface

**File**: `thorgCore/src/commonMain/kotlin/com/thorg/core/orchestration/impl/init_tracking/InitializationTracker.kt`

Add two new methods:

```kotlin
interface InitializationTracker {
  // ... existing methods ...

  /** Mark initialization as failed with the given error. */
  suspend fun markInitializationFailed(error: SerializableThrowable)

  /** Get initialization error if one occurred, null otherwise. */
  suspend fun getInitializationError(): SerializableThrowable?
}
```

### Step 2: Implement in InitializationTrackerImpl

**File**: `thorgCore/src/commonMain/kotlin/com/thorg/core/orchestration/impl/init_tracking/InitializationTrackerImpl.kt`

Add error storage with thread-safety:

```kotlin
class InitializationTrackerImpl private constructor(
  outFactory: OutFactory,
) : InitializationTracker {
  private val syncFlags = SyncFlags(outFactory)
  private val out = outFactory.getOutForClass(InitializationTrackerImpl::class)

  // Initialization error state. Written once on failure, read multiple times by ping endpoint.
  // Thread-safe via @Volatile since there's only a single write (no CAS operations needed).
  @Volatile
  private var initializationError: SerializableThrowable? = null

  // ... existing code ...

  override suspend fun markInitializationFailed(error: SerializableThrowable) {
    initializationError = error
    out.error("initialization_failed", Val(error, ValType.THROWABLE_KT))
  }

  override suspend fun getInitializationError(): SerializableThrowable? = initializationError
}
```

**Thread Safety Justification:**
- `@Volatile` ensures memory visibility across threads
- Pattern is single-write (initialization fails at most once), multiple-read (ping endpoint)
- No compound operations needed (no read-modify-write)
- Consistent with `FileChangeEventEmitterImpl.kt:26` and `AbortableHandleImpl.kt:33`

### Step 3: Update Initializer to Mark Error

**File**: `thorgCore/src/commonMain/kotlin/com/thorg/core/orchestration/impl/Initializer.kt`

In the `kickOffInitialBackgroundParsing()` catch block, add call to tracker:

```kotlin
} catch (exc: Exception) {
  out.fatal("Initializer Failed to initialize ThorgKernel", Val(exc, ValType.THROWABLE_KT))

  val serializableError = InstantiationException(
    MessageWithValues("Failed to instantiate ThorgKernel"),
    exc,
  ).toSerializableThrowable()

  // Mark error on tracker for ping endpoint to access
  initializationTracker.markInitializationFailed(serializableError)

  eventSystem.enqueueEventForEmission(
    InstantiationErrorEvent(serializableError),
  )
}
```

### Step 4: Expose InitializationTracker via ThorgKernel

**File**: `thorgCore/src/commonMain/kotlin/com/thorg/core/orchestration/ThorgKernel.kt`

Add property to interface:

```kotlin
interface ThorgKernel : AsgardCloseable, AsgardDebugStateDumpable {
  // ... existing methods ...

  /** The initialization tracker for checking initialization status/errors. */
  val initializationTracker: InitializationTracker
}
```

**File**: `thorgCore/src/commonMain/kotlin/com/thorg/core/orchestration/impl/ThorgKernelImpl.kt`

The property already exists at line 52, just needs to be made `override`:

```kotlin
override val initializationTracker: InitializationTracker
```

### Step 5: Update PingResponse and PingController

**File**: `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/controller/PingController.kt`

Update `PingResponse` with error field:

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
      initializationTracker: InitializationTracker,
    ): PingResponse {
      val achievedStates = workspace.achievedStates().markers.toList()
      val initError = initializationTracker.getInitializationError()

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

Update `PingController.index()`:

```kotlin
@Get(produces = [MediaType.APPLICATION_JSON])
suspend fun index(): PingResponse = withRequestContext(out) {
  forWorkspace(
    this.thorgKernel.workspace(),
    this.thorgKernel.initializationTracker,
  )
}
```

**Status Field Semantics:**
- `"healthy"` - No initialization error (may still be initializing)
- `"error"` - Initialization failed with error

Clients should check:
- `initializationError != null` for failure
- `isReadyForVSC == true` for success
- Both `null` and `false` for still initializing

### Step 6: Add/Update Tests

#### 6.1 Unit Tests for InitializationTrackerImpl

**File**: `thorgCore/src/jvmTest/kotlin/com/thorg/core/orchestration/impl/init_tracking/InitializationTrackerImplTest.kt`

```kotlin
class InitializationTrackerImplTest : AsgardDescribeSpec({
  describe("InitializationTrackerImpl error tracking") {
    describe("GIVEN a new InitializationTrackerImpl") {
      it("THEN getInitializationError() returns null") {
        val tracker = InitializationTrackerImpl.create(TestOutFactory())
        tracker.getInitializationError() shouldBe null
      }
    }

    describe("GIVEN markInitializationFailed() has been called") {
      it("THEN getInitializationError() returns the error") {
        val tracker = InitializationTrackerImpl.create(TestOutFactory())
        val error = SerializableThrowable(
          MessageWithValues("Test error"),
          emptyList()
        )

        tracker.markInitializationFailed(error)

        tracker.getInitializationError() shouldBe error
      }
    }
  }
})
```

#### 6.2 Extend Integration Test

**File**: `thorgCore/src/jvmTest/kotlin/com/thorg/core/orchestration/impl/thorg_kernel_impl/ThorgKernelImplNotParserThrowsIntegTest.kt`

Add assertions to verify:
- `kernel.initializationTracker.getInitializationError()` is not null after failure
- `/ping` endpoint returns `initializationError` populated
- `isReadyForVSC` is `false` when error occurs

#### 6.3 Unit Tests for PingResponse

**File**: `kotlin-jvm/thorgServer/src/test/kotlin/com/thorg/server/controller/PingResponseTest.kt`

```kotlin
class PingResponseTest : AsgardDescribeSpec({
  describe("PingResponse.forWorkspace()") {
    describe("GIVEN initializationTracker has NO error") {
      it("THEN initializationError is null AND status is healthy") {
        val workspace = mockWorkspace(achievedStates = setOf(...))
        val tracker = mockInitializationTracker(error = null)

        val response = PingResponse.forWorkspace(workspace, tracker)

        response.initializationError shouldBe null
        response.status shouldBe "healthy"
      }
    }

    describe("GIVEN initializationTracker HAS error") {
      it("THEN initializationError is populated AND status is error AND isReadyForVSC is false") {
        val workspace = mockWorkspace(achievedStates = setOf(...))
        val error = SerializableThrowable(...)
        val tracker = mockInitializationTracker(error = error)

        val response = PingResponse.forWorkspace(workspace, tracker)

        response.initializationError shouldBe error
        response.status shouldBe "error"
        response.isReadyForVSC shouldBe false
      }
    }
  }
})
```

## Risks and Mitigations

1. **Risk**: Thread safety when setting/getting error
   **Mitigation**: Use `@Volatile` annotation (verified sufficient for single-write, multiple-read pattern)

2. **Risk**: Client compatibility if field is added
   **Mitigation**: Default value `null` ensures backward compatibility - existing clients ignore unknown fields

3. **Risk**: Error message exposure security
   **Mitigation**: `SerializableThrowable` already sanitizes stack traces appropriately

## Summary

| File | Change | Est. Lines |
|------|--------|------------|
| `InitializationTracker.kt` | Add 2 interface methods | +4 |
| `InitializationTrackerImpl.kt` | Add error storage + implementations | +12 |
| `Initializer.kt` | Call `markInitializationFailed()` in catch | +2 |
| `ThorgKernel.kt` | Add `val initializationTracker` property | +2 |
| `ThorgKernelImpl.kt` | Add `override` to existing property | +0 |
| `PingController.kt` | Add field + update forWorkspace | +12 |
| Tests | Unit + integration tests | +60 |

**Total**: ~35 lines production code + ~60 lines tests
