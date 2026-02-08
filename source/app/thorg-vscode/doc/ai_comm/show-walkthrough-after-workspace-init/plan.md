# Implementation Plan: Show Walkthrough After Successful Workspace Init

## Revision History

| Version | Date | Changes |
|---------|------|---------|
| v2 | 2026-01-20 | Addressed reviewer feedback: removed thorg-core-ts interface, added double-open guard, simplified to consumeFlag() pattern |
| v1 | 2026-01-20 | Initial plan |

## Feedback Resolution

### [CRITICAL] Interface Placement - ACCEPTED

**Issue:** Plan proposed creating interface in `thorg-core-ts`, but the manager is only used within VSCode layer.

**Resolution:** Keep implementation entirely in `thorg-vscode`. No interface needed. The class `PendingWalkthroughFlagManager` will be a concrete class in `src/vscode/startup/walkthrough/`.

**Rationale:** KISS principle - don't create abstractions when there's only one implementation and no cross-layer usage.

### [IMPORTANT] Double Walkthrough Opening - ACCEPTED

**Issue:** If BOTH first-run AND pending-init are true, walkthrough opens twice.

**Resolution:** Add session-level `walkthroughOpenedThisSession` flag in `Initializer`. Check before each walkthrough open attempt.

**Rationale:** Simple guard prevents confusing UX without adding complexity.

### [OPTIONAL] Simpler consumeFlag() API - ACCEPTED

**Resolution:** Changed from 3 methods to 2 methods:
- `setFlag(): Promise<void>`
- `consumeFlag(): Promise<boolean>` - atomically checks AND clears

**Rationale:** More idempotent, fewer call sites, prevents forgetting to clear.

---

## 1. Problem Understanding

### Goal
After a user successfully initializes a Thorg workspace and reloads VSCode, automatically open the Getting Started walkthrough.

### Current Flow
1. User opens a non-Thorg folder in VSCode
2. Extension activates, gate check fails
3. User clicks "Initialize Workspace" (or runs command)
4. `InitializeWorkspaceHandler.handleInitialize()` runs
5. Workspace is initialized (creates `.thorg/` directory structure)
6. User is prompted to reload VSCode
7. User clicks "Reload Now" or reloads manually
8. Extension reactivates, gate check PASSES this time
9. Full initialization proceeds (EULA, setup, etc.)

### Gap
After reload, we need to detect that this is the FIRST activation after workspace initialization and open the walkthrough automatically.

### Key Constraints
- State must persist across VSCode reload
- State must be workspace-specific (not global)
- Should not interfere with the existing "first run" logic in `ExtensionRunManagerVSC`
- Prevent double walkthrough opening if both conditions true
- Simple, focused solution (80/20 principle)

## 2. High-Level Architecture

### Approach: Workspace-scoped Flag via workspaceState

Use VSCode's `workspaceState` to set a "pending walkthrough" flag BEFORE reload, then check and clear it AFTER reload.

```
[Before Reload]                          [After Reload]
InitializeWorkspaceHandler               Initializer.initialize()
        |                                        |
        v                                        v
  Set flag in workspaceState  ------>  consumeFlag() returns true:
        |                                  - Flag auto-cleared
        v                                  - Open walkthrough
  Trigger reload                           - Set session guard
                                                 |
                                                 v
                                         First-run check skipped
                                         (session guard active)
```

### Why workspaceState?
- **Workspace-specific**: Each workspace has its own state, so this won't trigger in other workspaces
- **Persists across reload**: Unlike in-memory state, survives the reload
- **Existing pattern**: Already used for EULA acceptance (see `EulaAcceptanceManagerVSC`)

### Why NOT globalState?
- `globalState` is shared across ALL workspaces
- Would incorrectly trigger walkthrough in OTHER workspaces after init

### Design Decisions

| Decision | Choice | Rationale |
|----------|--------|-----------|
| Layer | `thorg-vscode` only | Only consumed by VSCode classes, no need for abstraction |
| Storage | `workspaceState` | Workspace-specific persistence across reload |
| API | `setFlag()` + `consumeFlag()` | Atomic check-and-clear is safer and simpler |
| Double-open guard | Session-level boolean | Prevents UX bug with minimal code |

## 3. Implementation Phases

### Phase 1: Create PendingWalkthroughFlagManager

**Goal:** Create a small, focused class to manage the pending walkthrough flag.

**Components:**
- NEW: `src/vscode/startup/walkthrough/PendingWalkthroughFlagManager.ts`
- NEW: `src/vscode/startup/walkthrough/PendingWalkthroughFlagManager.test.ts`
- NEW: `src/vscode/startup/walkthrough/index.ts` (barrel export)

