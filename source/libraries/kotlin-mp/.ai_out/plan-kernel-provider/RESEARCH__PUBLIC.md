# Research: ThorgKernelProvider Implementation

## Summary

- **16+ controllers** currently inject `ThorgKernel` directly via Micronaut DI
- `ServerThorgKernelFactory` creates `ThorgKernel` as a `@Singleton @Context` bean using `PreMicronautStartupData`
- `ThorgKernel` requires `DirectoryWorkspace` (and many other dependencies) at construction time via `ThorgKernelBuilder`
- `PingController` already has status logic (`healthy`/`error`) and `isReadyForVSC` based on `InitializationTracker`
- **Provider pattern** exists in codebase (e.g., `DispatcherProvider`) providing a template to follow

## Research Questions

1. How is ThorgKernel currently created and wired up?
2. Which controllers depend on ThorgKernel?
3. How does the Micronaut server wire-up work?
4. Are there similar provider patterns in the codebase?
5. What exception patterns exist for "not ready" scenarios?
6. What should PingController return when kernel is not ready?

## Findings

### 1. ThorgKernel Initialization Flow

**Current Flow:**
```
ThorgServerMain.main()
  -> PreMicronautFactory.getStartupData()  [creates PreMicronautStartupData]
  -> CustomMicronaut.build().singletons(startupData).start()
     -> Micronaut DI scans for @Factory classes
     -> ServerThorgKernelFactory.getThorgKernel() is called
        -> ThorgKernelBuilder(directoryWorkspace, ...).build()
        -> Returns ThorgKernel
```

**Key Files:**
- `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/ThorgServerMain.kt`
- `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/setup/startup/factory/micronaut/ServerThorgAppFactory.kt`
- `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/setup/startup/factory/nonMicronaut/PreMicronautFactory.kt`
- `thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/lifecycle/init/ThorgKernelBuilder.kt`

**Critical Dependency Chain:**
- `ThorgKernelBuilder` requires `DirectoryWorkspace` at construction
- `DirectoryWorkspace` is created in `PreMicronautFactory` from config/args
- All controllers require `ThorgKernel` to be fully constructed before injection

### 2. Controller Dependencies

All of the following inject `ThorgKernel` directly:

| Controller | File |
|------------|------|
| PingController | `controller/PingController.kt` |
| ControllerGetNotes | `controller/thorg/impl/ControllerGetNotes.kt` |
| ControllerGetNotePreviews | `controller/thorg/impl/ControllerGetNotePreviews.kt` |
| ControllerVault | `controller/thorg/impl/ControllerVault.kt` |
| ControllerNewNote | `controller/thorg/impl/ControllerNewNote.kt` |
| ControllerNoteId | `controller/thorg/impl/ControllerNoteId.kt` |
| ControllerSync | `controller/thorg/impl/ControllerSync.kt` |
| ControllerVisitHistory | `controller/thorg/impl/ControllerVisitHistory.kt` |
| ControllerGraphVisualization | `controller/thorg/impl/ControllerGraphVisualization.kt` |
| ControllerDendronWebViewLinkReplier | `controller/thorg/impl/ControllerDendronWebViewLinkReplier.kt` |
| DeepHealthCheckController | `controller/thorg/impl/DeepHealthCheckController.kt` |
| SimpleController | `controller/thorg/impl/SimpleController.kt` |
| DevControllerDumpThorgState | `controller/dev/DevControllerDumpThorgState.kt` |
| ConcernAnalyzer | `controller/dev/impl/ConcernAnalyzer.kt` |
| DumpLuceneIndexAction | `controller/dev/impl/DumpLuceneIndexAction.kt` |
| NoteFinderImpl | `controller/thorg/supporter/impl/NoteFinderImpl.kt` |

### 3. Server Startup Flow (Micronaut)

**Annotations on ServerThorgKernelFactory.getThorgKernel():**
- `@Factory` - marks class as bean factory
- `@Singleton` - single instance per application
- `@Context` - eager initialization on startup (not lazy)

**Current Behavior:**
The `@Context` annotation ensures `ThorgKernel` is created at server startup. This means the server cannot start if workspace is not ready.

### 4. Existing Provider Patterns

**DispatcherProvider** (`asgardCore/.../DispatcherProvider.kt`):
```kotlin
interface DispatcherProvider {
  fun io(): CoroutineDispatcher
  fun default(): CoroutineDispatcher
}
```
- Simple interface with factory function
- Platform-specific implementations (`DispatcherProviderJVM`, `DispatcherProviderJavascript`)
- Injected where needed

This is a good pattern to follow, but note it always returns a ready value.

### 5. Error Handling Patterns

**Exception Hierarchy:**
- `AsgardBaseException` - base for all exceptions
- `NonRetryableException` - for non-retryable errors (used by `BadRequestException`)
- `ServerErrorException` - for server-side errors

**Existing "Not Ready" Handling:**
- `InitializationTracker` tracks initialization state and errors
- `PingResponse` uses `initializationTracker.getInitializationError()` to determine status

### 6. PingController Current Behavior

