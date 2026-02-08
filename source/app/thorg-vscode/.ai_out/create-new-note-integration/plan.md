# Implementation Plan: Create New Note Integration

## Overview

Implement the "Create New Note" functionality that integrates with the QuickSearchProvider. When a user selects the "Create new note" option in QuickSearch, the system will:
1. Fetch vault choices from the server
2. Present vault options to the user via `AsgardQuickPick`
3. Create the note in the selected vault
4. Open the newly created note in the editor

## Architecture Analysis

### Layer Decision: VSCode Layer (`thorg-vscode/src`)

The `CreateNewNoteHandler` should live in the **VSCode layer** (`thorg-vscode/src`) because:
1. It requires `AsgardQuickPickFactory` which is VSCode-specific (`AsgardQuickPickFactoryVSC`)
2. It integrates tightly with `QuickSearchProvider` which is already in the VSCode layer
3. The orchestration of UI interactions (vault selection dialog) is inherently VSCode-specific

However, the `EditorActions` interface in `thorg-core-shared-ts` needs extension to support opening a `Note` directly.

### Data Flow
```
QuickSearchProvider (selects "Create new note")
    ↓
CreateNewNoteHandler.handleCreateNewNote(searchQuery)
    ↓
ThorgServerClient.getVaultChoicesForNoteCreation(noteName)
    ↓
AsgardQuickPick.show(vaultChoices)  ← User selects vault
    ↓
ThorgServerClient.createNewNote(noteName, vaultPath)
    ↓
EditorActions.openNote(note)  ← NEW METHOD
```

## Implementation Steps

### Step 1: Extend EditorActions Interface

**File**: `/usr/local/workplace/thorg-root/source/app/thorg-vscode/thorg-core-shared-ts/src/core/editor/EditorActions.ts`

Add a new method to open a `Note` directly:

```typescript
import { MatchedNotePreview, Note } from '../thorgClient';

export interface EditorActions {
  openNoteInEditor(notePreview: MatchedNotePreview): void;

  /**
   * Open a note in the editor.
   * Used when we have a full Note object (e.g., after creating a new note).
   */
  openNote(note: Note): void;
}
```

**Rationale**: The existing `openNoteInEditor` takes `MatchedNotePreview` which has `preview.vault` and `preview.name`. The `Note` type also has `vault` and `name` at the root level, so we need a separate method.

### Step 2: Extend NoteUtil with getFilePathFromNote (DRY)

**File**: `/usr/local/workplace/thorg-root/source/app/thorg-vscode/thorg-core-ts/src/core/thorgClient/util/NoteUtil.ts`

Add import for `Note` and add new method to avoid duplicating path construction logic:

```typescript
import { MatchedNotePreview, Note } from 'thorg-core-shared-ts';
import { PlatformDetector } from '../../util';

export class NoteUtil {
  static vaultNameWithoutPath(note: MatchedNotePreview): string {
    // ... existing implementation
  }

  static getFilePath(result: MatchedNotePreview): string {
    return `${result.preview.vault}/${result.preview.name}.md`;
  }

  /**
   * Construct the file path for a Note.
   */
  static getFilePathFromNote(note: Note): string {
    return `${note.vault}/${note.name}.md`;
  }
}
```

### Step 3: Implement openNote in EditorActionsVSC

**File**: `/usr/local/workplace/thorg-root/source/app/thorg-vscode/src/vscode/editor/EditorActionsVSC.ts`

```typescript
import { OutFactory, EditorActions, MatchedNotePreview, Note } from 'thorg-core-shared-ts';
import { NoteUtil } from 'thorg-core-ts';
import * as vscode from 'vscode';

export class EditorActionsVSC implements EditorActions {
  constructor(outFactory: OutFactory) {}

  openNoteInEditor(notePreview: MatchedNotePreview) {
    this.openFilePathInVSCode(NoteUtil.getFilePath(notePreview));
  }

  openNote(note: Note): void {
    this.openFilePathInVSCode(NoteUtil.getFilePathFromNote(note));
  }

  private async openFilePathInVSCode(filePath: string) {
    const document = await vscode.workspace.openTextDocument(filePath);
    await vscode.window.showTextDocument(document);
  }
}
```