**Key Steps:**
1. Create concrete class using `workspaceState`
2. Implement two methods: `setFlag()`, `consumeFlag()`
3. Write unit tests following existing test patterns (see `ExtensionRunManagerVSC.test.ts`)

**Class Design:**
```typescript
// src/vscode/startup/walkthrough/PendingWalkthroughFlagManager.ts
export class PendingWalkthroughFlagManager {
  private static readonly STATE_KEY = 'thorg.pendingWalkthroughFromInit';

  constructor(private readonly workspaceState: vscode.Memento) {}

  async setFlag(): Promise<void> {
    await this.workspaceState.update(PendingWalkthroughFlagManager.STATE_KEY, true);
  }

  /**
   * Atomically checks if flag is set and clears it.
   * @returns true if flag was set (and is now cleared), false otherwise
   */
  async consumeFlag(): Promise<boolean> {
    const wasSet = this.workspaceState.get<boolean>(
      PendingWalkthroughFlagManager.STATE_KEY,
      false
    );
    if (wasSet) {
      await this.workspaceState.update(PendingWalkthroughFlagManager.STATE_KEY, undefined);
    }
    return wasSet;
  }
}
```

**Test Cases:**
- GIVEN no flag set WHEN consumeFlag THEN returns false
- GIVEN flag set WHEN consumeFlag THEN returns true AND flag is cleared
- GIVEN flag consumed WHEN consumeFlag again THEN returns false (idempotent)

**Dependencies:** None

**Verification:** Unit tests pass, TypeScript compiles

---

### Phase 2: Wire Manager and Set Flag in InitializeWorkspaceHandler

**Goal:** Create manager in extension.ts, inject into handler, set flag after successful initialization.

**Components:**
- MODIFY: `src/extension.ts` - Create manager instance
- MODIFY: `src/vscode/startup/commandFactory/PreInitializerServerIndependentCommandFactory.ts` - Accept manager
- MODIFY: `src/vscode/commands/workspace/InitializeWorkspaceHandler.ts` - Set flag
- MODIFY: `src/vscode/commands/workspace/InitializeWorkspaceHandler.test.ts` - Add tests

**Key Steps:**
1. Create `PendingWalkthroughFlagManager` in `extension.ts` early (with `context.workspaceState`)
2. Pass to `PreInitializerServerIndependentCommandFactory` constructor
3. `PreInitializerServerIndependentCommandFactory` passes to `InitializeWorkspaceHandler`
4. In handler: call `setFlag()` after successful initialization, before reload prompt

**Location in Handler (after line ~109):**
```typescript
// 4. Initialize workspace
await this.workspaceInitializer.initialize({...});

// 4.5 NEW: Set flag for post-reload walkthrough
await this.pendingWalkthroughFlagManager.setFlag();

// 5. Modal confirmation + reload
const result = await vscode.window.showInformationMessage(...);
```

**Test Cases:**
- GIVEN successful initialization WHEN handleInitialize completes THEN flag is set
- GIVEN initialization throws WHEN handleInitialize THEN flag is NOT set
- GIVEN user cancels at vault name prompt WHEN handleInitialize THEN flag is NOT set
- GIVEN user cancels confirmation WHEN handleInitialize THEN flag is NOT set

**Dependencies:** Phase 1 complete

**Verification:** Handler tests pass, flag is set only on success

---

### Phase 3: Check Flag and Open Walkthrough in Initializer

**Goal:** In the Initializer, check for pending walkthrough flag, open walkthrough if set, and prevent double-opening.

**Components:**
- MODIFY: `src/vscode/startup/Initializer.ts` - Add flag check with double-open guard

**Key Steps:**
1. Add `PendingWalkthroughFlagManager` as constructor dependency
2. Add private `walkthroughOpenedThisSession: boolean = false` field
3. Create `openWalkthroughIfPendingFromInit()` method
4. Call it BEFORE existing `openWalkthroughOnFirstRunIfNeeded()`
5. Add guard check to existing `openWalkthroughOnFirstRunIfNeeded()`

**Location in Initializer.initialize() (around line ~316):**
```typescript
// Step 3: Register Commands and Continue
this.registerCommands();

// Step 3.5 NEW: Open walkthrough if pending from workspace init
await this.openWalkthroughIfPendingFromInit();

// Step 4: Open walkthrough on first run (existing - now with guard)
await this.openWalkthroughOnFirstRunIfNeeded();
```

**New Method:**
```typescript
private walkthroughOpenedThisSession = false;

private async openWalkthroughIfPendingFromInit(): Promise<void> {
  try {
    if (await this.pendingWalkthroughFlagManager.consumeFlag()) {
      this.out.infoNoWaiting('pending_walkthrough_from_init_detected');
      await vscode.commands.executeCommand('thorg.walkthrough.open');
      this.walkthroughOpenedThisSession = true;
    }
  } catch (err: unknown) {
    // Non-critical - log and continue
    this.out.warnNoWaiting('pending_walkthrough_check_failed', new ValError(err));
  }
}
```

