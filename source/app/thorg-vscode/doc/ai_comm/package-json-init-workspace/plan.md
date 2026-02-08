# Implementation Plan: PreInitializerServerIndependentCommandFactory

## Problem Understanding

### Goal
Make `InitializeWorkspaceCommand` discoverable by `PackageJsonCommandsUpdater.updateCommands()` so that package.json updates include it automatically.

### Current State
1. `InitializeWorkspaceCommand` is registered directly in `extension.ts` via the `registerInitializeWorkspaceCommand()` helper function
2. It implements `NamedCommand` and requires only `OutFactory` as a dependency
3. `PackageJsonCommandsUpdater` discovers commands only via:
   - `ServerIndependentCommandFactory.getThorgServerIndependentCommands()`
   - `ServerDependentCommandFactory.getThorgServerDependentCommands()`
4. `InitializeWorkspaceCommand` is not in either factory, so it's invisible to package.json updates

### Constraints
1. `InitializeWorkspaceCommand` must be registered BEFORE the gate check (so it remains available when gate fails)
2. `ServerIndependentCommandFactory` requires many dependencies (context, statusBar, userNotifierL1, vscodeGitUtil, combinedLogsCollector, notUnderSCMHomeDirectory, versionProvider, thorgActivationStartMillis)
3. `InitializeWorkspaceCommand` only needs `OutFactory`
4. The solution must work for both runtime (extension.ts) and build-time (PackageJsonCommandsUpdater)

### Assumptions
- Commands in `PreInitializerServerIndependentCommandFactory` are a special, minimal subset that can run before full initialization
- The pattern should allow for future pre-initialization commands to be added easily

---

## High-Level Architecture

### Component Overview

```
┌─────────────────────────────────────────────────────────────────┐
│                        extension.ts                              │
│                                                                  │
│  1. Create PreInitializerServerIndependentCommandFactory         │
│  2. Register pre-init commands                                   │
│  3. Gate check                                                   │
│  4. Full initialization (ServerIndependentCommandFactory, etc.)  │
└─────────────────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────────────┐
│                 PackageJsonCommandsUpdater                       │
│                                                                  │
│  Commands discovered from:                                       │
│  - PreInitializerServerIndependentCommandFactory (NEW)           │
│  - ServerIndependentCommandFactory                               │
│  - ServerDependentCommandFactory                                 │
└─────────────────────────────────────────────────────────────────┘
```

### Data Flow
1. `extension.ts` creates `PreInitializerServerIndependentCommandFactory` with minimal deps (just `OutFactory`)
2. Registers commands from factory BEFORE gate check
3. `PackageJsonCommandsUpdater` also uses `PreInitializerServerIndependentCommandFactory` with mock `OutFactory`
4. All commands (pre-init + server-independent + server-dependent) are included in package.json

### Key Interface
The new factory follows the same pattern as existing factories:
- Constructor takes dependencies
- `getCommands(): NamedCommand[]` returns the commands

---

## Implementation Phases

### Phase 1: Create PreInitializerServerIndependentCommandFactory

**Goal**: Create a new factory class for commands that need to be available before full initialization.

**Components Affected**:
- New file: `src/vscode/startup/commandFactory/PreInitializerServerIndependentCommandFactory.ts`
- Update: `src/vscode/startup/commandFactory/index.ts` (export)

**Key Steps**:
1. Create `PreInitializerServerIndependentCommandFactory` class
2. Constructor takes only `OutFactory` as parameter
3. Add `getPreInitializerCommands(): NamedCommand[]` method
4. Move `InitializeWorkspaceCommand` instantiation into this method
5. Export from index.ts

**Dependencies**: None

**Verification**:
- Compiles without errors
- Unit test passes for the factory

---

### Phase 2: Update extension.ts to Use New Factory

**Goal**: Replace direct command registration with factory-based approach.

**Components Affected**:
- `src/extension.ts`

**Key Steps**:
1. Import `PreInitializerServerIndependentCommandFactory`
2. Replace `registerInitializeWorkspaceCommand()` with factory usage:
   - Create factory instance with `preInitOutFactory`
   - Iterate over `getPreInitializerCommands()` and register each
