# RESEARCH Private Notes - ThorgKernelProvider

## Session State
- **Date**: 2026-01-18
- **Status**: Initial research complete
- **Branch**: `plan-kernel-provider`

## Key Discoveries

### Controller Count
Total controllers/classes injecting `ThorgKernel`: **16+**
- This is significant - updating all of them is non-trivial but manageable

### Factory Pattern Details
`ServerThorgKernelFactory` uses:
- `@Factory` - Class annotation
- `@Singleton` - Method annotation (ensures single instance)
- `@Context` - Method annotation (eager initialization)

The `@Context` annotation is what forces kernel creation at startup. Removing it would make kernel creation lazy.

### PreMicronautStartupData Contents
Important fields available before Micronaut:
- `directoryWorkspace` - Already available
- `outFactory` - Available
- `thorgBackendConfig` - Available
- `eventSystem` - Available
- `dispatcherProvider` - Available
- `topCoroutineScope` - Available

This means we already have most dependencies before Micronaut. The question is whether workspace path will be provided later.

### PingResponse Structure
Current fields suggest the client already handles partial states:
- `status`: "healthy" or "error"
- `achievedStates`: list showing progression
- `isReadyForVSC`: final ready check

Adding a new status like "starting" or "no_workspace" should be straightforward.

## Implementation Considerations

### Option A Details (Recommended)
Interface location: `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/kernel/`

Files to create:
1. `ThorgKernelProvider.kt` - Interface
2. `KernelNotReadyException.kt` - Exception

Files to modify:
1. `ServerThorgAppFactory.kt` - Add provider implementation
2. All 16+ controller files - Change injection
3. `PingController.kt` - Special handling for not-ready state

### Thread Safety Concern
The kernel reference in provider must be `@Volatile` to ensure visibility across threads when kernel becomes available.

### Testing Considerations
- Need to mock `ThorgKernelProvider` in controller tests
- Need integration test for "kernel not ready" scenario
- Existing tests should continue to work (provider always has kernel in test setup)

## Questions for Next Phase

1. Should `ThorgKernelProvider` live in `thorgCore` or `thorgServer`?
   - Leaning toward `thorgServer` since it's server-specific concern

2. Should we use sealed class for PingResponse status instead of String?
   - Would provide type safety but is breaking API change

3. HTTP Status Code for "not ready":
   - Option 1: 200 OK with `status: "starting"` in body
   - Option 2: 503 Service Unavailable
   - Leaning toward Option 1 for backward compatibility

## Files Examined (for reference)
```
kotlin-jvm/thorgServer/
  src/main/kotlin/com/thorg/server/
    ThorgServerMain.kt
    setup/startup/factory/
      micronaut/ServerThorgAppFactory.kt
      nonMicronaut/PreMicronautFactory.kt
    controller/
      PingController.kt
      thorg/impl/*.kt (multiple)
      dev/*.kt
    exception/*.kt

thorgCore/
  src/jvmMain/kotlin/com/thorg/core/kernel/
    ThorgKernel.kt
    lifecycle/init/ThorgKernelBuilder.kt
    lifecycle/init/init_tracking/InitializationTracker.kt

asgardCore/
  src/commonMain/kotlin/com/asgard/core/coroutines/
    DispatcherProvider.kt
```

## Next Steps (for DESIGN phase)
1. Define exact interface for `ThorgKernelProvider`
2. Design PingResponse changes for "no workspace" state
3. Plan migration strategy for controllers (batch or incremental)
4. Consider if any endpoints should work without kernel
5. Define error response format for "not ready" state
