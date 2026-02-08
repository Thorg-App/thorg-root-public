# Implementation Plan: Vault Registration Flow (`thorg.vault.register`)

## Summary

- Add a new VSCode command `thorg.vault.register` that allows users to either register an existing unregistered vault or create a new vault from scratch
- Initial quick pick presents two choices: "Add existing unregistered vault" and "Create new vault"
- For existing vaults: fetch from server, display picker with truncated labels, register selected vault, open root.md
- For new vaults: prompt for name with file-name validation, create at workspace root, open root.md
- Follow established patterns from `DeregisterVaultHandler` for consistency

## Approach

The implementation follows the existing `DeregisterVaultHandler` pattern with a two-step flow. The main handler orchestrates the flow, delegating to specialized sub-handlers for each path. This keeps each component focused and testable.

**Alternatives considered:**
1. Single monolithic handler - rejected due to SRP violation
2. Separate commands for each flow - rejected as it complicates UX for users

## Error Handling Strategy

Following the "don't log and throw" principle, error handling is consolidated at the top-level handler methods. The `RegisterVaultHandler` is the topmost layer for this command flow.

### Error Handling Pattern

```typescript
// In RegisterVaultHandler.handleExistingVault() and handleCreateNewVault()
try {
  // Server calls and main logic
} catch (error) {
  // 1. Log at top level using Out.errorNoWaiting
  this.out.errorNoWaiting('Failed to [operation description]', new ValError(error));
  // 2. Show user-friendly message
  this.userNotifierL0.showErrorMessageRaw('User-friendly message explaining what went wrong.');
  // 3. Return early (do NOT rethrow - this is the top level)
  return;
}
```

### Specific Error Handling Points

| Method | Error Source | Log Message | User Message |
|--------|--------------|-------------|--------------|
| `handleExistingVault` | `getVaultListForRegistration()` | `Failed to fetch vaults for registration` | `Failed to connect to server. Please ensure Thorg server is running.` |
| `handleExistingVault` | `registerVault()` | `Failed to register vault` | `Failed to register vault. Please try again.` |
| `handleCreateNewVault` | `registerVault()` | `Failed to create vault` | `Failed to create vault. Please try again.` |

### Key Principles Applied

1. **Don't log and throw**: Only log at RegisterVaultHandler level (the topmost layer), then show user message and return
2. **User-friendly messages**: Technical errors are logged for debugging; users see actionable messages
3. **No silent failures**: Every error path shows feedback to the user
4. **Graceful degradation**: Errors don't crash the extension; flow simply terminates with notification

## New Classes/Files to Create

### 1. `AsgardFileNameValidator` (thorg-core-shared-ts)
**Location:** `thorg-core-shared-ts/src/core/userIO/inputFromUser/common/AsgardInputValidator/impl/AsgardFileNameValidator.ts`
**Responsibility:** Validate input strings for valid cross-platform file/folder names
**Key Methods:**
```typescript
class AsgardFileNameValidator implements AsgardInputValidator {
  async validate(value: string): Promise<AsgardValidationResult>;
}
```
**Validation rules:**
- Non-empty after trim
- No spaces (or only disallow leading/trailing, design decision)
- No characters: `< > : " / \ | ? *`
- No reserved Windows names: `CON, PRN, AUX, NUL, COM1-9, LPT1-9`
- Reasonable length limit (255 chars)

**Validation Error Messages:**
| Rule | User-Facing Message |
|------|---------------------|
| Empty | `Vault name cannot be empty` |
| Has spaces | `Vault name cannot contain spaces` |
| Special chars | `Vault name cannot contain: < > : " / \ | ? *` |
| Reserved name | `'[name]' is a reserved system name` |
| Too long | `Vault name cannot exceed 255 characters` |

