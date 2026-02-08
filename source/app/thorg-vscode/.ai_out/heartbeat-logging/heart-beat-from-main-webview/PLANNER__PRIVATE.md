# Planner Private Notes

## Analysis Summary

### Requirements
1. Log a message with timestamp every minute
2. Use existing `Out` instance from `outFactory`
3. Abstract heartbeat logic away from TSX - make it reusable

### Key Observations
1. **Out interface** is in `thorg-core-shared-ts` - perfect location for the heartbeat utility
2. **Disposable interface** already exists in `thorg-core-shared-ts/src/core/util/lifecycle/` - can use this pattern
3. **ThorgMainWebview** already has `out` instance created via `useMemo` - we just need to call the heartbeat utility
4. Current mount logging is a simple `useEffect` - heartbeat requires interval management

### Design Decisions Made

1. **Location**: `thorg-core-shared-ts/src/core/logging/Heartbeat.ts`
   - Co-located with `Out.ts` since it's logging-specific
   - Alternative considered: `util/lifecycle/` - rejected because it's more about logging than general lifecycle

2. **Interface**: Class implementing `Disposable`
   - Clear start/stop lifecycle
   - Constructor DI for `Out` instance
   - Configurable interval (with sensible default of 1 minute)

3. **Message format**: Include ISO timestamp for debugging
   - Format: `"Heartbeat [<iso-timestamp>]"` or similar with Val for structured logging

4. **React integration**: Custom hook in thorg-presentation
   - `useHeartbeat(out: Out)` - manages lifecycle tied to component mount

### Complexity Assessment
- Very simple feature - single class, single hook
- No complex algorithms
- No security concerns
- Testing: straightforward timer mocking

### Risks
- Timer precision: `setInterval` is good enough for 1-minute granularity
- Memory leaks: Mitigated by `Disposable` pattern and proper cleanup in useEffect
