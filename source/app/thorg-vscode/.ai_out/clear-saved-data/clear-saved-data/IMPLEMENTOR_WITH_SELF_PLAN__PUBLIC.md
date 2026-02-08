# Feature: Clear All Saved Data Dev Command

## Summary
Created a new dev sub-command `ClearAllSavedDataDSC` that clears ALL Thorg-related saved data, enabling complete fresh onboarding testing.

## What Was Done

1. **Created `ClearAllSavedDataDSC`** - A new dev sub-command that clears:
   - Extension run state (triggers first-run walkthrough)
   - EULA acceptance (triggers EULA acceptance flow)
   - Startup setup configuration:
     - `thorgUsername`
     - `machineName`
     - `javaExecutablePath`

2. **Registered the command** in `RunDevSubCommand` for access via the dev command picker

3. **Added comprehensive tests** (7 tests) covering:
   - Command metadata (name, description)
   - Clearing of each data category
   - Confirmation message display

## Files Modified

| File | Change |
|------|--------|
| `src/vscode/commands/dev/sub/commands/ClearAllSavedDataDSC.ts` | Created - new dev command |
| `src/vscode/commands/dev/sub/commands/ClearAllSavedDataDSC.test.ts` | Created - unit tests |
| `src/vscode/commands/dev/RunDevSubCommand.ts` | Modified - added import and registration |

## Usage

1. Open the command palette (Ctrl/Cmd + Shift + P)
2. Run "Thorg: Run Dev Sub Command"
3. Select "Clear All Saved Data"
4. Reload the window to experience fresh onboarding

## Design Decisions

- **DRY**: Reused existing `ExtensionRunManagerVSC.reset()` and `EulaAcceptanceManagerVSC.reset()` methods
- **SRP**: Created a single orchestrating command rather than modifying existing commands
- **Consistency**: Followed the existing `DevSubCommand` pattern used by `ClearExtensionRunStateDSC`

## Test Results

- All 7 new tests pass
- All existing project tests pass
- Compilation successful
