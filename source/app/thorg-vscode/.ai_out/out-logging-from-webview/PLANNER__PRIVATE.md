# Private Planning Notes: Webview Logging Route (Revision 2)

## Revision 2 Changes

### Feedback Response Summary

| Feedback | Response | Notes |
|----------|----------|-------|
| Circular dependency (CRITICAL) | INCORPORATED | WebviewLogSink now takes WebviewApi<unknown> directly |
| LogSink exposure (HIGH) | INCORPORATED | Added getLogSink() to MainOutFactory |
| validators.ts (MEDIUM) | INCORPORATED | Confirmed no changes needed - type guard only checks `type === 'log'` |
| Eliminate WebviewOutFactory | INCORPORATED | Factory logic inlined in index.tsx |

### Why I Agreed With All Feedback

1. **Circular Dependency Fix**: The reviewer correctly identified that `WebviewMessageHandlerImpl` requires `OutFactory`, so we cannot use `WebviewMessageHandler` in a sink that would be used by the OutFactory. Using `WebviewApi<unknown>` directly is the clean solution.

2. **LogSink Exposure**: This was an open question in my original plan. The reviewer's suggestion to add `getLogSink()` to `MainOutFactory` is the cleanest approach - it follows the existing pattern (MainOutFactory already creates AggregateSink internally) and adds minimal API surface.

3. **validators.ts**: After re-reading the code, the validator only checks `msg.type === 'log'`. Since LogMessage still has `type: 'log'`, no validation changes are needed. The compile-time TypeScript types ensure correctness.

4. **Eliminate WebviewOutFactory**: The reviewer was right - creating a separate class for something that can be 4 lines inline is unnecessary. The PARETO principle applies here.

## Key Technical Details Confirmed

### WebviewApi Already Exported

Looking at `WebviewMessageHandler.ts`, `WebviewApi<T>` is already a public type:
```typescript
export interface WebviewApi<T> {
  postMessage(message: unknown): void;
  // ... other methods
}
```

This can be imported by WebviewLogSink without any changes.

### enrichMessage() Is Available

The `enrichMessage` function in `validators.ts` adds timestamp and optional correlationId. WebviewLogSink should use this to match the existing pattern.

### NoThrowLogSinkDecorator Usage

Both in the webview (`index.tsx`) and extension (`MainOutFactory.getLogSink()`) we should wrap sinks in `NoThrowLogSinkDecorator` to prevent logging failures from crashing the application.

## Implementation Order (Recommended)

The phases can be partially parallelized:

```
Phase 1 (LogMessage type) ──┬──> Phase 2 (WebviewLogSink) ──> Phase 5 (Webview wiring)
                           │
Phase 3 (getLogSink) ──────┴──> Phase 4 (WebviewLogReceiver) ──> Phase 6 (Extension wiring)
```

Suggested grouping:
1. First commit: Phases 1, 2, 3 (types and new classes)
2. Second commit: Phases 4, 5, 6 (wiring + tests)

## Risk Assessment (Updated)

| Risk | Level | Mitigation |
|------|-------|------------|
| LogMessage type change breaks something | Low | Only used in one place currently, controlled change |
| acquireVsCodeApi() not available | Low | Standard webview pattern, well-documented |
| Serialization issues with LogEntry | Low | ValSerialized designed for JSON serialization |
| Performance impact from logging overhead | Very Low | Fire-and-forget, small payloads |

## Testing Notes

### Unit Test Strategy

For `WebviewLogSink.test.ts`:
```typescript
// Mock WebviewApi
const mockVscodeApi = {
  postMessage: vi.fn(),
};

// Test that correct LogMessage is posted
it('should post LogMessage with logEntry', async () => {
  const sink = new WebviewLogSink(mockVscodeApi);
  const logEntry = createTestLogEntry();

  await sink.logImpl(logEntry);

  expect(mockVscodeApi.postMessage).toHaveBeenCalledWith(
    expect.objectContaining({
      type: 'log',
      logEntry,
      timestamp: expect.any(Number),
    })
  );
});
```

For `WebviewLogReceiver.test.ts`:
```typescript
// Mock ExtensionMessageHandler
const mockMessageHandler = {
  on: vi.fn().mockReturnValue(() => {}),  // returns unsubscribe
};
const mockLogSink = {
  logImpl: vi.fn(),
};

it('should register log listener on construction', () => {
  new WebviewLogReceiver(mockMessageHandler, mockLogSink);
  expect(mockMessageHandler.on).toHaveBeenCalledWith('log', expect.any(Function));
});
```

## Open Items (None)

All open questions from Revision 1 have been resolved:
- LogSink injection: getLogSink() method
- Circular dependency: Direct WebviewApi injection
- WebviewOutFactory necessity: Not needed, inline factory

## Files Changed in This Revision

No new files discovered. The plan now accurately reflects:
- 2 new files (WebviewLogSink, WebviewLogReceiver)
- 4 modified files (types.ts, index.ts, MainOutFactory.ts, index.tsx)
- 2 test files
