# Implementation Planner: Public Context

## Feature: kernel-settle-waiter

## Key Decisions

### 1. Pattern: Simple Executor (not Callback-based)
- Unlike `AsgardProgressExecutor` which accepts a callback operation, `WaiterForKernelToSettle` is a simple method call
- Reason: We have a fixed operation (`awaitSettled`), no flexibility needed

### 2. Result Type Over Exceptions
- Returns `WaitForKernelSettledResult` with outcome enum (`SETTLED`, `TIMED_OUT`, `ERROR`)
- Reason: Timeout is expected behavior, not exceptional; caller should handle each case explicitly

### 3. Location Following Existing Pattern
- Interface: `thorg-core-shared-ts/src/core/userIO/outputToUser/WaiterForKernelToSettle/`
- VSCode impl: `thorg-vscode/src/vscode/userIO/outputToUser/WaiterForKernelToSettleVSC/`
- Follows: `AsgardProgressReporter` -> `VSCodeProgressReporter` pattern

### 4. Dependencies
- `ThorgServerClient` for calling `awaitSettled()`
- `UserNotifierL0` for showing error messages on timeout/failure
- `OutFactory` for logging

### 5. No Cancellation
- `cancellable: false` in VSCode progress options
- Interface does not expose cancellation mechanism
- Per requirements: user cannot cancel

## Interface Summary

```typescript
interface WaiterForKernelToSettle {
  waitForSettle(request: WaitForKernelSettledRequest): Promise<WaitForKernelSettledResult>;
}

interface WaitForKernelSettledRequest {
  message: string;       // "Registering vault - Indexing notes"
  timeoutMillis: number;
}

enum KernelSettleOutcome { SETTLED, TIMED_OUT, ERROR }

interface WaitForKernelSettledResult {
  outcome: KernelSettleOutcome;
  errorMessage?: string;
}
```

## Files to Create

1. `thorg-core-shared-ts/.../WaiterForKernelToSettle/data/WaitForKernelSettledRequest.ts`
2. `thorg-core-shared-ts/.../WaiterForKernelToSettle/data/WaitForKernelSettledResult.ts`
3. `thorg-core-shared-ts/.../WaiterForKernelToSettle/data/index.ts`
4. `thorg-core-shared-ts/.../WaiterForKernelToSettle/WaiterForKernelToSettle.ts`
5. `thorg-core-shared-ts/.../WaiterForKernelToSettle/index.ts`
6. `thorg-vscode/.../WaiterForKernelToSettleVSC/WaiterForKernelToSettleVSC.ts`
7. `thorg-vscode/.../WaiterForKernelToSettleVSC/index.ts`

## Files to Modify

1. `thorg-core-shared-ts/src/core/userIO/outputToUser/index.ts` - Add export
2. `thorg-vscode/src/vscode/userIO/outputToUser/index.ts` - Add export
