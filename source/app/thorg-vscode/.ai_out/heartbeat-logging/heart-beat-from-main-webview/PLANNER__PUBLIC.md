# Heartbeat Logging Implementation Plan

## Problem Understanding

**Goal**: Implement a heartbeat logging mechanism that logs a timestamped message every minute from the webview, using the existing `Out` interface.

**Constraints**:
- Must be reusable (not coupled to React)
- Must use existing `Out` interface from `outFactory`
- `thorg-core-shared-ts` is NodeJS-free (no NodeJS-specific APIs)

**Assumptions**:
- 1-minute interval is acceptable precision (no sub-second accuracy needed)
- The heartbeat should start when enabled and stop when disposed

---

## High-Level Architecture

```
thorg-core-shared-ts/
  src/core/logging/
    Heartbeat.ts          <-- NEW: Reusable heartbeat class
    
thorg-presentation/
  src/hooks/
    useHeartbeat.ts       <-- NEW: React hook for lifecycle management
```

**Data Flow**:
1. `ThorgMainWebview` gets `Out` instance from `outFactory`
2. `ThorgMainWebview` uses `useHeartbeat(out)` hook
3. Hook creates `Heartbeat` instance on mount, disposes on unmount
4. `Heartbeat` logs via `Out.infoNoWaiting()` every interval

---

## Implementation Phases

### Phase 1: Core Heartbeat Class

**Goal**: Create a reusable, framework-agnostic heartbeat utility.

**File**: `thorg-core-shared-ts/src/core/logging/Heartbeat.ts`

**Key Steps**:
1. Create `Heartbeat` class implementing `Disposable`
2. Constructor parameters:
   - `out: Out` (required) - the logging interface
   - `intervalMs: number` (optional, default: 60000) - interval in milliseconds
   - `componentName: string` (optional) - identifies the source in logs
3. Implement `start()` method that begins the interval
4. Implement `dispose()` method that clears the interval
5. Log message format: `"Heartbeat"` with `Val` containing ISO timestamp and component name
6. Export from `thorg-core-shared-ts/src/core/logging/index.ts`
7. Export from `thorg-core-shared-ts/src/index.ts`

**Dependencies**: None (builds on existing interfaces)

**Verification**: 
- Unit tests with mocked timers verify interval behavior
- Tests verify disposal stops the timer

---

### Phase 2: React Hook

**Goal**: Provide a clean React integration for the heartbeat.

**File**: `thorg-presentation/src/hooks/useHeartbeat.ts`

**Key Steps**:
1. Create `useHeartbeat` hook with parameters:
   - `out: Out` (required)
   - `options?: { intervalMs?: number; componentName?: string }` (optional)
2. Use `useEffect` to manage lifecycle:
   - On mount: create `Heartbeat` and call `start()`
   - On unmount: call `dispose()`
3. Handle dependency array correctly to prevent re-creation on every render
4. Create hooks barrel file if needed: `thorg-presentation/src/hooks/index.ts`

**Dependencies**: Phase 1 complete

**Verification**:
- Test hook with `@testing-library/react` `renderHook`
- Verify cleanup on unmount

---

### Phase 3: Integration in ThorgMainWebview

**Goal**: Enable heartbeat logging in the main webview.

**File**: `thorg-presentation/src/components/vsc/view/ThorgMainWebview/ThorgMainWebview.tsx`

**Key Steps**:
1. Import `useHeartbeat` from hooks
2. Add hook call after the existing `out` creation:
   ```tsx
   useHeartbeat(out, { componentName: 'ThorgMainWebview' });
   ```
3. Remove or keep existing mount log (optional - heartbeat serves similar purpose)

**Dependencies**: Phase 2 complete

**Verification**:
- Manual test: run extension, observe logs every minute
- Verify no memory leaks on webview close/reopen

---

## Technical Considerations

### Timer Implementation
- Use `setInterval` / `clearInterval` (standard browser/Node APIs)
- Store interval ID for cleanup

### Logging Format
Use structured logging with `Val`:
```typescript
out.infoNoWaiting('Heartbeat', 
  new Val(ValType.TIMESTAMP, new Date().toISOString()),
  new Val(ValType.COMPONENT_NAME, componentName)
);
```

Note: If `ValType.TIMESTAMP` or `ValType.COMPONENT_NAME` do not exist, use appropriate existing types or propose adding them.

### Error Handling
- None required - `setInterval` is robust
- If `Out` methods throw, let it propagate (logging infrastructure should handle)

### Performance
- Negligible: one log call per minute
- Timer is lightweight

---

## Testing Strategy

### Unit Tests for Heartbeat Class
**File**: `thorg-core-shared-ts/src/core/logging/Heartbeat.test.ts`

**Scenarios**:
1. GIVEN a heartbeat is started WHEN interval elapses THEN log is called
2. GIVEN a heartbeat is started WHEN disposed THEN no more logs are called
3. GIVEN a heartbeat with custom interval WHEN started THEN uses custom interval
4. GIVEN a heartbeat WHEN disposed before start THEN no error

**Approach**: Use `vi.useFakeTimers()` to control time

### Unit Tests for useHeartbeat Hook
**File**: `thorg-presentation/src/hooks/useHeartbeat.test.ts`

**Scenarios**:
1. GIVEN hook renders WHEN mounted THEN heartbeat starts
2. GIVEN hook renders WHEN unmounted THEN heartbeat disposes
3. GIVEN hook with options WHEN mounted THEN passes options to heartbeat

### Integration (Manual)
- Run extension with `./run.sh`
- Open main webview
- Observe output channel for heartbeat logs every minute
- Close webview, verify no more logs

---

## Open Questions / Decisions Needed

1. **ValType for timestamp**: Does `ValType.TIMESTAMP` exist? If not, should we add it or use an existing type?
   - Action: Check existing `ValType` enum values

2. **Keep mount log?**: The existing `'ThorgMainWebview mounted'` log - keep alongside heartbeat or remove as redundant?
   - Recommendation: Keep it - mount log is immediate confirmation, heartbeat is ongoing health

3. **Heartbeat interval configurability**: Should the interval be configurable via VSCode settings?
   - Recommendation: No (KISS) - hardcoded 1 minute is fine for diagnostics. Can add later if needed.

---

## File Checklist

| Phase | File | Action |
|-------|------|--------|
| 1 | `thorg-core-shared-ts/src/core/logging/Heartbeat.ts` | CREATE |
| 1 | `thorg-core-shared-ts/src/core/logging/Heartbeat.test.ts` | CREATE |
| 1 | `thorg-core-shared-ts/src/core/logging/index.ts` | UPDATE (add export) |
| 1 | `thorg-core-shared-ts/src/index.ts` | UPDATE (add export) |
| 2 | `thorg-presentation/src/hooks/useHeartbeat.ts` | CREATE |
| 2 | `thorg-presentation/src/hooks/useHeartbeat.test.ts` | CREATE |
| 2 | `thorg-presentation/src/hooks/index.ts` | CREATE or UPDATE |
| 3 | `thorg-presentation/src/components/vsc/view/ThorgMainWebview/ThorgMainWebview.tsx` | UPDATE |

---

## Acceptance Criteria

1. **Heartbeat class is reusable**: Can be instantiated with any `Out` implementation
2. **Logs every minute**: Interval is ~60 seconds (not exact due to timer precision, acceptable)
3. **Proper cleanup**: Disposing stops logging, no memory leaks
4. **Structured logging**: Uses `Val` for timestamp (not embedded in message string)
5. **Tests pass**: All unit tests for heartbeat class and hook
6. **Compiles**: `./compile.sh` succeeds