### 2. `TruncationUtil` (thorg-core-shared-ts)
**Location:** `thorg-core-shared-ts/src/core/util/string/TruncationUtil.ts`
**Responsibility:** String truncation utilities for display purposes
**Key Methods:**
```typescript
class TruncationUtil {
  static truncateFromFront(text: string, maxLength: number, ellipsis: string = '...'): string;
}
```

### 3. `QuickPickLabelFormatter` (thorg-core-ts)
**Location:** `thorg-core-ts/src/core/ui/QuickPickLabelFormatter.ts`
**Responsibility:** Format labels for quick picks respecting max length constraints
**Key Methods:**
```typescript
class QuickPickLabelFormatter {
  constructor(private readonly configManager: ConfigManagerL1);

  async formatVaultLabel(name: string, path: string): Promise<string>;
}
```
- Uses `ConfigManagerL1.getMaxLengthForQuickPickLabel()` to get limit
- Calculates available space for path after accounting for name and separator
- Applies `TruncationUtil.truncateFromFront` when needed

### 4. `FileOpener` Interface (thorg-core-shared-ts)
**Location:** `thorg-core-shared-ts/src/core/editor/FileOpener.ts`
**Responsibility:** Abstract interface for opening files by path
```typescript
interface FileOpener {
  openFilePath(absolutePath: string): Promise<void>;
}
```

### 5. `FileOpenerVSC` (src/vscode)
**Location:** `src/vscode/editor/FileOpenerVSC.ts`
**Responsibility:** VSCode implementation of FileOpener
```typescript
class FileOpenerVSC implements FileOpener {
  async openFilePath(absolutePath: string): Promise<void> {
    const document = await vscode.workspace.openTextDocument(absolutePath);
    await vscode.window.showTextDocument(document);
  }
}
```

### 6. `WorkspacePathProvider` Interface (thorg-core-shared-ts)
**Location:** `thorg-core-shared-ts/src/core/workspace/WorkspacePathProvider.ts`
**Responsibility:** Abstract interface for getting workspace paths
```typescript
interface WorkspacePathProvider {
  getFirstWorkspaceFolderPath(): string | null;
}
```

### 7. `WorkspacePathProviderVSC` (src/vscode)
**Location:** `src/vscode/workspace/WorkspacePathProviderVSC.ts`
**Responsibility:** VSCode implementation of WorkspacePathProvider
```typescript
class WorkspacePathProviderVSC implements WorkspacePathProvider {
  getFirstWorkspaceFolderPath(): string | null {
    const folders = vscode.workspace.workspaceFolders;
    return folders && folders.length > 0 ? folders[0].uri.fsPath : null;
  }
}
```

### 8. `RegisterVaultHandler` (src/vscode)
**Location:** `src/vscode/commands/vault/RegisterVaultHandler.ts`
**Responsibility:** Main orchestrator for vault registration flow
**Dependencies:**
- `ThorgClientProvider`
- `AsgardQuickPickFactory`
- `AsgardQuickInputExecutor`
- `UserNotifierL0`
- `FileOpener`
- `WorkspacePathProvider`
- `QuickPickLabelFormatter`
- `OutFactory`

**Key Methods:**
```typescript
class RegisterVaultHandler {
  async handleRegisterVault(): Promise<void>;
  private async handleExistingVault(): Promise<void>;
  private async handleCreateNewVault(): Promise<void>;
  private async openRootMd(vaultPath: string): Promise<void>;
}
```

## Modifications to Existing Files

### 1. `src/scripts/CommandTitleGenerator.ts`
Add mapping in `initializeVaultMappings()`:
```typescript
this.titleMappings.set(
  'thorg.vault.register',
  () => 'Thorg/Vault: Register Vault'
);
```

### 2. `thorg-core-shared-ts/src/core/userIO/inputFromUser/common/AsgardInputValidator/index.ts`
Export new `AsgardFileNameValidator`

### 3. `thorg-core-shared-ts/src/core/util/string/index.ts` (or create if not exists)
Export `TruncationUtil`

