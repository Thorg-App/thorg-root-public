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
  VaultApiReply,
} from '@thorg/core-shared';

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
    let selectedVault: VaultApiReply;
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
    const createResponse = await client.createNewNote({
      noteName: noteName,
      vaultPath: selectedVault.path,
    });

    // Step 4: Open the note in editor
    this.editorActions.openNote(createResponse.note);
  }

  private async showVaultPicker(
    choices: VaultApiReply[],
    noteName: string
  ): Promise<VaultApiReply | null> {
    const picker: AsgardQuickPick<VaultApiReply> = this.asgardQuickPickFactory.create<VaultApiReply>({
      title: 'Select Vault for New Note',
      placeholder: `Choose where to create "${noteName}"...`,
    });

    // Map vault choices to picker choices - PRESERVING SERVER ORDER
    const pickerChoices: Array<AsgardQuickPickChoice<VaultApiReply>> = choices.map(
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
