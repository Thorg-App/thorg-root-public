# InitializeWorkspaceCommand Implementation Plan

## Human Decisions (Resolved)

| # | Decision |
|---|----------|
| Q1 | NoteIdGenerator: KISS - both interface and implementation in `thorg-core-ts` |
| Q2 | Simplified workspace_config.json (no DocVal), must preserve existing fields, **unit test required** |
| Q3 | Walkthrough button: default VSCode behavior (dismiss & open) |
| Q4 | VaultNameValidator: use existing AsgardFileNameValidator directly (no emoji check - 80/20 PARETO) |
| Q5 | Error recovery: simple "Retry Init Workspace" button, restart entire flow |
| Q6 | Reload: show confirmation, reload ONLY if user clicks "Reload Now" (not on dismiss) |
| Q7 | After reload: let normal first-run detection handle walkthrough |
| Q8 | Manual testing: 4 scenarios sufficient |

---

## 1. Problem Understanding

### Goal
Implement the `InitializeWorkspaceCommand` to enable users to initialize a Thorg workspace from a directory that is not yet configured as a Thorg workspace. This command will:

1. Check if workspace is already initialized and handle accordingly
2. Confirm with user before initialization
3. Collect vault name from user (with validation)
4. Validate the vault path (no existing root.md)
5. Create necessary workspace structure (vault directory, root.md, workspace_config.json)
6. Show confirmation and reload VSCode window (only on explicit click)

### Key Constraints
- Must work **without** the Thorg server running (server starts only after workspace is recognized)
- Must follow existing patterns for user input (AsgardQuickPick, AsgardQuickInputExecutor, AsgardQuickConfirmation)
- Note ID generation must match Kotlin constants: 25 chars, lowercase a-z + 0-9
- Must create proper frontmatter in root.md with id, title, created, updated fields
- Reload only occurs when user explicitly clicks the reload button

---

## 2. High-Level Architecture

### Component Diagram

```
[InitializeWorkspaceCommand]
          |
          v
[InitializeWorkspaceHandler] -----> [AsgardQuickConfirmationFactory]
          |                    |--> [AsgardQuickInputExecutor]
          |                    |--> [AsgardFileNameValidator] (existing)
          |                    |--> [UserNotifierL0]
          v
[WorkspaceInitializer] -----> [WorkspaceConfigJsonFile] (existing)
          |               |--> [NoteIdGenerator]
          v
[Modal Confirmation] --> [VSCode Window Reload] (only on explicit click)
```

### Data Flow

1. Command triggered -> Handler checks for existing workspace_config.json
2. If exists: Show "already initialized" message with "See Walkthrough" button
3. If not exists: Show confirmation dialog
4. On confirm: Prompt for vault name with smart default + validation
5. Validate: Check root.md doesn't exist at vault path
6. Create: vault directory -> root.md -> workspace_config.json
7. Show modal confirmation -> Reload VSCode window only if user clicks "Reload Now"

---

## 3. Implementation Phases

Each phase has its own IMPLEMENTATION -> REVIEW -> ITERATION cycle.

---

### Phase 1: Note ID Generator

**Goal**: Create a utility to generate note IDs matching Kotlin constants.

**Layer**: `thorg-core-ts`

**Key Steps**:
1. Create `NoteIdGenerator` class in `thorg-core-ts/src/core/util/noteId/`
2. Define constants: `NOTE_ID_LENGTH = 25`, `NOTE_ID_CHARS = 'abcdefghijklmnopqrstuvwxyz0123456789'`
3. Implement `generate()` method using `crypto.randomBytes`

**Algorithm**:
```typescript
const NOTE_ID_LENGTH = 25;
const NOTE_ID_CHARS = 'abcdefghijklmnopqrstuvwxyz0123456789'; // 36 chars

function generate(): string {
  const bytes = crypto.randomBytes(NOTE_ID_LENGTH);
  let id = '';
  for (let i = 0; i < NOTE_ID_LENGTH; i++) {
    id += NOTE_ID_CHARS[bytes[i] % NOTE_ID_CHARS.length];
  }
  return id;
}
```

