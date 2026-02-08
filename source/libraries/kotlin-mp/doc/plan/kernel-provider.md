# Implementation Plan: ThorgKernelProvider

## Overview

Introduce `ThorgKernelProvider` interface to decouple controllers from direct `ThorgKernel` injection. This prepares the codebase for future scenarios where the server starts before workspace/kernel is available.

**Scope for this PR**: Provider always returns valid kernel (current startup behavior unchanged). We are preparing the structure, not changing when kernel is created.

---

## Interface Design

### ThorgKernelProvider

**Location**: `thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/ThorgKernelProvider.kt`

```kotlin
package com.thorg.core.kernel

/**
 * Provider for accessing ThorgKernel with explicit "not ready" handling.
 */
interface ThorgKernelProvider {
  /** @throws NotYetInitializedException if kernel not instantiated */
  fun getKernel(): ThorgKernel

  /** Check availability without throwing */
  fun isKernelReady(): Boolean
}
```

### Exception Strategy

**Reuse existing** `NotYetInitializedException` (DRY) - no new exception class needed.

---

## Server Implementation

### ServerThorgKernelProviderFactory (NEW)

**Location**: `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/setup/startup/factory/micronaut/ServerThorgKernelProviderFactory.kt`

```kotlin
@Factory
class ServerThorgKernelProviderFactory {
  private val kernelRef = AsgardAtomicReference<ThorgKernel?>(null)

  fun setKernel(kernel: ThorgKernel) {
    kernelRef.set(kernel)
  }

  @Singleton
  fun thorgKernelProvider(): ThorgKernelProvider = object : ThorgKernelProvider {
    override fun getKernel(): ThorgKernel =
      kernelRef.get() ?: throw NotYetInitializedException(
        MessageWithValues("ThorgKernel is not yet instantiated")
      )

    override fun isKernelReady(): Boolean = kernelRef.get() != null
  }
}
```

### Modified ServerThorgKernelFactory

Inject provider factory and call `setKernel()` after kernel creation:

```kotlin
@Factory
class ServerThorgKernelFactory(
  @Suppress("MnInjectionPoints") private val startupData: PreMicronautStartupData,
  private val providerFactory: ServerThorgKernelProviderFactory,  // NEW
) {
  @Context
  @Singleton
  fun getThorgKernel(): ThorgKernel {
    return runBlocking {
      val kernel = thorgKernelFactory.build()
      providerFactory.setKernel(kernel)  // NEW
      return@runBlocking kernel
    }
  }
}
```

**Future Note**: When implementing lazy/deferred kernel initialization, `getThorgKernel()` will need modification:
- Remove `@Context` annotation (no eager init), OR
- Make conditional based on config, OR
- Remove entirely once all consumers use provider

For this PR, we keep current behavior (kernel created at startup).

---

## Controllers to Update (17 total)

All controllers change from `thorgKernel: ThorgKernel` to `kernelProvider: ThorgKernelProvider`.

| Controller | Notes |
|------------|-------|
| PingController | Special handling (see below) |
| ShutdownCleanupListener | Check `isKernelReady()` before cleanup |
| ControllerGetNotes | Standard |
| ControllerGetNotePreviews | Standard |
| ControllerVault | Standard |
| ControllerNewNote | Standard |
| ControllerNoteId | Standard |
| ControllerSync | Standard |
| ControllerVisitHistory | Standard |
| ControllerGraphVisualization | Standard |
| ControllerDendronWebViewLinkReplier | Standard |
| DeepHealthCheckController | Standard |
| SimpleController | Standard |
| DevControllerDumpThorgState | Standard |
| ConcernAnalyzer | Standard |
| DumpLuceneIndexAction | Standard |
| NoteFinderImpl | Standard |

### Standard Change Pattern

```kotlin
// Before
class SomeController(private val thorgKernel: ThorgKernel, ...) {
  fun method() { thorgKernel.workspace()... }
}

// After
class SomeController(private val kernelProvider: ThorgKernelProvider, ...) {
  fun method() { kernelProvider.getKernel().workspace()... }
}
```

### ShutdownCleanupListener Change

Server may shutdown before kernel is instantiated (future scenarios), so must check:

```kotlin
@Singleton
class ShutdownCleanupListener(
  private val kernelProvider: ThorgKernelProvider,  // Changed
  ...
) : ApplicationEventListener<ServerShutdownEvent> {

  override fun onApplicationEvent(event: ServerShutdownEvent) {
    if (kernelProvider.isKernelReady()) {  // Check first
      closeIfErrorLogDontThrow(kernelProvider.getKernel())
    }
    // ... rest of cleanup
  }
}
```

---

## PingController Special Handling

Returns meaningful status when kernel not ready:

```kotlin
@Controller("/ping")
class PingController(
  private val kernelProvider: ThorgKernelProvider,
  ...
) {
  @Get(produces = [MediaType.APPLICATION_JSON])
  suspend fun index(): PingResponse =
    withRequestContext(out) {
      if (kernelProvider.isKernelReady()) {
        val kernel = kernelProvider.getKernel()
        PingResponse.forWorkspace(kernel.workspace(), kernel.initializationTracker, ...)
      } else {
        PingResponse.forNotReady(versionGetter.getVersion(), pidGetter.getPID())
      }
    }
}
```

Add to `PingResponse`:

```kotlin
companion object {
  fun forNotReady(serverVersion: String, pid: Long) = PingResponse(
    status = "starting",
    workspacePath = "N/A",
    achievedStates = emptyList(),
    isReadyForVSC = false,
    serverVersion = serverVersion,
    pid = pid,
  )
}
```

---

## Testing Strategy

### Unit Tests (NEW)

`ServerThorgKernelProviderFactoryTest`:
- Provider without kernel → `isKernelReady()` returns false, `getKernel()` throws
- Provider with kernel set → both methods work correctly
- Thread-safety test with concurrent access

### Integration Tests

Existing tests should pass (kernel still created at startup). Add test verifying PingController returns appropriate status.

---

## Implementation Phases

### Phase 1: Foundation
1. Create `ThorgKernelProvider` interface
2. Create `ServerThorgKernelProviderFactory`
3. Add unit tests

### Phase 2: Wire-Up
4. Modify `ServerThorgKernelFactory` to set kernel on provider

### Phase 3: PingController
5. Update `PingResponse` with `forNotReady()`
6. Update `PingController` to use provider

### Phase 4: Migrate Controllers
7. Migrate all 17 controllers (including `ShutdownCleanupListener`) in batches, test after each

### Phase 5: Cleanup
8. Final test run, update docs if needed

---

## Risks and Mitigations

| Risk | Mitigation |
|------|------------|
| Micronaut bean ordering | `@Context` ensures kernel created early |
| Thread safety | `AsgardAtomicReference` is thread-safe |
| Missing controller | Search for `thorgKernel: ThorgKernel` pattern |

---

## Future Considerations (Out of Scope)

- **Lazy kernel initialization**: Remove `@Context`, kernel created on-demand or via registration API
- **Modify/remove `getThorgKernel()` bean**: Once lazy init is implemented
- **HTTP 503 for non-ping endpoints**: Return proper status code when kernel not ready
