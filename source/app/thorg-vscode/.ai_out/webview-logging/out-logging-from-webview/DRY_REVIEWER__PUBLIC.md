# DRY Review: Route Webview Logging to Extension

## Overall Assessment: PASS

The implementation is well-structured and does not introduce significant knowledge duplication. The code represents genuinely different contexts (webview sender vs extension receiver) and the apparent similarities are appropriate given the distinct layers and purposes.

---

## Issues Found

### IMPORTANT: Duplicated Test Factory Function `createTestLogEntry()`

**Description:**
The function `createTestLogEntry()` is duplicated across three test files with nearly identical implementations:

| File | Location |
|------|----------|
| `thorg-vscode-shared-ts/src/logging/WebviewLogSink.test.ts` | Lines 13-21 |
| `thorg-vscode-shared-ts/src/messages/types.test.ts` | Lines 10-18 |
| `src/vscode/logging/receiver/WebviewLogReceiver/WebviewLogReceiver.test.ts` | Lines 7-15 |

**Code Comparison:**

```typescript
// WebviewLogSink.test.ts
const createTestLogEntry = (): LogEntry => ({
  sequenceNum: 1,
  origin: ClientLogOrigin.WEBVIEW_MAIN,
  timestamp: '2024-01-01T00:00:00.000Z',
  logLevel: LogLevel.INFO,
  clazz: 'TestClass',
  message: 'Test message',
  values: [],
});

// types.test.ts - IDENTICAL
const createTestLogEntry = (): LogEntry => ({
  sequenceNum: 1,
  origin: ClientLogOrigin.WEBVIEW_MAIN,
  timestamp: '2024-01-01T00:00:00.000Z',
  logLevel: LogLevel.INFO,
  clazz: 'TestClass',
  message: 'Test message',
  values: [],
});

// WebviewLogReceiver.test.ts - NEARLY IDENTICAL (only message differs)
const createTestLogEntry = (): LogEntry => ({
  sequenceNum: 1,
  origin: ClientLogOrigin.WEBVIEW_MAIN,
  timestamp: '2024-01-01T00:00:00.000Z',
  logLevel: LogLevel.INFO,
  clazz: 'TestClass',
  message: 'Test message from webview',  // Slight variation
  values: [],
});
```

**Knowledge Duplication Assessment:**
These three functions represent **the same knowledge** - how to create a valid test `LogEntry`. If the `LogEntry` structure changes (e.g., a new required field is added), all three locations would need to be updated in the same way. This is the classic scenario where DRY applies.

**Recommendation:**
Create a shared test utility file, for example:
- `thorg-vscode-shared-ts/src/testing/createTestLogEntry.ts` (if test utilities should be shared)
- Or a collocated `testUtils.ts` if the project prefers test utilities near their usage

This is marked IMPORTANT rather than CRITICAL because:
1. Test code duplication is less impactful than production code duplication
2. The affected surface area is small (3 files)
3. The fix is straightforward

---

### NOT A VIOLATION: `getOutForClass()` vs `getLogSink()` in MainOutFactory

**Observation:**
`MainOutFactory` has two methods that both create sink arrays:

```typescript
// getOutForClass
const sinks: LogSink[] = [this.outputChannelLogSink, this.winstonDailyRotatingFileSink];
const aggregateSink = new AggregateSink(sinks);

// getLogSink
return new AggregateSink([
  NoThrowLogSinkDecorator.wrap(this.outputChannelLogSink),
  NoThrowLogSinkDecorator.wrap(this.winstonDailyRotatingFileSink),
]);
```

**Assessment:**
This is **NOT a DRY violation**. These represent **different knowledge**:
- `getOutForClass()` creates sinks for internal extension logging (does not wrap with `NoThrowLogSinkDecorator` because `OutGeneral` handles errors)
- `getLogSink()` creates sinks for external webview log forwarding (must wrap with `NoThrowLogSinkDecorator` because the caller cannot handle sink errors)

The two methods have **different error handling semantics** and would **change independently**. For example, if we wanted to add filtering to webview logs but not extension logs, only `getLogSink()` would change.

---

### NOT A VIOLATION: WebviewLogSink vs WebviewLogReceiver

**Observation:**
`WebviewLogSink` (webview side) and `WebviewLogReceiver` (extension side) both deal with `LogMessage` and `LogEntry`.

**Assessment:**
This is **NOT a DRY violation**. They represent **opposite ends of a communication boundary**:
- `WebviewLogSink`: Serializes and sends (producer)
- `WebviewLogReceiver`: Receives and forwards (consumer)

These are different responsibilities that happen to use the same data types. Changes would be **asymmetric** - a change to how messages are sent doesn't require a matching change to how they're received (as long as the contract remains the same).

---

### NOT A VIOLATION: Inline OutFactory in webview/index.tsx

**Observation:**
The webview creates an `OutFactory` inline rather than using a dedicated class:

```typescript
const webviewOutFactory: OutFactory = {
  getOutForClass(className: string): Out {
    return new OutGeneral(className, webviewLogSink, logLevelProvider, logEntryFactory);
  },
};
```

**Assessment:**
This is **NOT a DRY violation**. The inline factory is:
1. Specific to the webview context (uses `webviewLogSink`)
2. Simpler than `MainOutFactory` (no file logging, no async initialization)
3. Different enough that extracting a shared base class would add complexity without benefit

This follows KISS/PARETO - the webview's needs are different enough to warrant its own implementation.

---

## Summary

| Category | Count | Details |
|----------|-------|---------|
| CRITICAL | 0 | - |
| IMPORTANT | 1 | Test factory `createTestLogEntry()` duplicated in 3 files |
| OPTIONAL | 0 | - |

The implementation is clean from a DRY perspective. The only actionable item is the duplicated test utility function, which should be extracted to a shared location to prevent maintenance burden when `LogEntry` structure changes.

**Verdict: PASS**

The codebase correctly distinguishes between:
- Code that looks similar but represents different knowledge (acceptable)
- Code that represents the same knowledge (should be deduplicated - identified 1 case in test code)