**Note on Modulo Bias**: The algorithm has a minor bias (~14% for some chars) since 256 % 36 = 4. This is acceptable for local-first PKM note IDs (not security-critical). Document this limitation in code comments.

**Files**:
- `thorg-core-ts/src/core/util/noteId/NoteIdGenerator.ts`
- `thorg-core-ts/src/core/util/noteId/NoteIdGenerator.test.ts`
- `thorg-core-ts/src/core/util/noteId/index.ts`

**Tests**:
- Generated ID has correct length (25)
- Generated ID contains only valid characters (a-z, 0-9)
- Multiple generations produce different IDs

---

### Phase 2: Workspace Initializer

**Goal**: Orchestrate workspace creation (file system operations), including root.md creation inline.

**Layer**: `thorg-core-ts`

**Design Decision**: RootMdCreator is merged into WorkspaceInitializer (YAGNI - only used here). The root.md creation logic is simple (~5 lines) and extraction can happen later if reuse is needed.

**Key Steps**:
1. Create `WorkspaceInitializer` class
2. Accept dependencies: `OutFactory`, `NoteIdGenerator`
3. Implement `initialize(params: WorkspaceInitParams): Promise<WorkspaceInitResult>`
4. Create root.md inline using simple string template

**Implementation Flow**:
1. Check root.md does not exist at vault path (throw `RootMdAlreadyExistsError` if exists)
2. Create vault directory via `directory.mkdirs()` (if doesn't exist)
3. Create root.md with frontmatter (inline, no separate class)
4. Create `.thorg/data/` directory
5. Write workspace_config.json via existing `WorkspaceConfigJsonFile.writeSimplified()`

**Root.md Creation (inline)**:
```typescript
private async createRootMd(vaultDirectory: Directory): Promise<void> {
  const id = this.noteIdGenerator.generate();
  const now = Date.now();
  const content = `---
id: ${id}
title: Root
created: ${now}
updated: ${now}
---
`;
  const rootMdPath = vaultDirectory.resolve('root.md');
  await rootMdPath.writeText(content);
}
```

**Using WorkspaceConfigJsonFile**:
```typescript
private async writeWorkspaceConfig(
  workspaceRoot: Directory,
  vaultRelativePath: string
): Promise<void> {
  const configPath = workspaceRoot.resolveFile('.thorg/data/workspace_config.json');
  const configFile = new WorkspaceConfigJsonFile(configPath.toAbsoluteFilePath());

  // For new files, no prior read needed - writeSimplified handles the case
  // where cachedRawJson is null by writing just the simplified fields
  await configFile.writeSimplified({
    vaults: { [vaultRelativePath]: createVaultConfig() }
  });
}
```

**Data Types**:
```typescript
interface WorkspaceInitParams {
  startDirectory: Directory;
  vaultRelativePath: string;
}

interface WorkspaceInitResult {
  success: true;
  vaultPath: string;
}

class RootMdAlreadyExistsError extends ThorgBaseError {
  constructor(vaultPath: string) { ... }
}
```

**Files**:
- `thorg-core-ts/src/core/workspace/WorkspaceInitializer.ts`
- `thorg-core-ts/src/core/workspace/WorkspaceInitializer.integtest.ts`
- `thorg-core-ts/src/core/workspace/data/WorkspaceInitParams.ts`
- `thorg-core-ts/src/core/workspace/data/WorkspaceInitResult.ts`
- `thorg-core-ts/src/core/workspace/error/RootMdAlreadyExistsError.ts`

**Tests**:
- Creates vault directory
- Creates root.md with correct frontmatter (id, title, created, updated)
- id matches expected format (25 chars, lowercase alphanumeric)
- timestamps are current epoch milliseconds (within tolerance)
- Creates .thorg/data/ directory structure
- Creates workspace_config.json with vault entry
- Throws `RootMdAlreadyExistsError` if root.md already exists

---

### Phase 3: Initialize Workspace Handler + Command Wiring

**Goal**: Implement user interaction flow and wire up the command.

**Layer**: `thorg-vscode`

**Key Steps**:
1. Create `InitializeWorkspaceHandler` class
2. Inject dependencies: `AsgardQuickConfirmationFactory`, `AsgardQuickInputExecutor`, `AsgardFileNameValidator` (existing), `WorkspaceInitializer`, `OutFactory`
3. Implement full user interaction flow
4. Update `InitializeWorkspaceCommand` to delegate to handler
5. Update `ServerIndependentCommandFactory` to wire dependencies

**User Flow Implementation**:

```typescript
async handleInitialize(): Promise<void> {
  // 0. Check for workspace folder
  const workspaceRoot = this.workspacePathProvider.getWorkspaceRoot();
  if (!workspaceRoot) {
    await vscode.window.showWarningMessage(
      'No workspace folder is open. Please open a folder first.'
    );
    return;
  }

  // 1. Check if already initialized
  const configPath = workspaceRoot.resolveFile('.thorg/data/workspace_config.json');
  if (await configPath.existsAsync()) {
    const selection = await vscode.window.showInformationMessage(
      'Workspace is already initialized.',
      'See Walkthrough'
    );
    if (selection === 'See Walkthrough') {
      await vscode.commands.executeCommand('thorg.walkthrough.open');
    }
    return;
  }

  // 2. Confirmation dialog
  const confirmed = await this.confirmationFactory.create({
    title: `Initialize [${workspaceRoot.path}] as Thorg Workspace?`,
    detail: 'This will create a .thorg/ directory with workspace metadata.',
    yesLabel: 'Initialize',
    noLabel: 'Cancel'
  }).prompt();

  if (confirmed !== ConfirmationResult.YES) return;

  // 3. Vault name input with smart default and validation
  const defaultName = await this.getSmartDefaultVaultName(workspaceRoot);
  const vaultName = await this.quickInput.prompt({
    title: 'Name your vault',
    prompt: 'A vault is a directory where your notes are stored.',
    value: defaultName,
    validateInput: (name) => this.fileNameValidator.validate(name)
  });

  if (!vaultName) return; // User cancelled

  // 4. Initialize workspace
  try {
    await this.workspaceInitializer.initialize({
      startDirectory: workspaceRoot,
      vaultRelativePath: vaultName
    });
  } catch (error) {
    if (error instanceof RootMdAlreadyExistsError) {
      const retry = await vscode.window.showErrorMessage(
        `Cannot initialize: root.md already exists at [${vaultName}/root.md].`,
        'Retry Init Workspace'
      );
      if (retry === 'Retry Init Workspace') {
        await vscode.commands.executeCommand('thorg.workspace.initialize');
      }
      return;
    }
    throw error;
  }

  // 5. Modal confirmation + reload ONLY on explicit click
  const result = await vscode.window.showInformationMessage(
    'Workspace initialized successfully! You must reload to complete setup.',
    { modal: true },
    'Reload Now'
  );

  // Only reload if user explicitly clicked the button
  if (result === 'Reload Now') {
    await vscode.commands.executeCommand('workbench.action.reloadWindow');
  }
  // If user dismissed without clicking, we don't reload - they can reload manually later
}
```

**Vault Name Default Logic**:
```typescript
private async getSmartDefaultVaultName(workspaceRoot: Directory): Promise<string> {
  const MAX_ITERATIONS = 100; // Prevent infinite loop
  let name = 'notes';
  let counter = 2;
  while (await workspaceRoot.resolveDirectory(name).exists()) {
    if (counter > MAX_ITERATIONS) {
      // Extremely unlikely, but return a safe fallback
      return `notes_${Date.now()}`;
    }
    name = `notes${counter}`;
    counter++;
  }
  return name;
}
```

**Files**:
- `src/vscode/commands/workspace/InitializeWorkspaceHandler.ts`
- `src/vscode/commands/workspace/InitializeWorkspaceHandler.test.ts`
- `src/vscode/commands/workspace/InitializeWorkspaceCommand.ts` (modify)
- `src/vscode/startup/commandFactory/ServerIndependentCommandFactory.ts` (modify)

**Tests**:
- GIVEN no workspace folder open THEN shows warning message
- GIVEN workspace already initialized THEN shows info message with walkthrough button
- GIVEN no workspace WHEN user confirms THEN prompts for vault name
- GIVEN user cancels confirmation THEN returns without error
- GIVEN user enters valid vault name THEN initializes workspace
- GIVEN user enters invalid vault name THEN shows validation error
- GIVEN user enters ".." (path traversal) THEN shows validation error (via AsgardFileNameValidator's invalid char check for dots not directly, but `..` as a name is caught as it doesn't contain invalid chars - need to verify)
- GIVEN root.md exists THEN shows error with retry button
- GIVEN successful init WHEN user clicks "Reload Now" THEN reloads
- GIVEN successful init WHEN user dismisses modal THEN does NOT reload
- GIVEN "notes" directory exists THEN defaults to "notes2"

**Path Traversal Note**: `AsgardFileNameValidator` rejects `/` and `\`, so `../foo` is rejected. However, `..` alone (just two dots) is technically valid per the validator. Since we're using this as a directory name (not a path), `..` would create a directory literally named `..`, which is unusual but not a path traversal. Nevertheless, add a test to verify behavior and consider adding `..` to rejection list if needed.

---

## 4. Error Handling Strategy

| Scenario | Behavior |
|----------|----------|
| No workspace folder open | Warning message asking user to open a folder |
| Workspace already initialized | Info message + "See Walkthrough" button |
| User cancellation at any step | Silent return (standard UX) |
| root.md already exists | Error message + "Retry Init Workspace" button |
| File system errors | Error message with details |

---

## 5. File Summary

### New Files

| File | Layer | Purpose |
|------|-------|---------|
| `thorg-core-ts/src/core/util/noteId/NoteIdGenerator.ts` | core | Note ID generation |
| `thorg-core-ts/src/core/util/noteId/NoteIdGenerator.test.ts` | core | Unit tests |
| `thorg-core-ts/src/core/util/noteId/index.ts` | core | Exports |
| `thorg-core-ts/src/core/workspace/WorkspaceInitializer.ts` | core | Orchestrates initialization |
| `thorg-core-ts/src/core/workspace/WorkspaceInitializer.integtest.ts` | core | Integration tests |
| `thorg-core-ts/src/core/workspace/data/WorkspaceInitParams.ts` | core | Input data type |
| `thorg-core-ts/src/core/workspace/data/WorkspaceInitResult.ts` | core | Output data type |
| `thorg-core-ts/src/core/workspace/error/RootMdAlreadyExistsError.ts` | core | Custom error |
| `src/vscode/commands/workspace/InitializeWorkspaceHandler.ts` | vscode | User interaction |
| `src/vscode/commands/workspace/InitializeWorkspaceHandler.test.ts` | vscode | Unit tests |

### Modified Files

| File | Purpose |
|------|---------|
| `src/vscode/commands/workspace/InitializeWorkspaceCommand.ts` | Delegate to handler |
| `src/vscode/startup/commandFactory/ServerIndependentCommandFactory.ts` | Wire dependencies |
| `thorg-core-ts/src/core/util/index.ts` | Export noteId module |
| `thorg-core-ts/src/core/workspace/index.ts` | Export new classes |

---

## 6. Manual Testing Scenarios

1. Fresh directory -> Initialize -> Verify workspace activates after reload
2. Existing workspace -> Verify "already initialized" message appears
3. Directory with existing "notes" folder -> Verify default is "notes2"
4. Vault name with space -> Verify validation error shown
