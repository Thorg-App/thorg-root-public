# Public Context: Show Walkthrough After Workspace Init

## Status: PLAN REVISED (v2)

Plan updated at `./doc/ai_comm/show-walkthrough-after-workspace-init/plan.md`

## Feedback Resolution Summary

| Feedback | Decision | Rationale |
|----------|----------|-----------|
| **[CRITICAL]** Interface in `thorg-core-ts` unnecessary | ACCEPTED | Only VSCode layer consumes this, no cross-layer abstraction needed. KISS. |
| **[IMPORTANT]** Double walkthrough opening | ACCEPTED | Added session-level `walkthroughOpenedThisSession` guard. Simple, effective. |
| **[OPTIONAL]** Simpler `consumeFlag()` API | ACCEPTED | Atomic check-and-clear is more robust than separate check/clear. |

## Key Changes in v2

1. **Removed `thorg-core-ts` interface** - `PendingWalkthroughFlagManager` is now a concrete class entirely in `thorg-vscode` layer at `src/vscode/startup/walkthrough/`

2. **Added double-open prevention** - New `walkthroughOpenedThisSession` boolean in `Initializer`:
   - Set to `true` after opening walkthrough from pending-init
   - Checked at start of `openWalkthroughOnFirstRunIfNeeded()`
   - Prevents both paths from opening walkthrough

3. **Simplified API** - Changed from 3 methods to 2:
   - `setFlag(): Promise<void>` - sets the pending flag
   - `consumeFlag(): Promise<boolean>` - atomically checks AND clears, returns whether flag was set

## Summary

This plan describes how to auto-open the Getting Started walkthrough after a user successfully initializes a Thorg workspace and reloads VSCode.

## Key Decision: Use workspaceState

The solution uses VSCode's `workspaceState` (not `globalState`) because:
- Workspace-specific: Each workspace has its own flag
- Persists across reload: Survives the window reload
- Follows existing patterns: See `EulaAcceptanceManagerVSC`

## Implementation Approach

1. **Create `PendingWalkthroughFlagManager`**: Small concrete class to manage a boolean flag in workspaceState (VSCode layer only)
2. **Set flag before reload**: In `InitializeWorkspaceHandler`, after successful init, set the flag
3. **Check flag after reload**: In `Initializer.initialize()`, consume flag and open walkthrough if set
4. **Guard against double-open**: Session-level boolean prevents walkthrough opening twice
5. **Wire dependencies**: Pass the manager through the dependency chain

## Files to Modify

| File | Change |
|------|--------|
| `src/vscode/startup/walkthrough/PendingWalkthroughFlagManager.ts` | NEW - Concrete flag manager class |
| `src/vscode/startup/walkthrough/PendingWalkthroughFlagManager.test.ts` | NEW - Unit tests |
| `src/vscode/commands/workspace/InitializeWorkspaceHandler.ts` | Add flag manager, call `setFlag()` after init |
| `src/vscode/startup/Initializer.ts` | Add `consumeFlag()` check + `walkthroughOpenedThisSession` guard |
| `src/vscode/startup/commandFactory/PreInitializerServerIndependentCommandFactory.ts` | Accept flag manager |
| `src/extension.ts` | Create flag manager, pass to factories |

## Key Code Locations

- Flag is set after: `InitializeWorkspaceHandler.ts` line ~109 (after `workspaceInitializer.initialize()`)
- Flag is consumed after: `Initializer.ts` line ~316 (after `registerCommands()`)
- Guard check in: `openWalkthroughOnFirstRunIfNeeded()` (early return if already opened)

## Risks

- **Low**: All operations are try-caught; failures log warnings but don't block activation
- **Mitigated**: Double-open edge case now handled with session guard

## Ready For

- [x] Implementation