```kotlin
@Controller("/ping")
class PingController(
  private val thorgKernel: ThorgKernel,
  private val versionGetter: ThorgServerVersionGetter,
  outFactory: OutFactory,
) {
  @Get
  suspend fun index(): PingResponse =
    withRequestContext(out) {
      forWorkspace(
        this.thorgKernel.workspace(),
        this.thorgKernel.initializationTracker,
        versionGetter.getVersion(),
        pidGetter.getPID(),
      )
    }
}
```

**PingResponse Fields:**
- `status`: "healthy" or "error"
- `workspacePath`: workspace directory path
- `achievedStates`: list of `WorkspaceStateMarker`
- `isReadyForVSC`: boolean combining multiple checks
- `serverVersion`: server version string
- `pid`: process ID

## Approaches Comparison Table

| Approach | Description | Pros | Cons | Complexity | Best For |
|----------|-------------|------|------|------------|----------|
| **A: ThorgKernelProvider Interface** | Create `ThorgKernelProvider` interface with `getKernel()` that throws when not ready | Simple abstraction, clear contract, follows existing `DispatcherProvider` pattern | All 16+ controllers need updating, controllers must handle exceptions | Medium | Primary recommendation - clean separation |
| **B: Nullable ThorgKernel in Factory** | Factory returns `null` initially, controllers check for null | Simpler factory code | Null checks everywhere, less explicit about "not ready" state, harder error messages | Low | Quick prototype only |
| **C: Lazy ThorgKernel with State** | `ThorgKernel` interface extended with `isReady()` method | Single type to inject, backward compatible | Pollutes kernel interface, unclear responsibility, callers must always check | Medium | When kernel interface changes are acceptable |
| **D: Separate PingController** | Only PingController gets special treatment, others fail fast | Minimal changes (1 controller) | Other endpoints return 500 during startup, poor UX | Low | When only health check matters |
| **E: Request Interceptor** | Micronaut filter checks kernel readiness before controller | Centralized logic, no controller changes | Hidden behavior, harder to test, filter ordering complexity | Medium-High | When avoiding controller changes is critical |

## Recommendation

**Approach A: ThorgKernelProvider Interface** is recommended because:

1. **Clear Contract**: Interface explicitly communicates that kernel may not be ready
2. **Follows Existing Patterns**: Similar to `DispatcherProvider` pattern in codebase
3. **Single Responsibility**: Provider handles availability, controllers handle business logic
4. **Testable**: Easy to mock provider in tests
5. **Explicit Errors**: `KernelNotReadyException` provides clear error messaging

### Suggested Implementation

```kotlin
// New interface
interface ThorgKernelProvider {
  /** @throws KernelNotReadyException if kernel is not yet instantiated */
  fun getKernel(): ThorgKernel

  /** Check if kernel is available without throwing */
  fun isKernelReady(): Boolean
}

// New exception
class KernelNotReadyException : NonRetryableException("ThorgKernel is not yet instantiated")

// Implementation in ServerThorgAppFactory
@Factory
class ServerThorgKernelProviderFactory(...) {
  @Volatile
  private var kernel: ThorgKernel? = null

  @Singleton
  fun thorgKernelProvider(): ThorgKernelProvider = object : ThorgKernelProvider {
    override fun getKernel(): ThorgKernel =
      kernel ?: throw KernelNotReadyException()

    override fun isKernelReady(): Boolean = kernel != null
  }

  // Kernel creation remains @Context to start initialization
  @Context
  @Singleton
  fun getThorgKernel(): ThorgKernel {
    return runBlocking { ... }.also { kernel = it }
  }
}

// PingController updated
@Controller("/ping")
class PingController(
  private val kernelProvider: ThorgKernelProvider,
  ...
) {
  @Get
  suspend fun index(): PingResponse =
    if (kernelProvider.isKernelReady()) {
      forWorkspace(kernelProvider.getKernel().workspace(), ...)
    } else {
      PingResponse(status = "starting", workspacePath = "N/A", ...)
    }
}
```

## Sources

### Key Source Files Examined
- `/kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/ThorgServerMain.kt` - Main entry point
- `/kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/setup/startup/factory/micronaut/ServerThorgAppFactory.kt` - Kernel factory
- `/kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/setup/startup/factory/nonMicronaut/PreMicronautFactory.kt` - Pre-Micronaut setup
- `/kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/controller/PingController.kt` - Health check endpoint
- `/thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/ThorgKernel.kt` - Kernel interface
- `/thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/lifecycle/init/ThorgKernelBuilder.kt` - Kernel builder
- `/asgardCore/src/commonMain/kotlin/com/asgard/core/coroutines/DispatcherProvider.kt` - Provider pattern example

## Open Questions

1. **Deferred Workspace Path**: Task mentions workspace might not be ready initially. Where will workspace path come from eventually? Will it be provided via a separate registration API?

2. **Initialization Timing**: Should kernel creation be lazy (on first request) or eager but non-blocking (background task)?

3. **Multiple Workspaces**: Is there a future requirement to support multiple workspaces? If so, provider pattern would need adjustment.

4. **Graceful Degradation**: Which endpoints should work without kernel? Only ping? Or should some read-only operations work?

5. **VSCode Extension Impact**: How does VSCode extension currently handle server not being ready? Does it poll `/ping`?

6. **Error Response Format**: When kernel not ready, should endpoints return specific HTTP status (e.g., 503 Service Unavailable) or 200 with error status in body?
