# Implementation Review - Private Notes

## Review Context
- Reviewed file: `thorg-core-shared-ts/src/core/thorgClient/sse/sseEventWiring.ts`
- Branch: `dry-up`
- Date: 2026-01-21

## Review Approach
1. Read implementor's public summary
2. Read full implementation
3. Compared with git diff against master to understand changes
4. Checked usage in `ThorgSSEClientImpl.ts`
5. Reviewed deep memories for logging conventions

## Key Observations

### DRY Achievement
- Successfully extracted common pattern into `registerSseEvent<TEvent>()` generic function
- 4 event registrations now use the common helper
- Eliminated duplicated try/catch, logging, and JSON parsing boilerplate

### Type Safety Analysis
- Generic `<TEvent>` parameter preserves type safety for parsed events
- `SseEventRegistration<TEvent>` interface provides good type constraints
- One concern: The `registerSseEvent<unknown>` for CONNECTED event loses type information (acceptable since payload not used)

### Correctness Check
- Original logged BEFORE parsing, new implementation logs AFTER parsing
- This changes behavior slightly: if parsing fails, no "received" log is emitted in new version
- However, error logging still happens, so this seems acceptable

### Standards Compliance
- Follows structured logging with `Val` and `ValType`
- Uses specific `ValType` values (SSE_EVENT_TYPE, SSE_EVENT_DATA, etc.)
- Uses `readonly` properties in interface
- No console.log usage

## Items to Flag
1. Minor: `logByLevel` has no default case - TypeScript exhaustiveness checking handles this, but ESLint might complain
2. Minor: Could consider whether `logByLevel` should be exported or kept private (currently private - good)
3. Very minor: Error message embeds event type in string "Failed to parse ${config.eventType} event" - technically values in strings
