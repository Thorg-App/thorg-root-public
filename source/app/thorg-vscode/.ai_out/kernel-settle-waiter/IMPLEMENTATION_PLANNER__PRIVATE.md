# Implementation Planner: Private Context

## Feature: kernel-settle-waiter

## Internal State

### Analysis Completed
- [x] Read AsgardProgressReporter interface and pattern
- [x] Read AsgardProgressExecutor interface (callback-based pattern)
- [x] Read VSCodeProgressExecutor implementation
- [x] Read AwaitSettledApiRequest/Response data types
- [x] Read ThorgServerClient interface (awaitSettled method)
- [x] Read UserNotifierL0 for error notification pattern
- [x] Read ThorgBaseError for exception patterns
- [x] Verified WaiterForKernelToSettle directory exists (empty)
- [x] Verified layer constraints (shared-ts is NodeJS-free)

### Key Patterns Identified

1. **Executor Pattern**: `AsgardProgressExecutor.execute(operation, options)`
   - Takes callback, handles progress lifecycle
   - Returns result from callback

2. **Factory Pattern**: `VSProgressExecutorFactory`, `AsgardQuickConfirmationFactory`
   - Creates configured instances

3. **Result Enums**: `ConfirmationResult` uses enum over boolean
   - Self-documenting code

4. **Error Handling**:
   - `ThorgBaseError` with structured `Val` values
   - `OperationCancelledError` for cancellation
   - `UserNotifierL0` for user-facing messages

5. **Directory Structure**:
   - `data/` subdirectory for request/response types
   - `index.ts` barrel exports
   - VSC implementations in `src/vscode/userIO/outputToUser/`

### Design Decisions Made

1. **Simple executor vs callback-based**: Chose simple because operation is fixed
2. **Result type vs exceptions**: Chose result type because timeout is expected
3. **Separate error message**: Keep structured for future i18n
4. **No NoOp implementation**: Not needed yet (unlike AsgardProgressReporter which has testing needs)

### Concerns Addressed

1. **NodeJS dependency**: WaiterForKernelToSettle interface goes in shared-ts (no NodeJS deps)
2. **VSCode dependency**: Implementation in thorg-vscode/src uses `vscode.window.withProgress`
3. **Webview future**: Interface is platform-agnostic, webview can implement separately

### Not Included (by design)

- Factory class (single constructor is enough)
- NoOp implementation (add when testing needs arise)
- Cancellation support (per requirements)
- Progress percentage (indeterminate spinner)
