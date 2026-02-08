# Implementation Plan: WaiterForKernelToSettle

## Summary

Create a `WaiterForKernelToSettle` abstraction that waits for the thorg kernel to settle after operations (like vault registration), showing an indeterminate progress bar to the user. The abstraction follows the existing patterns in the codebase: interface in `thorg-core-shared-ts`, VSCode implementation in `thorg-vscode/src`.

## Approach

**Chosen Approach: Executor Pattern (following `AsgardProgressExecutor`)**

The abstraction will be a simple executor that:
1. Shows an indeterminate progress spinner with a message
2. Calls `ThorgServerClient.awaitSettled()` under the hood
3. Returns a result indicating success or failure
4. Does NOT support cancellation (per requirements)

**Why this approach:**
- Follows existing patterns (`AsgardProgressExecutor`, `AsgardQuickConfirmationFactory`)
- Simple interface - caller provides message and timeout, gets result
- Separation of concerns: progress display is delegated to platform-specific implementations
- PARETO: Achieves 100% of requirements with minimal complexity

**Alternatives Considered:**
1. **Callback-based approach** (like `AsgardProgressExecutor.execute(operation, options)`) - Rejected because we have a fixed operation (awaitSettled), no need for flexibility
2. **Throw on failure** - Rejected because timeout is expected behavior, not exceptional; return result type instead

## Interface Design

### Core Interface (`thorg-core-shared-ts`)

```typescript
// WaiterForKernelToSettle/data/WaitForKernelSettledRequest.ts
export interface WaitForKernelSettledRequest {
  /** Message to display while waiting (e.g., "Registering vault - Indexing notes") */
  message: string;
  /** Maximum time to wait in milliseconds */
  timeoutMillis: number;
}

// WaiterForKernelToSettle/data/WaitForKernelSettledResult.ts
export enum KernelSettleOutcome {
  /** Kernel settled successfully within timeout */
  SETTLED = 'SETTLED',
  /** Kernel did not settle within timeout */
  TIMED_OUT = 'TIMED_OUT',
  /** Error occurred while waiting */
  ERROR = 'ERROR',
}

export interface WaitForKernelSettledResult {
  outcome: KernelSettleOutcome;
  /** Error message if outcome is ERROR */
  errorMessage?: string;
}

// WaiterForKernelToSettle/WaiterForKernelToSettle.ts
export interface WaiterForKernelToSettle {
  /**
   * Wait for kernel to settle, showing progress to user.
   *
   * Shows an indeterminate progress spinner with the provided message.
   * Does NOT support cancellation - user must wait for completion or timeout.
   */
  waitForSettle(request: WaitForKernelSettledRequest): Promise<WaitForKernelSettledResult>;
}
```

### VSCode Implementation (`thorg-vscode/src`)

```typescript
// vscode/userIO/outputToUser/WaiterForKernelToSettleVSC/WaiterForKernelToSettleVSC.ts
export class WaiterForKernelToSettleVSC implements WaiterForKernelToSettle {
  constructor(
    private readonly serverClient: ThorgServerClient,
    private readonly userNotifier: UserNotifierL0,
    private readonly outFactory: OutFactory
  ) {}

  async waitForSettle(request: WaitForKernelSettledRequest): Promise<WaitForKernelSettledResult> {
    // Use vscode.window.withProgress with non-cancellable progress
    // On timeout/error: show message via userNotifier
    // Return appropriate result
  }
}
```

## File Structure

```
thorg-core-shared-ts/src/core/userIO/outputToUser/WaiterForKernelToSettle/
  index.ts
  WaiterForKernelToSettle.ts          # Interface
  data/
    index.ts
    WaitForKernelSettledRequest.ts
    WaitForKernelSettledResult.ts

thorg-vscode/src/vscode/userIO/outputToUser/WaiterForKernelToSettleVSC/
  index.ts
  WaiterForKernelToSettleVSC.ts       # VSCode implementation
```

## Implementation Steps

### Step 1: Create Data Types (thorg-core-shared-ts)

**Files to create:**
- `thorg-core-shared-ts/src/core/userIO/outputToUser/WaiterForKernelToSettle/data/WaitForKernelSettledRequest.ts`
- `thorg-core-shared-ts/src/core/userIO/outputToUser/WaiterForKernelToSettle/data/WaitForKernelSettledResult.ts`
- `thorg-core-shared-ts/src/core/userIO/outputToUser/WaiterForKernelToSettle/data/index.ts`

