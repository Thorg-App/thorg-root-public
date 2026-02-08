# PLANNER PUBLIC - PID in Logging Feature

## High-Level Approach

### Design Decision: Follow ThreadInfo Pattern

PID will be handled similarly to ThreadInfo - as process-level metadata captured when building log lines. This approach:
- Avoids threading PID through multiple constructor parameters
- Makes PID available early (before Micronaut initialization)
- Uses established patterns already in the codebase

### Architecture

```
PIDGetter (eager singleton)
    ↓
OutDataLineBuilder.buildOutDataLine()
    ↓ (captures PID)
OutDataLine (contains pid: Long)
    ↓
LogLine.fromOutDataLine()
    ↓ (copies PID)
LogLine (serialized with pid: Long)
```

### Key Changes

1. **Move PIDGetter to Pre-Micronaut Phase**:
   - Remove Micronaut `PIDGetterFactory`
   - Create eager singleton similar to `ThreadInfoProvider`
   - Accessible via `pidGetter()` expect/actual function

2. **Add PID to Data Models**:
   - `OutDataLine.pid: Long`
   - `LogLine.pid: Long`

3. **Capture PID in Builder**:
   - `OutDataLineBuilderImpl` calls `pidGetter().getPID()`
   - Populates PID when creating `OutDataLine`

### Why This Approach

1. **Follows Existing Patterns**: Mirrors ThreadInfo implementation
2. **Minimal Changes**: No constructor signature changes to OutFactory/Out
3. **Early Availability**: PID available before Micronaut starts
4. **Thread Safe**: PIDGetterJVM already implements safe caching
5. **KISS Principle**: Simple, straightforward solution

### Trade-offs

**Pros**:
- Simple implementation
- Consistent with existing codebase patterns
- No dependency injection complexity
- Available immediately at module load time

**Cons**:
- Adds global state (eager singleton)
- JVM-only initially (iOS/JS can be added later if needed)

**Decision Rationale**: Given the requirement to have PID available before Micronaut initialization, and following the established ThreadInfo pattern, the eager singleton approach is the most appropriate solution.
