import {
  AsgardQuickPick,
  AsgardQuickPickChoice,
  AsgardQuickPickFactory,
  EditorActions,
  EditorState,
  ExistingNoteForNavigation,
  Out,
  OutFactory,
  PredefinedTimeFilterStringUtil,
  ThorgClientProvider,
  UserNotifierL0,
  Val,
  ValType,
} from '@thorg/core-shared';
import { VersionProvider } from '../../util';
import { ErrorProcessor } from '../../errors';
import { ConfigManagerL1, NoteUtil, UserMessageFactory } from '@thorg/core';
import { SinceTimeFilterCommandData } from '../../startup';
import {
  isCannotCreateItem,
  isCreateNewItem,
  isNoteItem,
  QuickPickFormatter,
  ThorgQuickPickFactory,
  ThorgQuickPickItem,
} from '../../userIO';
import { QuickSearchTabCompletionHandler, QuickSearchTabCompletionSession } from '../tabCompletion';
import { CreateNewNoteHandler } from '../createNote';

/** Result of search function including metadata for staleness detection */
interface SearchFunctionResult {
  readonly items: ThorgQuickPickItem[];
  readonly searchQuery: string; // The query this result was for
}

type SearchFunction = (query: string) => Promise<SearchFunctionResult>;

/** Class responsible for powering quick search actions. */
class QuickSearchProvider {
  private readonly out: Out;

  constructor(
    private readonly versionProvider: VersionProvider,
    private readonly thorgClientProvider: ThorgClientProvider,
    private readonly errorProcessor: ErrorProcessor,
    private readonly editorActions: EditorActions,
    private readonly editorState: EditorState,
    private readonly quickPickFormatter: QuickPickFormatter,
    private readonly configManager: ConfigManagerL1,
    private readonly userMessageFactory: UserMessageFactory,
    private readonly predefinedTimeFilterStringUtil: PredefinedTimeFilterStringUtil,
    private readonly tabCompletionHandler: QuickSearchTabCompletionHandler,
    private readonly createNewNoteHandler: CreateNewNoteHandler,
    private readonly userNotifierL0: UserNotifierL0,
    private readonly asgardQuickPickFactory: AsgardQuickPickFactory,
    private readonly outFactory: OutFactory
  ) {
    this.out = outFactory.getOutForClass('QuickSearchProvider');
  }

  public async showQuickSearchInput() {
    const version = await this.versionProvider.getExtensionVersion();
    await this.showQuickSearchInputImpl(
      this.performQuickSearch.bind(this),
      `Enter search query (for search-all) (version: ${version})`
    );
  }

  public async showQuickSearchInputWithSinceFilter(commandData: SinceTimeFilterCommandData) {
    await this.showQuickSearchInputImpl(
      (query: string) => this.performQuickSearchWithPredefinedSinceFilter(query, commandData),
      `Enter search query, Filtered to ${commandData.displaySuffix}. (Press space to just rely on filter)`
    );
  }

