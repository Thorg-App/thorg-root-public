# Implementation Planner - Private Context

## Research Summary

### Codebase Analysis Completed

1. **DeregisterVaultHandler Pattern** (`src/vscode/commands/vault/DeregisterVaultHandler.ts`)
   - Clean handler pattern with DI through constructor
   - Uses: ThorgClientProvider, AsgardQuickPickFactory, AsgardQuickConfirmationFactory, UserNotifierL0, OutFactory
   - Flow: get client -> fetch data -> picker (if multiple) -> confirmation -> action -> notify
   - Test pattern in `DeregisterVaultHandler.test.ts` uses vitest with mock factories

2. **ThorgServerClient Interface** (`thorg-core-shared-ts/src/core/thorgClient/ThorgServerClient.ts`)
   - `getVaultListForRegistration(): Promise<VaultApiReply[]>` - returns unregistered vaults with root.md
   - `registerVault(request: RegisterVaultApiRequest): Promise<RegisterVaultApiReply>` - registers a directory as vault
   - RegisterVaultApiReply contains: vaultPath, vaultName, rootMdCreated

3. **Quick Input Validation** (`thorg-core-shared-ts/src/core/userIO/inputFromUser/common/AsgardInputValidator/`)
   - AsgardInputValidator interface with validate(value: string): Promise<AsgardValidationResult>
   - AsgardValidationResult: { value, isValid, message? }
   - VSCodeQuickInputExecutor wires validation to vscode.InputBoxOptions.validateInput

4. **ConfigManagerL1** (`thorg-core-ts/src/core/configuration/ConfigManagerL1.ts`)
   - `getMaxLengthForQuickPickLabel(): Promise<number>` - reads from VisualPreferencesConfigData

5. **Workspace Path** (`src/vscode/startup/WorkspaceFinderVSC.ts`)
   - `vscode.workspace.workspaceFolders[0].uri.fsPath` for first workspace folder

6. **File Opening** (`src/vscode/editor/EditorActionsVSC.ts`)
   - Private method `openFilePathInVSCode(filePath: string)` - need to expose or create new interface
   - EditorActions interface only has openNote(note: Note) and openNoteInEditor(notePreview)
   - For vault registration we need to open root.md by file path directly

7. **CommandTitleGenerator** (`src/scripts/CommandTitleGenerator.ts`)
   - Must add mapping for new command in `initializeVaultMappings()`

## Design Decisions

### Layer Placement
1. **AsgardFileNameValidator** -> `thorg-core-shared-ts` (platform-agnostic validation logic)
2. **TruncationUtil** -> `thorg-core-shared-ts` (pure string utility)
3. **VSCQuickPickMaxLengthProvider** -> `thorg-core-ts` (reads config, not VSCode-specific)
4. **RegisterVaultHandler** -> `src/vscode/commands/vault/` (VSCode command handler)
5. **FileOpener interface** -> `thorg-core-shared-ts` (interface for opening files by path)
6. **FileOpenerVSC** -> `src/vscode` (VSCode implementation)

### Key Insights
- RegisterVaultApiReply returns `vaultPath`, we can construct root.md path as `${vaultPath}/root.md`
- For "Create new vault", path = `${workspaceFolders[0].uri.fsPath}/${vaultName}`
- Label format for vault picker: `name - PATH` where PATH may be truncated
- Need to extend EditorActions interface or create separate FileOpener interface

### Open Questions Resolved
1. How to open root.md after registration? -> Use vaultPath + "/root.md", create FileOpener interface
2. Where to put file name validator? -> thorg-core-shared-ts (platform-agnostic)
3. Label format in picker? -> `${name} - ${truncatedPath}` fits VscQuickPickMaxLabelLength

## Review Feedback Addressed (2026-01-14)

### Reviewer Concern #1: Missing Error Handling Strategy
**Resolution:** Added comprehensive "Error Handling Strategy" section to public plan.

Key decisions:
- RegisterVaultHandler is the **topmost layer** for this command flow
- Apply "don't log and throw" principle: log at RegisterVaultHandler, show user message, return (do NOT rethrow)
- Three error points identified:
  1. `handleExistingVault` -> `getVaultListForRegistration()` call
  2. `handleExistingVault` -> `registerVault()` call
  3. `handleCreateNewVault` -> `registerVault()` call

Error handling pattern established:
```typescript
try {
  // server call
} catch (error) {
  this.out.errorNoWaiting('Operation description', new ValError(error));
  this.userNotifierL0.showErrorMessageRaw('User-friendly message');
  return;  // No rethrow!
}
```

### Reviewer Concern #2: "No Workspace" vs "No Unregistered Vaults" Confusion
**Resolution:** Updated Step 6 to check workspace BEFORE calling server for existing vault flow.

Sequence for `handleExistingVault()`:
1. Check `workspacePathProvider.getFirstWorkspaceFolderPath()`
2. If null -> show warning "Please open a workspace folder to register vaults." and return
3. Then call server `getVaultListForRegistration()`
4. If empty array -> show info "No unregistered vaults found in workspace."

This makes the distinction clear:
- No workspace -> warning about opening workspace
- Workspace open but no vaults -> info about no unregistered vaults

### Test Scenarios Added
Added error handling test scenarios to Step 6:
- **Existing path: no workspace folder -> warning message shown**
- **Existing path: server error on getVaultListForRegistration -> error logged, user message shown**
- **Existing path: server error on registerVault -> error logged, user message shown**
- **Create path: server error on registerVault -> error logged, user message shown**

### Minor Suggestions Incorporated
1. Added `path.join()` usage in code snippets for cross-platform compatibility
2. Added validation error messages table in AsgardFileNameValidator section
3. Added boundary test case "Text at max length returns unchanged" for TruncationUtil

## Implementation Notes for Developer

### Error Handling Checklist
When implementing RegisterVaultHandler:
- [ ] Import `ValError` from thorg-core-shared-ts
- [ ] Create `Out` instance in constructor via `OutFactory.createFor(RegisterVaultHandler)`
- [ ] Wrap server calls in try/catch
- [ ] Use `out.errorNoWaiting()` for logging (non-blocking)
- [ ] Use `userNotifierL0.showErrorMessageRaw()` for user notification
- [ ] Return after error handling (no rethrow)

### Workspace Check Order
For `handleExistingVault()`:
1. workspace check (return warning if null)
2. server call (in try/catch)
3. empty check (return info if empty array)
4. continue flow

For `handleCreateNewVault()`:
1. workspace check (return error if null)
2. name input with validation
3. server call (in try/catch)
4. open root.md and notify success