### 4. `thorg-core-shared-ts/src/core/editor/index.ts`
Export `FileOpener` interface

### 5. `src/vscode/commands/vault/index.ts`
Export `RegisterVaultHandler`

### 6. Extension wire-up files
- Create and wire `RegisterVaultHandler` instance
- Register `thorg.vault.register` command

## Implementation Steps

### Step 1: Add TruncationUtil (thorg-core-shared-ts)
1. Create `thorg-core-shared-ts/src/core/util/string/TruncationUtil.ts`
2. Create `thorg-core-shared-ts/src/core/util/string/TruncationUtil.test.ts`
3. Update exports

**Test cases:**
- Text shorter than max returns unchanged
- Text at max length returns unchanged (boundary condition)
- Text longer than max truncates from front with ellipsis
- Edge case: maxLength less than ellipsis length

### Step 2: Add AsgardFileNameValidator (thorg-core-shared-ts)
1. Create `thorg-core-shared-ts/src/core/userIO/inputFromUser/common/AsgardInputValidator/impl/AsgardFileNameValidator.ts`
2. Create corresponding test file
3. Update index exports

**Test cases:**
- Empty string -> invalid
- Valid name (alphanumeric, dash, underscore) -> valid
- Name with spaces -> invalid (design choice: no spaces for vault names)
- Name with special chars (`<>:"/\|?*`) -> invalid
- Windows reserved names -> invalid
- Excessively long name -> invalid

### Step 3: Add FileOpener interface and VSC implementation
1. Create `thorg-core-shared-ts/src/core/editor/FileOpener.ts`
2. Create `src/vscode/editor/FileOpenerVSC.ts`
3. Update exports

### Step 4: Add WorkspacePathProvider interface and VSC implementation
1. Create `thorg-core-shared-ts/src/core/workspace/WorkspacePathProvider.ts`
2. Create `src/vscode/workspace/WorkspacePathProviderVSC.ts`
3. Update exports

### Step 5: Add QuickPickLabelFormatter (thorg-core-ts)
1. Create `thorg-core-ts/src/core/ui/QuickPickLabelFormatter.ts`
2. Create corresponding test file
3. Update exports

**Test cases:**
- Short name and path fit within limit
- Long path gets truncated from front
- Very long name scenario

### Step 6: Create RegisterVaultHandler
1. Create `src/vscode/commands/vault/RegisterVaultHandler.ts`
2. Create `src/vscode/commands/vault/RegisterVaultHandler.test.ts`
3. Update `src/vscode/commands/vault/index.ts`

**Implementation Details for handleExistingVault():**
```typescript
private async handleExistingVault(): Promise<void> {
  // FIRST: Check workspace exists BEFORE calling server
  const workspacePath = this.workspacePathProvider.getFirstWorkspaceFolderPath();
  if (!workspacePath) {
    this.userNotifierL0.showWarningMessageRaw('Please open a workspace folder to register vaults.');
    return;
  }

  try {
    const client = await this.clientProvider.getServerClient();
    const vaults = await client.getVaultListForRegistration();

    if (vaults.length === 0) {
      this.userNotifierL0.showInfoMessageRaw('No unregistered vaults found in workspace.');
      return;
    }

    // ... continue with vault picker flow
  } catch (error) {
    this.out.errorNoWaiting('Failed to fetch vaults for registration', new ValError(error));
    this.userNotifierL0.showErrorMessageRaw('Failed to connect to server. Please ensure Thorg server is running.');
    return;
  }
}
```