**Details:**
```typescript
// WaitForKernelSettledRequest.ts
export interface WaitForKernelSettledRequest {
  /** Message to display while waiting (e.g., "Registering vault - Indexing notes") */
  message: string;
  /** Maximum time to wait in milliseconds */
  timeoutMillis: number;
}

// WaitForKernelSettledResult.ts
export enum KernelSettleOutcome {
  SETTLED = 'SETTLED',
  TIMED_OUT = 'TIMED_OUT',
  ERROR = 'ERROR',
}

export interface WaitForKernelSettledResult {
  outcome: KernelSettleOutcome;
  /** Error message if outcome is ERROR */
  errorMessage?: string;
}

// data/index.ts
export * from './WaitForKernelSettledRequest';
export * from './WaitForKernelSettledResult';
```

### Step 2: Create Interface (thorg-core-shared-ts)

**Files to create:**
- `thorg-core-shared-ts/src/core/userIO/outputToUser/WaiterForKernelToSettle/WaiterForKernelToSettle.ts`
- `thorg-core-shared-ts/src/core/userIO/outputToUser/WaiterForKernelToSettle/index.ts`

**Details:**
```typescript
// WaiterForKernelToSettle.ts
import { WaitForKernelSettledRequest, WaitForKernelSettledResult } from './data';

/**
 * Waits for kernel to settle after operations, showing progress to user.
 *
 * Used after operations that trigger asynchronous kernel processing
 * (e.g., vault registration, file modifications) to ensure consistency
 * before proceeding.
 *
 * Implementation displays an indeterminate progress spinner.
 * Cancellation is NOT supported.
 */
export interface WaiterForKernelToSettle {
  /**
   * Wait for kernel to settle, showing progress to user.
   *
   * @param request - Contains message to display and timeout
   * @returns Result indicating whether kernel settled, timed out, or errored
   */
  waitForSettle(request: WaitForKernelSettledRequest): Promise<WaitForKernelSettledResult>;
}

// index.ts
export * from './data';
export * from './WaiterForKernelToSettle';
```

### Step 3: Update Exports (thorg-core-shared-ts)

**File to modify:**
- `thorg-core-shared-ts/src/core/userIO/outputToUser/index.ts`

**Change:**
Add: `export * from './WaiterForKernelToSettle';`

### Step 4: Create VSCode Implementation

**Files to create:**
- `thorg-vscode/src/vscode/userIO/outputToUser/WaiterForKernelToSettleVSC/WaiterForKernelToSettleVSC.ts`
- `thorg-vscode/src/vscode/userIO/outputToUser/WaiterForKernelToSettleVSC/index.ts`

**Implementation details:**
```typescript
// WaiterForKernelToSettleVSC.ts
import vscode from 'vscode';
import {
  WaiterForKernelToSettle,
  WaitForKernelSettledRequest,
  WaitForKernelSettledResult,
  KernelSettleOutcome,
  ThorgServerClient,
  UserNotifierL0,
  OutFactory,
  Out,
  ValError,
} from 'thorg-core-shared-ts';

export class WaiterForKernelToSettleVSC implements WaiterForKernelToSettle {
  private readonly out: Out;

  constructor(
    private readonly serverClient: ThorgServerClient,
    private readonly userNotifier: UserNotifierL0,
    private readonly outFactory: OutFactory
  ) {
    this.out = outFactory.getOutForClass('WaiterForKernelToSettleVSC');
  }

  async waitForSettle(request: WaitForKernelSettledRequest): Promise<WaitForKernelSettledResult> {
    return vscode.window.withProgress(
      {
        location: vscode.ProgressLocation.Notification,
        title: request.message,
        cancellable: false, // Cancellation NOT supported
      },
      async (progress) => {
        try {
          const response = await this.serverClient.awaitSettled({
            timeoutMillis: request.timeoutMillis,
          });

          if (response.settled) {
            return { outcome: KernelSettleOutcome.SETTLED };
          } else {
            const errorMessage = 'Operation timed out while waiting for kernel to settle';
            this.userNotifier.showErrorMessageRaw(errorMessage);
            return {
              outcome: KernelSettleOutcome.TIMED_OUT,
              errorMessage,
            };
          }
        } catch (error) {
          const errorMessage = 'Error waiting for kernel to settle';
          this.out.errorNoWaiting(errorMessage, new ValError(error));
          this.userNotifier.showErrorMessageRaw(errorMessage);
          return {
            outcome: KernelSettleOutcome.ERROR,
            errorMessage,
          };
        }
      }
    );
  }
}

// index.ts
export * from './WaiterForKernelToSettleVSC';
```

