# PLANNER Private Notes - Error Event Emitter

## Session Context
- Branch: error-event-emitter
- Previous work: None

## Key Discoveries

### 1. Initialization Order Analysis
The initialization order in PreMicronautFactory is:
1. LoggingScope (line 152)
2. OutFactory via ServerOutFactory (line 159-167)
3. TopCoroutineScope (line 175)
4. EventSystem (line 178-182)

This confirms: OutConsumers are created BEFORE EventSystem exists.

### 2. OutConsumer Flow
- OutConsumers are passed to OutGeneralFactory constructor
- OutGeneralFactory passes consumers to each OutGeneral instance
- OutGeneral.log() calls consumer.consume(outDataLine) for each consumer
- Consumers receive only log lines that pass the log level threshold

### 3. Module Placement Decision

**Options considered:**
- asgardCore: Too low-level, doesn't have access to Event/EventType
- thorgCore: Has Event/EventType but is KMP (commonMain)
- thorgServer: Could work but limits reusability

**Decision:** Split implementation:
- **ErrorLoggedEvent**: in `thorgCore/src/commonMain/.../events/data/`
- **ErrorLogEventOutConsumer**: in `thorgCore/src/commonMain/.../out/`
- **Hook-up logic**: in `thorgServer` ServerOutFactory and PreMicronautFactory

### 4. Thread Safety Considerations
- MutableSynchronizedList already exists and is perfect for caching
- EventSystem.enqueueEventForEmission is suspend fun, which is compatible
- OutConsumer.consume is suspend fun, so we can call EventSystem from it

### 5. Architecture Decisions
- Single ErrorLoggedEvent class carrying all relevant metadata
- Use sealed interface for hook state (Unhooked/Hooked) for type safety
- No need for unhook operation - once hooked, stays hooked
- Cache should have a reasonable max size to prevent memory issues

## Open Questions (Resolved)
Q: Should we filter events in OutConsumer or rely on OutGeneral's filtering?
A: OutGeneral already filters by log level before calling consumers. We need to filter ERROR/FATAL vs other levels.

Q: What if EventSystem is never hooked (error during startup)?
A: Accept this - if startup fails before EventSystem, no error events. Cached events garbage collected.

## Risk Mitigation
1. **Memory leak**: Cap cached events at 100
2. **Thread safety**: Use MutableSynchronizedList
3. **Startup failures**: Handle gracefully if hook called when already hooked
4. **Close handling**: Use ignoreIfClosing=true when emitting