**Implementation Details for handleCreateNewVault():**
```typescript
private async handleCreateNewVault(): Promise<void> {
  const workspacePath = this.workspacePathProvider.getFirstWorkspaceFolderPath();
  if (!workspacePath) {
    this.userNotifierL0.showErrorMessageRaw('Please open a workspace folder before creating a vault.');
    return;
  }

  // ... prompt for vault name with validation

  try {
    const client = await this.clientProvider.getServerClient();
    const vaultPath = path.join(workspacePath, vaultName);
    const result = await client.registerVault({ vaultPath });

    await this.openRootMd(result.vaultPath);
    this.userNotifierL0.showInfoMessageRaw(`Vault '${result.vaultName}' created successfully.`);
  } catch (error) {
    this.out.errorNoWaiting('Failed to create vault', new ValError(error));
    this.userNotifierL0.showErrorMessageRaw('Failed to create vault. Please try again.');
    return;
  }
}
```

**Test scenarios:**
- First choice: user selects "Add existing" path
- First choice: user selects "Create new" path
- First choice: user cancels -> no action
- **Existing path: no workspace folder -> warning message shown**
- Existing path: no vaults available -> info message
- Existing path: vaults available -> picker shown with formatted labels
- Existing path: user selects vault -> register called, root.md opened
- Existing path: user cancels picker -> silent return (matches deregister pattern)
- **Existing path: server error on getVaultListForRegistration -> error logged, user message shown**
- **Existing path: server error on registerVault -> error logged, user message shown**
- Create path: user enters valid name -> vault registered, root.md opened
- Create path: user enters invalid name -> validation error shown
- Create path: user cancels input -> cancellation message
- Create path: no workspace folder -> error message
- **Create path: server error on registerVault -> error logged, user message shown**

### Step 7: Update CommandTitleGenerator
1. Add mapping for `thorg.vault.register` in `initializeVaultMappings()`

### Step 8: Wire up command
1. Create handler instance with dependencies in extension setup
2. Register command `thorg.vault.register`
3. Run `UpdatePackageCommandsCommand` to update package.json

### Step 9: Integration testing
1. Build extension
2. Test manually in VSCode
3. Verify all flows work correctly

## Dependencies & Sequencing

```
Step 1 (TruncationUtil) ─────────────────┐
                                         ├──> Step 5 (QuickPickLabelFormatter)
Step 2 (AsgardFileNameValidator)         │
                                         │
Step 3 (FileOpener)  ────────────────────┼──> Step 6 (RegisterVaultHandler)
                                         │
Step 4 (WorkspacePathProvider) ──────────┘

Step 6 ──> Step 7 (CommandTitleGenerator)
       ──> Step 8 (Wire up command)
       ──> Step 9 (Integration testing)
```

**Parallel execution possible:**
- Steps 1, 2, 3, 4 can all be done in parallel
- Step 5 depends on Step 1
- Step 6 depends on Steps 2, 3, 4, 5
- Steps 7, 8 depend on Step 6

## Layer Placement Decisions

| Component | Layer | Rationale |
|-----------|-------|-----------|
| `TruncationUtil` | thorg-core-shared-ts | Pure string utility, no dependencies |
| `AsgardFileNameValidator` | thorg-core-shared-ts | Platform-agnostic validation logic |
| `FileOpener` (interface) | thorg-core-shared-ts | Abstract interface, VSCode-agnostic |
| `WorkspacePathProvider` (interface) | thorg-core-shared-ts | Abstract interface, VSCode-agnostic |
| `QuickPickLabelFormatter` | thorg-core-ts | Uses ConfigManagerL1 (NodeJS layer) |
| `FileOpenerVSC` | src/vscode | VSCode-specific implementation |
| `WorkspacePathProviderVSC` | src/vscode | VSCode-specific implementation |
| `RegisterVaultHandler` | src/vscode | Orchestrates VSCode command flow |

## Testing Strategy

### Unit Tests (vitest)
- `TruncationUtil.test.ts` - Pure function testing
- `AsgardFileNameValidator.test.ts` - Validation logic testing
- `QuickPickLabelFormatter.test.ts` - Label formatting logic
- `RegisterVaultHandler.test.ts` - Handler logic with mocked dependencies (following DeregisterVaultHandler.test.ts pattern)