### Step 5: Update VSCode Exports

**File to modify:**
- `thorg-vscode/src/vscode/userIO/outputToUser/index.ts`

**Change:**
Add: `export * from './WaiterForKernelToSettleVSC';`

## Dependencies & Sequencing

```
Step 1 (data types) ─┬─> Step 2 (interface) ─> Step 3 (export interface)
                     │
                     └─> Step 4 (VSCode impl) ─> Step 5 (export VSCode impl)
```

- Steps 1 must complete first (data types needed by both interface and implementation)
- Steps 2 and 4 can be done in parallel after Step 1
- Steps 3 and 5 can be done in parallel after their respective predecessors
- Compile and test should run after all steps

## Testing Strategy

### Unit Tests (thorg-core-shared-ts)

**Location:** `thorg-core-shared-ts/src/core/userIO/outputToUser/WaiterForKernelToSettle/WaiterForKernelToSettle.test.ts`

No unit tests needed for pure interface - it has no logic.

### Unit Tests (thorg-vscode)

**Location:** `thorg-vscode/src/vscode/userIO/outputToUser/WaiterForKernelToSettleVSC/WaiterForKernelToSettleVSC.test.ts`

Testing via `vscode.window.withProgress` is challenging due to VSCode API dependencies. Consider:

1. **Integration test approach** - Test with real VSCode extension host
2. **Mock-based approach** - Create test double for `ThorgServerClient`

**Recommended test cases:**
```typescript
describe('WaiterForKernelToSettleVSC', () => {
  describe('GIVEN server returns settled=true', () => {
    it('THEN returns SETTLED outcome', async () => {
      // Mock serverClient.awaitSettled to return { settled: true }
    });
  });

  describe('GIVEN server returns settled=false', () => {
    it('THEN returns TIMED_OUT outcome', async () => {});
    it('THEN shows error message to user', async () => {});
  });

  describe('GIVEN server throws error', () => {
    it('THEN returns ERROR outcome', async () => {});
    it('THEN shows error message to user', async () => {});
  });
});
```

**Note:** Due to VSCode API mocking complexity, a `.vscode-test.ts` integration test may be more practical than unit tests with mocks.

## Documentation Updates

1. **No CLAUDE.md updates required** - This is a straightforward addition following existing patterns
2. **TSDoc on interface** - Already included in interface design above
3. **Example usage in TSDoc** - Consider adding to `WaiterForKernelToSettle` interface

## Error Handling Strategy

| Scenario | Handling |
|----------|----------|
| Server returns `settled: true` | Return `{ outcome: SETTLED }` |
| Server returns `settled: false` (timeout) | Show error via `userNotifier`, return `{ outcome: TIMED_OUT, errorMessage }` |
| Server throws exception | Log error via `out.errorNoWaiting`, show error via `userNotifier`, return `{ outcome: ERROR, errorMessage }` |
| Network/connection error | Same as server exception |

**Key decisions:**
- **No throwing** - Timeout is expected, not exceptional
- **User notification** - Always notify user on failure (they need to know something went wrong)
- **Logging** - Only log on actual errors (not timeouts)
- **Result type** - Caller can decide how to handle each outcome

## Open Questions

None - requirements are clear.

## Risks & Mitigations

| Risk | Mitigation |
|------|------------|
| VSCode mocking complexity for tests | Use integration tests (`.vscode-test.ts`) or minimal mocking |
| Message format requirements may change | Interface accepts string - flexible for future formatting |
| Webview implementation needed later | Interface is platform-agnostic; webview can implement `WaiterForKernelToSettle` with its own progress mechanism |

## Future Considerations (Not in Scope)

1. **Webview implementation** - Will need separate implementation using React-based progress components
2. **Progress updates from server** - If server ever provides progress percentage, `WaiterForKernelToSettle` interface may need extension
3. **Cancellation support** - Currently explicitly not supported; interface designed to allow future addition if needed (add optional `cancellable` to request)