**Modification to Existing Method:**
```typescript
private async openWalkthroughOnFirstRunIfNeeded(): Promise<void> {
  // NEW: Skip if walkthrough already opened this session
  if (this.walkthroughOpenedThisSession) {
    return;
  }
  // ... existing logic ...
}
```

**Dependencies:** Phase 2 complete

**Verification:**
- Initializer tests verify walkthrough opens when flag is consumed
- Guard prevents double-open when both conditions true
- Manual end-to-end test works

---

### Phase 4: Final Wiring in extension.ts and Initializer.create()

**Goal:** Complete the dependency injection chain.

**Components:**
- MODIFY: `src/extension.ts` - Pass manager to Initializer.create()
- MODIFY: `src/vscode/startup/Initializer.ts` - Accept in create() factory

**Key Steps:**
1. Update `Initializer.create()` signature to accept `PendingWalkthroughFlagManager`
2. Pass from `extension.ts` to `Initializer.create()`
3. Store in `Initializer` constructor

**Dependencies:** Phase 3 complete

**Verification:** TypeScript compiles, full end-to-end test works

## 4. Technical Considerations

### Error Handling
- All operations on the flag manager should be try-caught
- Failures should log warnings but NOT block activation
- Walkthrough is non-critical UX enhancement

### Idempotency
- `consumeFlag()` is atomic check-and-clear
- Once consumed, calling again returns false
- If user reloads again, walkthrough won't reopen

### Session Guard for Double-Open Prevention
- `walkthroughOpenedThisSession` is an in-memory boolean
- Resets on each activation (new session)
- Prevents both init-pending AND first-run from opening walkthrough

## 5. Testing Strategy

### Unit Tests

**`PendingWalkthroughFlagManager.test.ts`:**
- GIVEN no flag set WHEN consumeFlag THEN returns false
- GIVEN flag set WHEN consumeFlag THEN returns true
- GIVEN flag consumed WHEN consumeFlag again THEN returns false
- GIVEN setFlag called WHEN consumeFlag THEN returns true and clears

**`InitializeWorkspaceHandler.test.ts` (additions):**
- GIVEN successful initialization WHEN handleInitialize completes THEN flag is set
- GIVEN initialization throws WHEN handleInitialize THEN flag is NOT set
- GIVEN user cancels at vault name prompt WHEN handleInitialize THEN flag is NOT set
- GIVEN user cancels at confirmation dialog WHEN handleInitialize THEN flag is NOT set

**`Initializer.test.ts` (if exists, else integration test):**
- GIVEN pending flag set WHEN initialize THEN walkthrough opens
- GIVEN pending flag NOT set WHEN initialize THEN walkthrough not opened (from this path)
- GIVEN pending flag set AND first-run true WHEN initialize THEN walkthrough opens only ONCE

### Integration Test Scenario (Manual)
1. Open a non-Thorg folder
2. Run "Initialize Workspace" command
3. Complete the initialization flow
4. Click "Reload Now"
5. Verify walkthrough opens automatically
6. Reload again - verify walkthrough does NOT open

### Edge Cases
- User cancels reload prompt -> flag persists until next successful activation
- User reloads manually (not via button) -> should still work
- Workspace already initialized -> no flag set, no walkthrough
- Initialization fails -> no flag set
- First use + workspace init -> walkthrough opens once (not twice)

## 6. File Structure Summary

```
src/
  vscode/
    startup/
      walkthrough/
        PendingWalkthroughFlagManager.ts       # NEW - concrete class
        PendingWalkthroughFlagManager.test.ts  # NEW
        index.ts                                # NEW (barrel export)
      Initializer.ts                           # MODIFY - add check + guard
      commandFactory/
        PreInitializerServerIndependentCommandFactory.ts  # MODIFY - accept manager
    commands/
      workspace/
        InitializeWorkspaceHandler.ts          # MODIFY - call setFlag()
        InitializeWorkspaceHandler.test.ts     # MODIFY - add tests
  extension.ts                                 # MODIFY - create manager, pass to factory + initializer
```

## 7. Open Questions / Decisions Needed

None - all feedback has been addressed and the approach is straightforward.

## 8. Estimated Complexity

**Low** - This is a focused feature that:
- Uses only `thorg-vscode` layer (no cross-layer concerns)
- Follows existing patterns (see `ExtensionRunManagerVSC`)
- Uses well-understood VSCode APIs (`workspaceState`)
- Has a small surface area (one new class, ~4 file modifications)
- Is non-critical if it fails (graceful degradation)

Total effort: ~2 hours for experienced developer familiar with the codebase.