### Test Patterns
Following the existing GIVEN/WHEN/THEN pattern from `DeregisterVaultHandler.test.ts`:
```typescript
describe('RegisterVaultHandler', () => {
  describe('handleRegisterVault', () => {
    describe('GIVEN user selects "Add existing unregistered vault"', () => {
      describe('AND no workspace folder is open', () => {
        it('THEN shows warning message about opening workspace', async () => { ... });
      });
      describe('AND workspace is open', () => {
        describe('AND server call fails', () => {
          it('THEN logs error and shows user-friendly error message', async () => { ... });
        });
        describe('AND no vaults available', () => {
          it('THEN shows info message about no available vaults', async () => { ... });
        });
        describe('AND vaults are available', () => {
          it('THEN shows vault picker with formatted labels', async () => { ... });
          describe('AND user selects vault', () => {
            describe('AND register call fails', () => {
              it('THEN logs error and shows user-friendly error message', async () => { ... });
            });
            describe('AND register call succeeds', () => {
              it('THEN opens root.md and shows success message', async () => { ... });
            });
          });
        });
      });
    });
    describe('GIVEN user selects "Create new vault"', () => {
      describe('AND no workspace folder open', () => {
        it('THEN shows error message', async () => { ... });
      });
      describe('AND workspace folder is open', () => {
        it('THEN prompts for vault name with validation', async () => { ... });
        describe('AND user enters valid name', () => {
          describe('AND register call fails', () => {
            it('THEN logs error and shows user-friendly error message', async () => { ... });
          });
          describe('AND register call succeeds', () => {
            it('THEN opens root.md and shows success message', async () => { ... });
          });
        });
      });
    });
  });
});
```

### Integration Testing
- Manual testing via `./run.sh` in development environment
- Test both flows end-to-end
- Verify root.md opens after successful registration

## Documentation Updates

### Files to Update
1. `src/CLAUDE.md` - If any new patterns are established
2. `src/vscode/commands/vault/index.ts` - Add exports documentation

### Code Comments
- All new classes should have KDoc/TSDoc for public interfaces
- WHY comments for any non-obvious design decisions

## Open Questions

1. **Spaces in vault names:** The plan disallows spaces entirely. Should we allow spaces and handle them, or is strict no-spaces appropriate for vault names?
   - **Recommendation:** No spaces - keeps vault names clean and URL/path-safe

2. **Label format:** Should the picker show `name - /truncated/path` or `name (/truncated/path)`?
   - **Recommendation:** Use ` - ` separator for consistency and readability

3. **Cancel message for create flow:** Should we show "Vault creation cancelled" or silently dismiss?
   - **Recommendation:** Show message for explicit user feedback (matches deregister pattern)

## Risks & Mitigations

| Risk | Impact | Likelihood | Mitigation |
|------|--------|------------|------------|
| Path truncation looks confusing | Medium | Low | Test with real paths, ensure ellipsis clearly indicates truncation |
| File name validation too strict | Low | Low | Document validation rules clearly in input prompt |
| Workspace folder not available for create flow | Medium | Medium | Show clear error message guiding user to open folder |
| Server returns malformed vault data | Low | Low | Validate response, handle gracefully with error message |
| Server unavailable or errors | Medium | Medium | Catch errors at handler level, log for debugging, show user-friendly message |

---

## Appendix: Key Code References

### DeregisterVaultHandler (template)
`/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/src/vscode/commands/vault/DeregisterVaultHandler.ts`

### ThorgServerClient interface
`/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/thorg-core-shared-ts/src/core/thorgClient/ThorgServerClient.ts`

### AsgardInputValidator interface
`/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/thorg-core-shared-ts/src/core/userIO/inputFromUser/common/AsgardInputValidator/AsgardInputValidator.ts`

### ConfigManagerL1
`/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/thorg-core-ts/src/core/configuration/ConfigManagerL1.ts`

### EditorActionsVSC (file opening pattern)
`/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/src/vscode/editor/EditorActionsVSC.ts`
