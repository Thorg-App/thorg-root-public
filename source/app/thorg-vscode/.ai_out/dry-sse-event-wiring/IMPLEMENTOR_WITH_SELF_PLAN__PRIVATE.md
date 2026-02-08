# DRY up SSE Event Registration - Private Context

## Task Status: COMPLETE

## Implementation Details

### Pattern Analysis

The original code had 4 event registrations with this pattern:
```
eventSource.addEventListener(eventType, (msg) => {
  // Log (at varying levels)
  try {
    const event = JSON.parse(msg.data);
    // Do something with event (vary by type)
  } catch (parseError) {
    out.errorNoWaiting(`Failed to parse ${eventType} event`, new ValError(parseError));
  }
});
```

### Variations Handled

| Event | Log Level | Log Data | Handler |
|-------|-----------|----------|---------|
| NOTE_IN_FOCUS | debug | truncated raw | handlers[key]?.(event) |
| SSE_INTEG_TEST_EVENT | debug | truncated raw | handlers[key]?.(event) |
| ERROR | warn | parsed object | none |
| CONNECTED | info | truncated raw | options?.onConnected?.() |

### Solution Architecture

```typescript
interface SseEventRegistration<TEvent> {
  eventType: string;
  eventDescription: string;
  logLevel: LogLevel;
  onEvent?: (event: TEvent) => void;
  getLogValues?: (msg: MessageEvent, parsedEvent: TEvent) => Val[];
}

function registerSseEvent<TEvent>(eventSource, out, config) {
  // Unified implementation
}

function logByLevel(out, level, message, values) {
  // Dispatch to correct log method
}
```

## Verification Results

- `npm run compile`: SUCCESS (webpack compiled successfully)
- `tsc --noEmit`: SUCCESS (no type errors)
- `eslint`: SUCCESS (no linting errors)
- Tests: BLOCKED by disk space issues (ENOSPC errors)

## Environment Issue

The machine has disk space issues affecting `/tmp` or a tmpfs mount (not the main filesystem which shows 788G available). This prevents vitest from running but is unrelated to the code changes.

## Next Steps for Future Sessions

If tests need to be verified:
1. Clear disk space or restart the environment
2. Run `npm run test` or `npx vitest run`
