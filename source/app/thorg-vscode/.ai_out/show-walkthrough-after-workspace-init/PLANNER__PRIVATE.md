# Private Context: Show Walkthrough After Workspace Init

## Iteration Status: v2 Complete

Plan revised based on reviewer feedback. All critical and important issues addressed.

## Feedback Decisions

### ACCEPTED: Interface Placement (CRITICAL)

**Reviewer's Point:** Creating interface in `thorg-core-ts` is unnecessary since `PendingWalkthroughFlagManager` is only used within VSCode layer.

**My Analysis:** Correct. I over-abstracted. The existing patterns (`ExtensionRunManagerVSC`, `EulaAcceptanceManagerVSC`) have interfaces in `thorg-core-ts` because they ARE consumed by `thorg-core-ts` classes. This new manager is VSCode-layer only.

**Resolution:** Concrete class in `src/vscode/startup/walkthrough/PendingWalkthroughFlagManager.ts`. No interface.

### ACCEPTED: Double Walkthrough Opening (IMPORTANT)

**Reviewer's Point:** First-run + workspace-init scenario opens walkthrough twice - poor UX.

**My Analysis:** Valid concern. Original plan dismissed this as "acceptable edge case" but the fix is trivial.

**Resolution:** Added `walkthroughOpenedThisSession` boolean guard in `Initializer`. Check at start of both walkthrough-opening methods.

### ACCEPTED: consumeFlag() Pattern (OPTIONAL)

**Reviewer's Point:** Atomic check-and-clear is simpler and safer.

**My Analysis:** Good suggestion. Reduces API surface from 3 methods to 2, prevents caller from forgetting to clear.

**Resolution:** Changed to `setFlag()` + `consumeFlag()` API.

### PARTIALLY ACCEPTED: Wire Incrementally (OPTIONAL)

**Reviewer's Point:** Wire as you go instead of separate Phase 4.

**My Analysis:** Valid for reducing interface mismatch risk, but I kept logical phase groupings for clarity. Phase 2 now includes wiring to `extension.ts` and factory. Phase 4 is minimal (just `Initializer.create()`).

## Research Findings (Preserved from v1)

### Existing State Persistence Patterns

1. **`ExtensionRunManagerVSC`** (`src/vscode/startup/ExtensionRunInfo/ExtensionRunManagerVSC.ts`)
   - Uses `globalState` for first-run detection
   - Key: `thorg.extensionRunInfo`
   - Stores: `{ hasRunBefore, firstRunVersion, lastRunVersion }`
   - Excellent test pattern in `.test.ts`

2. **`EulaAcceptanceManagerVSC`** (`src/vscode/userIO/eula/EulaAcceptanceManagerVSC.ts`)
   - Uses `globalState` for EULA acceptance
   - Key: `thorg.eulaAcceptance`

### Activation Flow (from extension.ts)

```
activate()
  -> Create PreInitOutFactory
  -> Create PendingWalkthroughFlagManager <-- NEW
  -> Register pre-init commands (including InitializeWorkspaceCommand)
  -> performWorkspaceGateCheck()
     - If FAILED: showWorkspaceNotRecognizedMessage() -> return false
     - If PASSED: continue
  -> activateImpl()
     -> Initializer.create()
        -> Initializer.initialize()
           -> EULA flow
           -> Initial setup flow
           -> registerCommands()
           -> openWalkthroughIfPendingFromInit() <-- NEW (with session guard)
           -> openWalkthroughOnFirstRunIfNeeded() (existing, with guard check)
           -> scheduleLongPollServerActivation()
```

### Key Files Examined

| File | Lines | Purpose |
|------|-------|---------|
| `extension.ts` | 1-216 | Main activation, gate check, early command registration |
| `InitializeWorkspaceHandler.ts` | 1-157 | Full user flow for workspace init |
| `InitializeWorkspaceCommand.ts` | 1-39 | Command wrapper, delegates to handler |
| `PreInitializerServerIndependentCommandFactory.ts` | 1-49 | Creates early commands |
| `Initializer.ts` | 1-677 | Full initialization after gate check passes |
| `ExtensionRunManagerVSC.ts` | 1-62 | Pattern for globalState usage |
| `workspaceGateCheck.ts` | 1-110 | Gate check logic, showWorkspaceNotRecognizedMessage |

### Why workspaceState over globalState

- `globalState`: Shared across ALL workspaces - would trigger walkthrough in unrelated workspaces
- `workspaceState`: Per-workspace storage - perfect for "this workspace was just initialized"

### Dependency Chain for Flag Manager

```
extension.ts
  |
  +--> PendingWalkthroughFlagManager(context.workspaceState)
  |      |
  +--> PreInitializerServerIndependentCommandFactory(outFactory, flagManager)
  |      |
  |      +--> InitializeWorkspaceHandler(..., flagManager)
  |             calls flagManager.setFlag()
  |
  +--> Initializer.create(..., flagManager)
         |
         +--> Initializer.initialize()
                |
                +--> openWalkthroughIfPendingFromInit()
                       calls flagManager.consumeFlag()
                       sets walkthroughOpenedThisSession = true
                |
                +--> openWalkthroughOnFirstRunIfNeeded()
                       skips if walkthroughOpenedThisSession
```

### Test Pattern to Follow

From `ExtensionRunManagerVSC.test.ts`:
- Mock `vscode.ExtensionContext` with mock `globalState`/`workspaceState`
- Mock `get()` and `update()` methods
- Use `vi.fn()` for mocks
- GIVEN/WHEN/THEN structure in test descriptions

## Notes for Implementation

1. The `consumeFlag()` method should be implemented as:
   - Read flag value
   - If true, clear it (set to undefined)
   - Return the read value
   - This is atomic in the sense that once consumed, subsequent calls return false

2. The session guard `walkthroughOpenedThisSession` should be:
   - Private instance field on `Initializer`
   - Initialized to `false`
   - Set to `true` in `openWalkthroughIfPendingFromInit()` after opening
   - Checked at start of `openWalkthroughOnFirstRunIfNeeded()` for early return
