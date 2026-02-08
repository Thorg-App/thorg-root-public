# Implementation Plan: Clear All Saved Data Dev Command

## Task Understanding
Create a dev sub-command that clears ALL thorg-related saved data to allow testing a fresh onboarding flow:
- EULA acceptance triggers again
- Username/machine name wizard runs
- First-run walkthrough opens

## Codebase Recon

### Data to Clear:
1. **Username** - `thorg.startupSetup.thorgUsername` - VSCode workspace configuration (Global target)
2. **Machine Name** - `thorg.startupSetup.machineName` - VSCode workspace configuration (Global target)
3. **Java Executable Path** - `thorg.startupSetup.javaExecutablePath` - VSCode workspace configuration (Global target)
4. **Extension Run State** - `thorg.extensionRunInfo` - VSCode globalState (via `ExtensionRunManagerVSC.reset()`)
5. **EULA Acceptance** - `thorg.eulaAcceptance` - VSCode globalState (via `EulaAcceptanceManagerVSC.reset()`)

### Existing Patterns:
- `ClearExtensionRunStateDSC` - Reference implementation for dev sub-commands
- `DevSubCommand` interface - `uniqueName`, `description?`, `func(): Promise<void>`
- Registration in `RunDevSubCommand.registerDevSubCommands()`
- `EulaAcceptanceManagerVSC` has `reset()` method
- `ExtensionRunManagerVSC` has `reset()` method

### Design Decision (SRP + DRY):
Instead of duplicating logic, I:
1. Created `ClearAllSavedDataDSC` that orchestrates clearing all data
2. Reused `ExtensionRunManagerVSC.reset()` and `EulaAcceptanceManagerVSC.reset()`
3. Created private helper method `clearStartupSetupConfig()` for clearing VSCode config values

## Plan

**Goal**: Create a dev command that clears ALL thorg-related saved data for fresh onboarding testing

**Steps**:
- [x] Read and understand existing `ClearExtensionRunStateDSC`
- [x] Read and understand `EulaAcceptanceManagerVSC`
- [x] Read and understand `StartupSetupConfigNoDefaultsStoreVSC`
- [x] Create `ClearAllSavedDataDSC.ts` implementing `DevSubCommand`
- [x] Clear startup setup config values (username, machineName, javaExecutablePath)
- [x] Clear extension run state via existing manager
- [x] Clear EULA acceptance via existing manager
- [x] Register the command in `RunDevSubCommand`
- [x] Run `./compile.sh` to verify compilation
- [x] Write tests for the new command
- [x] Run all tests to verify no regressions

**Files created/modified**:
- `src/vscode/commands/dev/sub/commands/ClearAllSavedDataDSC.ts` (created)
- `src/vscode/commands/dev/sub/commands/ClearAllSavedDataDSC.test.ts` (created)
- `src/vscode/commands/dev/RunDevSubCommand.ts` (modified - added import and registration)

## Progress
- [x] Implementation complete
- [x] Tests pass (7/7)
- [x] All project tests pass
- [x] Compilation successful
