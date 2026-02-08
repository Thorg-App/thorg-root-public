# PLANNER Public Context: PreInitializerServerIndependentCommandFactory

## Task Summary
Add `PreInitializerServerIndependentCommandFactory` to make `InitializeWorkspaceCommand` discoverable by `UpdatePackageJsonCommand`.

## Key Files

| File | Purpose |
|------|---------|
| `src/vscode/startup/commandFactory/PreInitializerServerIndependentCommandFactory.ts` | NEW - Factory for pre-init commands |
| `src/vscode/startup/commandFactory/index.ts` | UPDATE - Export new factory |
| `src/extension.ts` | UPDATE - Use factory instead of direct registration |
| `src/vscode/commands/dev/sub/commands/packageJson/impl/updaters/PackageJsonCommandsUpdater.ts` | UPDATE - Include new factory in command discovery |

## Implementation Overview

### Phase 1: Create Factory
Create `PreInitializerServerIndependentCommandFactory`:
- Constructor takes `OutFactory`
- Method `getPreInitializerCommands(): NamedCommand[]` returns `[new InitializeWorkspaceCommand(outFactory)]`
- Export from `index.ts`

### Phase 2: Update extension.ts
Replace direct registration:
```typescript
// Before:
registerInitializeWorkspaceCommand(context, preInitOutFactory);

// After:
const preInitFactory = new PreInitializerServerIndependentCommandFactory(preInitOutFactory);
preInitFactory.getPreInitializerCommands().forEach((namedCommand) => {
  context.subscriptions.push(
    vscode.commands.registerCommand(namedCommand.id, () => namedCommand.func())
  );
});
```
Remove `registerInitializeWorkspaceCommand` function.

### Phase 3: Update PackageJsonCommandsUpdater
Add new factory to command collection:
```typescript
const preInitFactory = new PreInitializerServerIndependentCommandFactory(mocks.outFactory);
const commands = [
  ...preInitFactory.getPreInitializerCommands(),
  ...serverIndependentFactory.getThorgServerIndependentCommands(),
  ...serverDependentFactory.getThorgServerDependentCommands(),
];
```

### Phase 4: Verify
- Run `./compile.sh`
- Run `npm run test`
- Verify command appears in package.json

## Architecture Decision
The new factory follows the exact same pattern as `ServerIndependentCommandFactory` and `ServerDependentCommandFactory`, just with minimal dependencies (only `OutFactory`). This maintains consistency while solving the discoverability problem.

## Risks
None identified. This is a straightforward refactoring with no behavioral changes.
