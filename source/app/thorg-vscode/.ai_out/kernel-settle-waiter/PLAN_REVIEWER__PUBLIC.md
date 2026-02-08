# Plan Reviewer: Public Context

## Feature: kernel-settle-waiter

## Review Outcome: APPROVED WITH MINOR REVISIONS

## Key Findings

### Architecture
- Interface in `thorg-core-shared-ts` is correct
- VSCode implementation location is correct
- Follows existing `AsgardProgressReporter` pattern well
- Dependencies (`ThorgServerClient`, `UserNotifierL0`, `OutFactory`) are all appropriate

### What Works Well
1. Result type over exceptions (timeout is expected, not exceptional)
2. Explicit `cancellable: false` matches requirements
3. Clean separation: interface vs implementation vs data types
4. Error handling covers all three outcomes appropriately

### Required Changes Before Implementation

1. **Improve error message context**
   - Current: `'Operation timed out while waiting for kernel to settle'`
   - Better: Include the original `request.message` so user knows WHAT timed out
   - Example: `\`${request.message} - timed out\``

2. **Strengthen testing approach**
   - Plan acknowledges testing is "challenging" but doesn't commit to approach
   - Recommended: Extract pure logic into testable function
   - The VSCode API wrapping is minimal; the logic handling outcomes is what needs testing

### Not Required (But Nice to Have)
- Add usage example to interface TSDoc
- Consider string literal union instead of enum (minor stylistic choice)

## Implementation Notes

The interface `WaiterForKernelToSettle` correctly abstracts the operation. VSCode calls `serverClient.awaitSettled()` directly; a future webview implementation would use message passing internally. The interface design accommodates this - implementations determine their own mechanisms.

## Files to Create (Confirmed Correct)
1. `thorg-core-shared-ts/src/core/userIO/outputToUser/WaiterForKernelToSettle/data/WaitForKernelSettledRequest.ts`
2. `thorg-core-shared-ts/src/core/userIO/outputToUser/WaiterForKernelToSettle/data/WaitForKernelSettledResult.ts`
3. `thorg-core-shared-ts/src/core/userIO/outputToUser/WaiterForKernelToSettle/data/index.ts`
4. `thorg-core-shared-ts/src/core/userIO/outputToUser/WaiterForKernelToSettle/WaiterForKernelToSettle.ts`
5. `thorg-core-shared-ts/src/core/userIO/outputToUser/WaiterForKernelToSettle/index.ts`
6. `thorg-vscode/src/vscode/userIO/outputToUser/WaiterForKernelToSettleVSC/WaiterForKernelToSettleVSC.ts`
7. `thorg-vscode/src/vscode/userIO/outputToUser/WaiterForKernelToSettleVSC/index.ts`

## Files to Modify (Confirmed Correct)
1. `thorg-core-shared-ts/src/core/userIO/outputToUser/index.ts` - add export
2. `thorg-vscode/src/vscode/userIO/outputToUser/index.ts` - add export
