# PLANNER Private Context: PreInitializerServerIndependentCommandFactory

## Analysis Notes

### Why This Problem Exists
The command registration architecture evolved organically:
1. Original design had all commands registered via Initializer (after gate check passes)
2. `InitializeWorkspaceCommand` was added later and needed to work BEFORE gate check
3. Quick solution was direct registration in `extension.ts`
4. This bypassed the factory pattern, causing the discoverability gap

### Alternative Approaches Considered

#### Option A: Add to ServerIndependentCommandFactory
- **Rejected**: Would require passing all dependencies just to create one simple command
- Those dependencies aren't available when we need to register `InitializeWorkspaceCommand`

#### Option B: Make Initializer create ServerIndependentCommandFactory earlier
- **Rejected**: Violates the gate check timing requirement
- Would require significant architectural changes

#### Option C: Create PreInitializerServerIndependentCommandFactory (CHOSEN)
- **Accepted**: Minimal dependencies, follows existing patterns
- Clean separation of concerns
- Easy to extend for future pre-init commands

### Implementation Details I Didn't Put in Public Plan

1. **Mock compatibility**: The `dependency-mocks.ts` already has `outFactory` mocked, so no changes needed there.

2. **Command registration pattern in extension.ts**: Uses a different pattern than Initializer:
   - Initializer uses `commandRegistrationHandler.register(namedCommand)`
   - extension.ts directly calls `vscode.commands.registerCommand()` and adds to `context.subscriptions`
   - This is correct because `commandRegistrationHandler` doesn't exist yet at pre-init time

3. **Test file**: Should add `PreInitializerServerIndependentCommandFactory.test.ts` but this is optional if time-constrained.

4. **Package.json update**: After implementation, need to actually run the update command to modify package.json.

### Potential Future Work
- Other pre-init commands could include:
  - "Show Thorg Logs" (useful when initialization fails)
  - "Report Bug" (useful when initialization fails)
  - "Check Thorg Status" (useful for debugging)

### Code Snippets for Reference

#### Current registerInitializeWorkspaceCommand (to be removed):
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

#### New factory class structure:
```typescript
export class PreInitializerServerIndependentCommandFactory {
  constructor(private readonly outFactory: OutFactory) {}

  getPreInitializerCommands(): NamedCommand[] {
    return [new InitializeWorkspaceCommand(this.outFactory)];
  }
}
```

### Testing Considerations
- The factory is simple enough that a single test verifying command ID might be overkill
- However, following project patterns, a test file should exist
- Keep test simple: verify commands are returned and have expected IDs

### Risk Assessment
- **Risk**: Breaking existing functionality
- **Mitigation**: The `InitializeWorkspaceCommand` behavior doesn't change at all; only how it's instantiated changes
- **Probability**: Very low

### Time Estimate
- Phase 1: 10 minutes
- Phase 2: 10 minutes
- Phase 3: 5 minutes
- Phase 4: 10 minutes
- **Total**: ~35 minutes for a careful implementation