3. Remove `registerInitializeWorkspaceCommand()` function (no longer needed)
4. Remove direct `InitializeWorkspaceCommand` import (if no longer used directly)

**Dependencies**: Phase 1

**Verification**:
- Extension activates correctly
- `thorg.workspace.initialize` command works when invoked
- Command is still available when gate check fails

---

### Phase 3: Update PackageJsonCommandsUpdater to Include Pre-Init Commands

**Goal**: Ensure package.json updates include commands from the new factory.

**Components Affected**:
- `src/vscode/commands/dev/sub/commands/packageJson/impl/updaters/PackageJsonCommandsUpdater.ts`

**Key Steps**:
1. Import `PreInitializerServerIndependentCommandFactory`
2. In `updateCommands()` method, instantiate the new factory with `mocks.outFactory`
3. Add factory's commands to the combined commands array:
   ```typescript
   const commands = [
     ...preInitFactory.getPreInitializerCommands(),  // NEW
     ...serverIndependentFactory.getThorgServerIndependentCommands(),
     ...serverDependentFactory.getThorgServerDependentCommands(),
   ];
   ```

**Dependencies**: Phase 1

**Verification**:
- Run update package.json command
- Verify `thorg.workspace.initialize` appears in package.json commands

---

### Phase 4: Verify and Clean Up

**Goal**: Ensure everything works end-to-end and remove any dead code.

**Components Affected**:
- Various files (cleanup)

**Key Steps**:
1. Run `./compile.sh` - ensure no compilation errors
2. Run `npm run test` - ensure all tests pass
3. Manually verify:
   - Extension activates correctly
   - Command appears in command palette
   - Command works when gate check fails
4. Remove any unused imports or dead code
5. Update package.json with the new command entry (run the dev command)

**Dependencies**: Phases 1-3

**Verification**:
- All tests pass
- Extension works correctly
- package.json includes the new command

---

## Technical Considerations

### Naming Convention
- Factory name: `PreInitializerServerIndependentCommandFactory`
- Method name: `getPreInitializerCommands()` (consistent with other factories' naming pattern)

### File Location
- Place in `src/vscode/startup/commandFactory/` alongside existing factories
- This follows the existing organizational pattern

### Registration Pattern
The command registration in `extension.ts` should follow the same pattern used by `Initializer.registerServerIndependentCommands()`:

```typescript
// In extension.ts, after creating preInitOutFactory:
const preInitFactory = new PreInitializerServerIndependentCommandFactory(preInitOutFactory);
preInitFactory.getPreInitializerCommands().forEach((namedCommand) => {
  context.subscriptions.push(
    vscode.commands.registerCommand(namedCommand.id, () => namedCommand.func())
  );
});
```

### Error Handling
- The factory itself should not throw during construction
- Commands should handle their own errors internally
- This matches the existing pattern

### Future Extensibility
- Other commands that need to be available before full initialization can be added to this factory
- Example: A "show logs" command that works even when initialization fails

---

## Testing Strategy

### Unit Tests
1. **PreInitializerServerIndependentCommandFactory.test.ts**:
   - Factory instantiates without error
   - `getPreInitializerCommands()` returns array containing `InitializeWorkspaceCommand`
   - Command has correct ID (`thorg.workspace.initialize`)

### Integration Tests
1. Verify command is registered in VS Code context
2. Verify command executes without error
3. Verify command appears in package.json after running update command

### Manual Testing
1. Start extension in development mode
2. Open command palette
3. Search for "Initialize Workspace"
4. Verify command appears and executes

### Edge Cases
1. Gate check fails - command should still be available
2. Multiple workspaces - command should work in any workspace context
3. No workspace open - command should handle gracefully

---

## Open Questions / Decisions Needed

None identified. The solution follows established patterns and requires no new architectural decisions.

---

## Summary

This is a straightforward refactoring that:
1. Extracts command creation from `extension.ts` into a proper factory
2. Makes the factory usable by both runtime and build-time code
3. Follows existing patterns exactly
4. Requires minimal changes (approximately 4 files touched)

The implementation is low-risk and high-value - it brings `InitializeWorkspaceCommand` into the standard command discovery mechanism without changing its behavior.
