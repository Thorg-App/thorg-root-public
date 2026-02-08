# InitializeWorkspaceCommand - Planner Output (PRIVATE)

## Iteration 2 Notes

### Key Findings from Review

1. **AsgardFileNameValidator Analysis**:
   - Location: `thorg-core-shared-ts/src/core/userIO/inputFromUser/common/AsgardInputValidator/impl/AsgardFileNameValidator/AsgardFileNameValidator.ts`
   - Rejects: empty, spaces, `< > : " / \ | ? *`, Windows reserved names, >255 chars
   - Does NOT reject: emojis, `..` alone, Unicode letters
   - Error messages already say "Vault name" - so it's intended for this use case

2. **WorkspaceConfigJsonFile Analysis**:
   - Location: `thorg-core-ts/src/core/file/file/specific/WorkspaceConfigJsonFile.ts`
   - `writeSimplified()` already handles field preservation via `cachedRawJson`
   - For NEW files (no prior read), `cachedRawJson` is null, so it just writes simplified fields
   - No need to create WorkspaceConfigWriter - existing class is sufficient

3. **Decisions Made**:
   - Emoji validation: DROPPED per PARETO (valid file names, rare use case)
   - RootMdCreator: MERGED into WorkspaceInitializer (YAGNI)
   - WorkspaceConfigWriter: REMOVED (use existing class)

### Research Findings (preserved from iteration 1)

**User Input Patterns**:
- `AsgardQuickConfirmationFactory.confirm()` - Returns `ConfirmationResult.CONFIRMED` or `ConfirmationResult.NOT_CONFIRMED`
- `AsgardQuickInputExecutor.execute()` - Returns `{ cancelled: boolean, value?: string }`
- `AsgardQuickPickFactory.create<T>()` - Returns picker with `show(choices)` method

**VSCode Implementations**:
- `AsgardQuickConfirmationFactoryVSC` in `src/vscode/userIO/inputFromUser/AsgardQuickConfirmationVSC/`
- `VSCodeQuickInputExecutor` in `src/vscode/userIO/inputFromUser/QuickInput/`
- `AsgardQuickPickFactoryVSC` in `src/vscode/userIO/inputFromUser/AsgardQuickPickVSC/`

**Command Patterns**:
- `NamedCommand` interface: `{ id: string, func: () => Promise<void>, isDevOnly?: boolean }`
- Commands registered in `ServerIndependentCommandFactory` (no server needed) or `ServerDependentCommandFactory`
- Execute other commands: `vscode.commands.executeCommand('command.id')`

**File Operations**:
- `Directory.exists()` - async check
- `Directory.mkdirs()` - create directory tree
- `AsgardFile.writeText(content)` - write file
- `AsgardFile.existsAsync()` - check existence
- `WorkspaceConfigJsonFile.writeSimplified(config)` - write workspace config

**Message with Button Pattern** (from workspaceGateCheck.ts):
```typescript
const BUTTON = 'Button Label';
const selection = await vscode.window.showInformationMessage(message, BUTTON);
if (selection === BUTTON) {
  await vscode.commands.executeCommand('command.id');
}
```

### Note ID Generation

From ask.dnc.md, Kotlin constants:
```kotlin
const val NOTE_ID_LENGTH = 25
val NOTE_ID_CHARS = ('a'..'z') + ('0'..'9') // 36 characters total
```

TypeScript implementation needs to match this exactly.

### Root.md Frontmatter

Required fields:
- `id`: 25-char note ID
- `title`: String (use "Root" for root note)
- `created`: Epoch milliseconds
- `updated`: Epoch milliseconds

Format:
```yaml
---
id: abc123def456ghi789jkl012mn
title: Root
created: 1705678901234
updated: 1705678901234
---
```

### WorkspaceConfigJsonFile Usage

Uses simplified (docless) format:
```json
{
  "vaults": {
    "notes": {}
  }
}
```

Created via:
```typescript
const configFile = new WorkspaceConfigJsonFile(configPath);
await configFile.writeSimplified({
  vaults: { [vaultRelativePath]: createVaultConfig() }
});
```

Note: `createVaultConfig()` is imported from `thorg-core-shared-ts`.

### VSCode Window Reload

Command: `workbench.action.reloadWindow`

Usage:
```typescript
await vscode.commands.executeCommand('workbench.action.reloadWindow');
```

### Walkthrough Command

From `OpenWalkthroughCommand`:
```typescript
await vscode.commands.executeCommand('thorg.walkthrough.open');
```

### Directory Structure

Workspace structure to create:
```
$START_DIR/
  .thorg/
    data/
      workspace_config.json
  {vault_name}/
    root.md
```

## Testing Patterns

### Unit Test Mocking Pattern (from RegisterVaultHandler.test.ts)

```typescript
let mockAsgardQuickConfirmationFactory: AsgardQuickConfirmationFactory;

beforeEach(() => {
  mockAsgardQuickConfirmationFactory = {
    confirm: vi.fn(),
  } as unknown as AsgardQuickConfirmationFactory;
});

// In test:
vi.mocked(mockAsgardQuickConfirmationFactory.confirm).mockResolvedValue(
  ConfirmationResult.CONFIRMED
);
```

### Integration Test Pattern (from WorkspaceConfigJsonFile.integtest.ts)

```typescript
describe('GIVEN...', () => {
  let baseTestTmpDir: string;
  let currentTestTmpDir: string;

  beforeAll(async () => {
    baseTestTmpDir = await fs.mkdtemp(path.join(os.tmpdir(), 'test-'));
  });

  afterAll(async () => {
    await fs.rm(baseTestTmpDir, { recursive: true, force: true });
  });

  beforeEach(async () => {
    currentTestTmpDir = await fs.mkdtemp(path.join(baseTestTmpDir, 'case-'));
  });

  afterEach(async () => {
    await fs.rm(currentTestTmpDir, { recursive: true, force: true });
  });
});
```

## Potential Issues

1. **Race condition**: If user triggers init twice rapidly. Mitigation: Check exists before write.

2. **Permission errors**: If directory is read-only. Mitigation: Catch and show user-friendly error.

3. **Long vault names**: Could exceed path limits on Windows. Mitigation: Use existing validator (255 char limit).

4. **Reload interrupts unsaved work**: VSCode handles this natively with save prompts.

5. **`..` as vault name**: Creates literal directory named `..`, not path traversal. Unusual but not security issue.

## Related Code Locations

| Purpose | File |
|---------|------|
| Command registration | `src/vscode/startup/commandFactory/ServerIndependentCommandFactory.ts` |
| Existing init command | `src/vscode/commands/workspace/InitializeWorkspaceCommand.ts` |
| Confirmation pattern | `src/vscode/commands/vault/DeregisterVaultHandler.ts` |
| Input pattern | `src/vscode/commands/vault/RegisterVaultHandler.ts` |
| Workspace config | `thorg-core-ts/src/core/file/file/specific/WorkspaceConfigJsonFile.ts` |
| Directory utilities | `thorg-core-ts/src/core/file/directory/Directory.ts` |
| File utilities | `thorg-core-ts/src/core/file/file/AsgardFile.ts` |
| Workspace structure | `thorg-core-ts/src/core/file/directory/specific/DirectoryWorkspace.ts` |
| Gate check (reference) | `src/vscode/startup/workspaceGateCheck.ts` |
| File name validator | `thorg-core-shared-ts/src/core/userIO/inputFromUser/common/AsgardInputValidator/impl/AsgardFileNameValidator/AsgardFileNameValidator.ts` |