### Step 4: Create CreateNewNoteHandler Class

**File**: `/usr/local/workplace/thorg-root/source/app/thorg-vscode/src/vscode/search/createNote/CreateNewNoteHandler.ts` (new file)

```typescript
import {
  AsgardQuickPick,
  AsgardQuickPickChoice,
  AsgardQuickPickFactory,
  EditorActions,
  Out,
  OutFactory,
  ThorgClientProvider,
  UserNotifierL0,
  Val,
  ValType,
  VaultChoiceApiReply,
} from 'thorg-core-shared-ts';

/**
 * Handles the "Create new note" action from QuickSearch.
 *
 * Orchestrates:
 * 1. Fetching vault choices from server
 * 2. Presenting vault picker to user
 * 3. Creating the note via server
 * 4. Opening the note in editor
 */
export class CreateNewNoteHandler {
  private readonly out: Out;

  constructor(
    private readonly thorgClientProvider: ThorgClientProvider,
    private readonly asgardQuickPickFactory: AsgardQuickPickFactory,
    private readonly editorActions: EditorActions,
    private readonly userNotifierL0: UserNotifierL0,
    outFactory: OutFactory
  ) {
    this.out = outFactory.getOutForClass('CreateNewNoteHandler');
  }

  /**
   * Handle the create new note action.
   * @param noteName The name for the new note (from search query)
   */
  async handleCreateNewNote(noteName: string): Promise<void> {
    const client = await this.thorgClientProvider.getClient();

    // Step 1: Get vault choices from server
    const vaultChoicesResponse = await client.getVaultChoicesForNoteCreation({
      noteName: noteName,
    });

    const choices = vaultChoicesResponse.choices;

    // Handle empty choices
    if (choices.length === 0) {
      this.userNotifierL0.showWarningMessageRaw('No vaults available for note creation');
      return;
    }

    // Step 2: If only one vault, use it directly (skip selection)
    let selectedVault: VaultChoiceApiReply;
    if (choices.length === 1) {
      selectedVault = choices[0];
    } else {
      // Step 2b: Show vault picker
      const vaultChoice = await this.showVaultPicker(choices, noteName);
      if (vaultChoice === null) {
        // User cancelled
        return;
      }
      selectedVault = vaultChoice;
    }

    // Step 3: Create the note
    this.out.infoNoWaiting(
      'creating_new_note',
      new Val(noteName, ValType.NOTE_NAME),
      new Val(selectedVault.name, ValType.VAULT_NAME)
    );

    const createResponse = await client.createNewNote({
      noteName: noteName,
      vaultPath: selectedVault.path,
    });

    // Step 4: Open the note in editor
    this.editorActions.openNote(createResponse.note);
  }

  private async showVaultPicker(
    choices: VaultChoiceApiReply[],
    noteName: string
  ): Promise<VaultChoiceApiReply | null> {
    const picker: AsgardQuickPick<VaultChoiceApiReply> = this.asgardQuickPickFactory.create<VaultChoiceApiReply>({
      title: 'Select Vault for New Note',
      placeholder: `Choose where to create "${noteName}"...`,
    });

    // Map vault choices to picker choices - PRESERVING SERVER ORDER
    const pickerChoices: Array<AsgardQuickPickChoice<VaultChoiceApiReply>> = choices.map(
      (vault) => ({
        label: vault.name,
        description: vault.path,
        data: vault,
      })
    );

    try {
      const result = await picker.show(pickerChoices);
      return result ? result.data : null;
    } finally {
      picker.dispose();
    }
  }
}
```

### Step 5: Create Index File for createNote Module

**File**: `/usr/local/workplace/thorg-root/source/app/thorg-vscode/src/vscode/search/createNote/index.ts` (new file)