  async showQuickSearchInputImpl(searchFunction: SearchFunction, placeholder: string) {
    const quickPick = ThorgQuickPickFactory.create();
    quickPick.placeholder = placeholder;

    await QuickSearchTabCompletionSession.start(quickPick, this.tabCompletionHandler, this.outFactory);

    quickPick.onDidChangeValue(async (query) => {
      if (query.length === 0) {
        quickPick.items = [];
        return;
      }

      quickPick.busy = true;

      try {
        const result = await searchFunction(query);

        // STALENESS CHECK: Only apply results if the query matches current value
        // This prevents stale results from overwriting newer search results.
        // Race condition example: User types "test", then "testing" quickly.
        // If "test" results arrive after "testing" results, we discard them.
        if (result.searchQuery === quickPick.value) {
          quickPick.items = result.items;

          // Filter to note items for logging (create-new items don't have matched)
          const noteItems = result.items.filter(isNoteItem);
          if (noteItems.length > 0) {
            this.out.infoNoWaiting(
              'note_names_set_in_quick_pick',
              new Val(
                noteItems.map((item) => item.matched.preview.name),
                ValType.ARR_USER_SPECIFIC
              ),
              new Val(quickPick.items.length, ValType.COUNT, 'number_of_items_in_quick_pick')
            );
          }
        } else {
          this.out.debugNoWaiting(
            'discarding_stale_search_results',
            new Val(result.searchQuery, ValType.USER_INFO_MESSAGE, 'result_query'),
            new Val(quickPick.value, ValType.USER_INFO_MESSAGE, 'current_query')
          );
        }
      } catch (error) {
        this.errorProcessor.processDecoratedError({
          userFacingMessageTitle: 'Search failed',
          logMessage: 'search_failed',
          error: error,
        });
      } finally {
        quickPick.busy = false;
      }
    });

    quickPick.onDidAccept(async () => {
      const selected = quickPick.selectedItems[0];

      if (selected) {
        if (isCannotCreateItem(selected)) {
          // Handle navigation to existing note when reason is NOTE_ALREADY_EXISTS
          if (selected.eligibilityReason === 'NOTE_ALREADY_EXISTS' && selected.existingNotes.length > 0) {
            const navigated = await this.handleNavigateToExistingNote(selected.existingNotes);
            if (navigated) {
              quickPick.hide();
            }
          }
          // For INVALID_FILE_NAME or when no existing notes, stay open (informational only)
          return;
        }

        if (isCreateNewItem(selected)) {
          await this.createNewNoteHandler.handleCreateNewNote(selected.searchQuery);
        } else if (isNoteItem(selected)) {
          this.editorActions.openNoteInEditor(selected.matched);
        }
      }

      quickPick.hide();
    });

    quickPick.show();
  }

  private async getMaxLengthForQuickPickLabel(): Promise<number> {
    return await this.configManager.getMaxLengthForQuickPickLabel();
  }

  private async performQuickSearch(query: string): Promise<SearchFunctionResult> {
    return this.performQuickSearchWithFilters(query, {});
  }

  private async performQuickSearchWithPredefinedSinceFilter(
    query: string,
    commandData: SinceTimeFilterCommandData
  ): Promise<SearchFunctionResult> {
    return this.performQuickSearchWithFilters(query, commandData.dateFilter);
  }

  private async performQuickSearchWithFilters(
    query: string,
    additionalFilters: Record<string, unknown>
  ): Promise<SearchFunctionResult> {
    const client = await this.thorgClientProvider.getClient();

    const response = await client.searchNotes({
      searchString: query,
      noteNameTruncationMaxLength: await this.getMaxLengthForQuickPickLabel(),
      ...additionalFilters,
    });

    const items = this.quickPickFormatter.formatResultsForQuickSearchWithCreateOption(
      response.previews,
      response.noteCreationEligibility
    );

    return { items, searchQuery: query };
  }

  /**
   * Handles navigation to an existing note from a cannot-create item.
   * Single note: navigates directly. Multiple notes: shows vault picker.
   * @returns true if navigation occurred, false if user cancelled
   */
  private async handleNavigateToExistingNote(existingNotes: ExistingNoteForNavigation[]): Promise<boolean> {
    if (existingNotes.length === 1) {
      this.editorActions.openExistingNote(existingNotes[0]);
      return true;
    }

    // Multiple notes - show vault picker
    const chosenNote = await this.showExistingNoteVaultPicker(existingNotes);
    if (chosenNote !== null) {
      this.editorActions.openExistingNote(chosenNote);
      return true;
    }
    return false;
  }

  /**
   * Shows a vault picker for selecting which existing note to navigate to.
   * Used when a note exists in multiple vaults.
   */
  private async showExistingNoteVaultPicker(
    existingNotes: ExistingNoteForNavigation[]
  ): Promise<ExistingNoteForNavigation | null> {
    const noteName = existingNotes[0].name;
    const picker: AsgardQuickPick<ExistingNoteForNavigation> =
      this.asgardQuickPickFactory.create<ExistingNoteForNavigation>({
        title: `Select vault for '${noteName}'`,
        placeholder: 'Choose which vault to navigate to...',
      });

    const pickerChoices: Array<AsgardQuickPickChoice<ExistingNoteForNavigation>> = existingNotes.map((note) => ({
      label: NoteUtil.getVaultNameFromPath(note.vaultPath),
      description: note.vaultPath,
      data: note,
    }));

    try {
      const result = await picker.show(pickerChoices);
      return result ? result.data : null;
    } finally {
      picker.dispose();
    }
  }
}

export { QuickSearchProvider };
