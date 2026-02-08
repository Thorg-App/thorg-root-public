# PLAN_REVIEWER Private Context

## Review Session Notes

### Files Analyzed
- `/usr/local/workplace/mirror/thorg-root-mirror-2/source/app/thorg-vscode/src/extension.ts` - Current registration pattern
- `/usr/local/workplace/mirror/thorg-root-mirror-2/source/app/thorg-vscode/src/vscode/startup/commandFactory/ServerIndependentCommandFactory.ts` - Pattern to follow
- `/usr/local/workplace/mirror/thorg-root-mirror-2/source/app/thorg-vscode/src/vscode/commands/dev/sub/commands/packageJson/impl/updaters/PackageJsonCommandsUpdater.ts` - Integration point
- `/usr/local/workplace/mirror/thorg-root-mirror-2/source/app/thorg-vscode/src/vscode/commands/workspace/InitializeWorkspaceCommand.ts` - Command implementation
- `/usr/local/workplace/mirror/thorg-root-mirror-2/source/app/thorg-vscode/src/vscode/startup/NamedCommand.ts` - Interface definition
- `/usr/local/workplace/mirror/thorg-root-mirror-2/source/app/thorg-vscode/src/vscode/startup/commandFactory/index.ts` - Export barrel

### Pattern Validation

The existing `ServerIndependentCommandFactory`:
- Constructor takes multiple dependencies
- Has `getThorgServerIndependentCommands(): NamedCommand[]` method
- Returns array of command instances

The proposed `PreInitializerServerIndependentCommandFactory`:
- Constructor takes only `OutFactory`
- Will have `getPreInitializerCommands(): NamedCommand[]` method
- Returns array containing `InitializeWorkspaceCommand`

Pattern match: CONFIRMED

### Extension.ts Analysis

Current code (lines 77-79):
```typescript
// Register the initialize workspace command early so it's available
// even when the gate check fails
registerInitializeWorkspaceCommand(context, preInitOutFactory);
```

Helper function (lines 191-199):
```typescript
function registerInitializeWorkspaceCommand(
  context: vscode.ExtensionContext,
  outFactory: OutFactory
): void {
  const command = new InitializeWorkspaceCommand(outFactory);
  context.subscriptions.push(
    vscode.commands.registerCommand(command.id, () => command.func())
  );
}
```

This will be replaced with factory-based approach. The helper function can be removed.

### PackageJsonCommandsUpdater Analysis

Current command collection (lines 85-88):
```typescript
const commands = [
  ...serverIndependentFactory.getThorgServerIndependentCommands(),
  ...serverDependentFactory.getThorgServerDependentCommands(),
];
```

Will become:
```typescript
const preInitFactory = new PreInitializerServerIndependentCommandFactory(mocks.outFactory);
const commands = [
  ...preInitFactory.getPreInitializerCommands(),
  ...serverIndependentFactory.getThorgServerIndependentCommands(),
  ...serverDependentFactory.getThorgServerDependentCommands(),
];
```

### Potential Issues Considered

1. **CommandTitleGenerator**: Checked that commands need titles generated. The `InitializeWorkspaceCommand` has ID `thorg.workspace.initialize`. Need to verify `CommandTitleGenerator` handles this pattern.

2. **isDevOnly property**: `InitializeWorkspaceCommand` does not set `isDevOnly`, so it will be visible to all users. This is correct for a workspace initialization command.

3. **Mock availability**: `createDependencyMocks()` provides `outFactory` which is used by both existing factories.

### Verdict Rationale

APPROVED WITH MINOR REVISIONS because:
- Plan is correct and complete
- Follows patterns exactly
- Minor naming suggestions are optional
- No architectural issues
- Low risk refactoring