```typescript
export * from './CreateNewNoteHandler';
```

### Step 6: Update Search Module Index

**File**: `/usr/local/workplace/thorg-root/source/app/thorg-vscode/src/vscode/search/index.ts`

Add export for createNote module.

### Step 7: Update QuickSearchProvider

**File**: `/usr/local/workplace/thorg-root/source/app/thorg-vscode/src/vscode/search/quickSearch/QuickSearchProvider.ts`

Add dependency on `CreateNewNoteHandler` and use it:

```typescript
// In constructor, add:
private readonly createNewNoteHandler: CreateNewNoteHandler,

// Replace lines 121-125 (the isCreateNewItem block):
if (isCreateNewItem(selected)) {
  try {
    await this.createNewNoteHandler.handleCreateNewNote(selected.searchQuery);
  } catch (error) {
    this.errorProcessor.processDecoratedError({
      userFacingMessageTitle: 'Failed to create note',
      logMessage: 'create_new_note_failed',
      error: error,
    });
  }
}
```

### Step 8: Update QuickSearchCommandFactory

**File**: `/usr/local/workplace/thorg-root/source/app/thorg-vscode/src/vscode/startup/commandFactory/serverDependent/QuickSearchCommandFactory.ts`

Add `AsgardQuickPickFactory` dependency and create `CreateNewNoteHandler`.

### Step 9: Add VAULT_NAME ValType

**File**: `/usr/local/workplace/thorg-root/source/app/thorg-vscode/thorg-core-shared-ts/src/core/logging/data/ValType.ts`

Add `VAULT_NAME` ValType (vault paths are user-specific):

```typescript
static VAULT_NAME: ValType = new ValType('VAULT_NAME', UserSpecificity.USER_SPECIFIC);
```

Note: `NOTE_NAME` already exists in the codebase.

### Step 10: Create Unit Tests

**File**: `/usr/local/workplace/thorg-root/source/app/thorg-vscode/src/vscode/search/createNote/CreateNewNoteHandler.test.ts`

## Design Decisions Summary

| Decision | Rationale |
|----------|-----------|
| **CreateNewNoteHandler in VSCode layer** | Requires VSCode-specific `AsgardQuickPickFactory` |
| **New `openNote(Note)` method in EditorActions** | Avoids complex type unification; clean separation |
| **Skip picker for single vault** | Better UX - no unnecessary dialog |
| **Handler class, not logic function** | Follows existing patterns |
| **Factory instantiation in CommandFactory** | Follows existing DI patterns |

## Error Handling

1. **Empty vault choices**: Show warning message, return early
2. **User cancellation**: Return silently (null check on picker result)
3. **Note creation failure**: Wrap in try-catch, use `ErrorProcessor.processDecoratedError`
4. **Server connection issues**: Will be caught by top-level error handler

## Files Changed Summary

| Action | File |
|--------|------|
| **MODIFY** | `thorg-core-shared-ts/src/core/editor/EditorActions.ts` |
| **MODIFY** | `thorg-core-ts/src/core/thorgClient/util/NoteUtil.ts` |
| **MODIFY** | `src/vscode/editor/EditorActionsVSC.ts` |
| **CREATE** | `src/vscode/search/createNote/CreateNewNoteHandler.ts` |
| **CREATE** | `src/vscode/search/createNote/index.ts` |
| **MODIFY** | `src/vscode/search/index.ts` |
| **MODIFY** | `src/vscode/search/quickSearch/QuickSearchProvider.ts` |
| **MODIFY** | `src/vscode/startup/commandFactory/serverDependent/QuickSearchCommandFactory.ts` |
| **MODIFY** | `thorg-core-shared-ts/src/core/logging/data/ValType.ts` |
| **CREATE** | `src/vscode/search/createNote/CreateNewNoteHandler.test.ts` |

## Validation Steps

1. Run `./compile.sh` - Verify compilation succeeds
2. Run `npm run test` - Verify all tests pass
3. Run `./run.sh` - Manual testing
