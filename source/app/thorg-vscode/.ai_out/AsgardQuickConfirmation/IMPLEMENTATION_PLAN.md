# Implementation Plan: AsgardQuickConfirmation

## Summary

Create `AsgardQuickConfirmation` - a simple, VSCode-agnostic abstraction for yes/no confirmation dialogs. The abstraction provides a clean interface for asking users confirmation questions and returning a self-documenting enumeration result (`CONFIRMED` or `NOT_CONFIRMED`). The VSC implementation will delegate to `AsgardQuickPick` internally to avoid code duplication.

## Approach

**Chosen Approach:** Interface + Factory pattern (same as `AsgardQuickPick`)

The design:
1. Define abstraction in `thorg-core-shared-ts` (VSCode-agnostic)
2. Implement in `thorg-vscode/src` using `AsgardQuickPick` delegation
3. Use enum instead of boolean for self-documenting code

**Why this approach:**
- Follows existing pattern in codebase (consistency)
- Reuses `AsgardQuickPick` for implementation (DRY)
- Swappable implementations for testing/different environments
- Simpler API than `AsgardQuickPick` for the common confirmation use case

**Alternatives considered:**
- Boolean return type: Rejected - enum is more self-documenting (`CONFIRMED` vs `true`)
- VSCode-only implementation: Rejected - breaks layering principles (Light Client)
- New VSCode API wrapper: Rejected - `AsgardQuickPick` already handles this

## Interface Definitions

### Core Abstraction (`thorg-core-shared-ts`)

```typescript
/**
 * Result of a confirmation dialog.
 * Using enum instead of boolean for self-documenting code.
 */
export enum ConfirmationResult {
  /** User confirmed (selected "Yes" or equivalent) */
  CONFIRMED = 'CONFIRMED',
  /** User declined or dismissed the dialog */
  NOT_CONFIRMED = 'NOT_CONFIRMED',
}

/**
 * Configuration for a confirmation dialog.
 */
export interface AsgardQuickConfirmationConfig {
  /** The question to ask the user (e.g., "Delete this file?") */
  question: string;

  /**
   * Optional title for the dialog.
   * Defaults to "Confirm" if not provided.
   */
  title?: string;

  /**
   * Optional labels for the confirmation choices.
   * Defaults to "Yes" and "No" if not provided.
   */
  confirmLabel?: string;
  declineLabel?: string;
}

/**
 * Simple confirmation dialog abstraction.
 *
 * Usage:
 * ```typescript
 * const factory = new AsgardQuickConfirmationFactoryVSC(quickPickFactory);
 * const result = await factory.confirm({
 *   question: 'Are you sure you want to delete this file?',
 * });
 *
 * if (result === ConfirmationResult.CONFIRMED) {
 *   // proceed with deletion
 * }
 * ```
 */
export interface AsgardQuickConfirmationFactory {
  /**
   * Show a confirmation dialog and wait for user response.
   *
   * @param config - Configuration for the confirmation dialog
   * @returns CONFIRMED if user confirmed, NOT_CONFIRMED if declined or dismissed
   */
  confirm(config: AsgardQuickConfirmationConfig): Promise<ConfirmationResult>;
}
```

### VSC Implementation

```typescript
export class AsgardQuickConfirmationFactoryVSC implements AsgardQuickConfirmationFactory {
  constructor(private readonly quickPickFactory: AsgardQuickPickFactory) {}

  async confirm(config: AsgardQuickConfirmationConfig): Promise<ConfirmationResult> {
    // Uses AsgardQuickPick internally with Yes/No choices
  }
}
```

## Implementation Steps

### Step 1: Create Core Abstraction (thorg-core-shared-ts)

1.1. Create directory: `thorg-core-shared-ts/src/core/userIO/inputFromUser/AsgardQuickConfirmation/`

1.2. Create `AsgardQuickConfirmation.ts` with:
   - `ConfirmationResult` enum
   - `AsgardQuickConfirmationConfig` interface
   - `AsgardQuickConfirmationFactory` interface

1.3. Create `index.ts` barrel export

1.4. Update parent `inputFromUser/index.ts` to export new module

### Step 2: Create VSC Implementation

2.1. Create directory: `src/vscode/userIO/inputFromUser/AsgardQuickConfirmationVSC/`

2.2. Create `AsgardQuickConfirmationFactoryVSC.ts`:
   - Implement `AsgardQuickConfirmationFactory` interface
   - Use injected `AsgardQuickPickFactory` for dialog display
   - Map Yes/No selection to `ConfirmationResult`

2.3. Create `index.ts` barrel export

2.4. Update parent `inputFromUser/index.ts` to export new module

### Step 3: Add Tests

3.1. Create test file `AsgardQuickConfirmationFactoryVSC.test.ts`:
   - Test CONFIRMED result when user selects "Yes"
   - Test NOT_CONFIRMED result when user selects "No"
   - Test NOT_CONFIRMED result when user dismisses (null return)
   - Test custom labels work correctly

