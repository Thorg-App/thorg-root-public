# Architecture Decisions - EventSystem Initialization Move

## Context

Previously, EventSystem was created within ThorgKernelBuilder during the Micronaut bean initialization phase. This meant EventSystem was not available to early components like OutConsumer that are created in PreMicronautFactory.

## Decision

Move EventSystem (and its dependency TopCoroutineScope) creation to PreMicronautFactory, making them available earlier in the initialization sequence.

## Rationale

### Why Move EventSystem Earlier?

1. **Early Component Needs**: OutConsumer and other early components may want to emit events during initialization
2. **Logical Grouping**: EventSystem is infrastructure, similar to OutFactory and DispatcherProvider
3. **Cleaner Dependencies**: Makes EventSystem a first-class dependency that's explicitly injected

### Why Move TopCoroutineScope Too?

1. **Direct Dependency**: EventSystem requires a CoroutineScope for its listener invocation
2. **Reusability**: TopCoroutineScope can be used by other early components if needed
3. **Avoid Duplication**: Better to have one TopCoroutineScope created early than multiple scopes

### Why Not Alternative Approaches?

**Alternative 1: Create EventSystem in ServerOutFactory**
- REJECTED: Violates SRP - ServerOutFactory should focus on OutFactory creation
- Mixing event system with output logging doesn't make semantic sense

**Alternative 2: Create separate CoroutineScope for EventSystem**
- REJECTED: Creates unnecessary scope proliferation
- TopCoroutineScope is designed to be the top-level scope, should be singular

**Alternative 3: Lazy initialization of EventSystem**
- REJECTED: Adds complexity with lazy initialization patterns
- Doesn't solve the problem - components still can't use it early

## Consequences

### Positive

1. **Early Availability**: EventSystem available from PreMicronautFactory timing onwards
2. **Explicit Dependencies**: ThorgKernelBuilder's dependencies are now more visible
3. **Better Testability**: Easier to inject mock EventSystem for testing
4. **Clearer Lifecycle**: Shutdown sequence is more explicit and controllable

### Negative

1. **More Parameters**: PreMicronautStartupData and ThorgKernelBuilder have additional fields
2. **Wider Scope**: EventSystem lifetime is now tied to server lifetime, not just kernel lifetime
   - This is actually appropriate since events may be needed during early server initialization

### Neutral

1. **Closing Responsibility**: ShutdownCleanupListener now explicitly closes EventSystem
   - Previously closed by ThorgKernel
   - New approach is more explicit, which is better for understanding the lifecycle

## Implementation Notes

### Initialization Order (PreMicronautFactory)

1. DispatcherProvider
2. LoggingScope (separate scope for logging infrastructure)
3. OutFactory
4. TopCoroutineScope (uses DispatcherProvider + OutFactory)
5. EventSystem (uses OutFactory + TopCoroutineScope child scope)

This order ensures all dependencies are available when needed.

### Shutdown Order (ShutdownCleanupListener)

1. ThorgKernel
2. **EventSystem** (NEW - explicit close)
3. StartupEligibilityChecker
4. PortMarker
5. GlobalEventExecutor
6. OutFactory (LAST - so everything else can log during shutdown)

The key requirement: EventSystem must close before OutFactory since it logs during shutdown.

### Scope Hierarchy

```
TopCoroutineScope (created in PreMicronautFactory)
├── "EventSystem" child scope (used by EventSystemImpl)
├── "visit-event-processor" child scope (created in ThorgKernelBuilder)
└── ... other child scopes created as needed
```

## Future Considerations

1. **Other Early Components**: If more components need early event access, they can now use EventSystem
2. **Event-Driven Initialization**: Could use events to coordinate initialization phases
3. **Metrics/Monitoring**: OutConsumer could emit initialization events for monitoring

## Related Patterns

This follows the **Dependency Injection** and **Factory** patterns:
- PreMicronautFactory creates infrastructure components
- Components are injected into their consumers
- Lifecycle is explicitly managed

## References

- EventSystem implementation: `thorgCore/src/commonMain/kotlin/com/thorg/core/orchestration/events/impl/EventSystemImpl.kt`
- TopCoroutineScope: `asgardCore/src/commonMain/kotlin/com/asgard/core/threading/scope/TopCoroutineScope.kt`
- PreMicronautFactory: `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/setup/startup/factory/nonMicronaut/PreMicronautFactory.kt`

## Lifecycle Management Details

### TopCoroutineScope Cleanup

TopCoroutineScope does NOT need explicit closing in ShutdownCleanupListener because:
- It's passed to ThorgKernelImpl as `processorCoroutineScope` (ThorgKernelBuilder line 381)
- ThorgKernelImpl.close() already cancels this scope (ThorgKernelImpl line 146)
- Moving creation location doesn't change cleanup responsibility - it's still owned by ThorgKernel
- The scope is cancelled when ThorgKernel.close() is called in ShutdownCleanupListener

This is an important distinction:
- **EventSystem**: Created in PreMicronautFactory, owned at PreMicronautStartupData level → must be explicitly closed in ShutdownCleanupListener
- **TopCoroutineScope**: Created in PreMicronautFactory, but ownership transferred to ThorgKernel → closed by ThorgKernel.close()

### EventSystem Cleanup

EventSystem MUST be explicitly closed in ShutdownCleanupListener because:
- It's no longer closed by ThorgKernel.close() (we remove that code)
- It's owned at the PreMicronautStartupData level (same as OutFactory)
- It must close before OutFactory (dependency: uses OutFactory for logging during close)

This creates a clear separation:
- Components passed TO ThorgKernel = ThorgKernel manages their lifecycle
- Components stored IN PreMicronautStartupData = ShutdownCleanupListener manages their lifecycle