### Step 4: Update Exports and Verify

4.1. Run `./compile.sh` to verify compilation
4.2. Run tests to verify implementation

## Dependencies & Sequencing

```
Step 1 (Core Abstraction)
    |
    v
Step 2 (VSC Implementation) ─── depends on ─── AsgardQuickPick (existing)
    |
    v
Step 3 (Tests)
    |
    v
Step 4 (Verify)
```

- Step 1 must complete before Step 2 (interface needed first)
- Step 2 depends on existing `AsgardQuickPick` (already exists)
- Steps 3 and 4 can begin after Step 2

## Files to Create

| File | Purpose |
|------|---------|
| `thorg-core-shared-ts/src/core/userIO/inputFromUser/AsgardQuickConfirmation/AsgardQuickConfirmation.ts` | Core abstraction (enum, config interface, factory interface) |
| `thorg-core-shared-ts/src/core/userIO/inputFromUser/AsgardQuickConfirmation/index.ts` | Barrel export |
| `src/vscode/userIO/inputFromUser/AsgardQuickConfirmationVSC/AsgardQuickConfirmationFactoryVSC.ts` | VSC implementation using AsgardQuickPick |
| `src/vscode/userIO/inputFromUser/AsgardQuickConfirmationVSC/index.ts` | Barrel export |
| `src/vscode/userIO/inputFromUser/AsgardQuickConfirmationVSC/AsgardQuickConfirmationFactoryVSC.test.ts` | Unit tests |

## Files to Modify

| File | Change |
|------|--------|
| `thorg-core-shared-ts/src/core/userIO/inputFromUser/index.ts` | Add `export * from './AsgardQuickConfirmation';` |
| `src/vscode/userIO/inputFromUser/index.ts` | Add `export * from './AsgardQuickConfirmationVSC';` |

## Testing Strategy

### Unit Tests (Vitest)

Test `AsgardQuickConfirmationFactoryVSC` with mocked `AsgardQuickPickFactory`:

1. **GIVEN** user selects "Yes" choice, **WHEN** confirm() called, **THEN** returns `CONFIRMED`
2. **GIVEN** user selects "No" choice, **WHEN** confirm() called, **THEN** returns `NOT_CONFIRMED`
3. **GIVEN** user dismisses dialog (returns null), **WHEN** confirm() called, **THEN** returns `NOT_CONFIRMED`
4. **GIVEN** custom confirm/decline labels, **WHEN** confirm() called, **THEN** labels appear in choices
5. **GIVEN** custom title provided, **WHEN** confirm() called, **THEN** title is used
6. **GIVEN** no title provided, **WHEN** confirm() called, **THEN** defaults to "Confirm"

### Mock Strategy

Create mock `AsgardQuickPickFactory` and `AsgardQuickPick` that can be configured to:
- Return specific choice (simulating user selection)
- Return null (simulating dismissal)
- Capture passed config/choices for verification

## Documentation Updates

- The interfaces themselves are self-documenting with TSDoc
- No CLAUDE.md updates needed (follows existing pattern)
- No thorg notes needed (simple utility abstraction)

## Open Questions

None - requirements are clear and pattern is well-established.

## Risks & Mitigations

| Risk | Likelihood | Impact | Mitigation |
|------|------------|--------|------------|
| API design doesn't cover future use cases | Low | Medium | Keep interface minimal; can extend later if needed |
| Mock complexity in tests | Low | Low | AsgardQuickPick mock is straightforward |

## Design Notes

### Why Enum Over Boolean

```typescript
// Boolean (harder to understand at call site):
if (confirmed) { ... }  // What does `true` mean here?

// Enum (self-documenting):
if (result === ConfirmationResult.CONFIRMED) { ... }  // Clear intent
```

### Why Factory Pattern (Not Instance Pattern)

Unlike `AsgardQuickPick` which is reusable across multiple `show()` calls, confirmation dialogs are typically one-shot operations. The factory pattern with a single `confirm()` method is simpler:

```typescript
// AsgardQuickPick (reusable instance):
const picker = factory.create<T>(config);
try {
  await picker.show(choices1);
  await picker.show(choices2);
} finally {
  picker.dispose();
}

// AsgardQuickConfirmation (one-shot):
const result = await factory.confirm(config);  // Simpler!
```

The factory internally creates and disposes the underlying `AsgardQuickPick` per call.

### Internal Implementation Detail

```typescript
async confirm(config: AsgardQuickConfirmationConfig): Promise<ConfirmationResult> {
  const picker = this.quickPickFactory.create<boolean>({
    title: config.title ?? 'Confirm',
    placeholder: config.question,
  });

  try {
    const result = await picker.show([
      { label: config.confirmLabel ?? 'Yes', data: true },
      { label: config.declineLabel ?? 'No', data: false },
    ]);

    return result?.data === true
      ? ConfirmationResult.CONFIRMED
      : ConfirmationResult.NOT_CONFIRMED;
  } finally {
    picker.dispose();
  }
}
```
