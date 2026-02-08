import { NamedCommand } from '../../../../startup';
import { QuickSearchProvider } from '../../../../search';
import {
  EditorState,
  IncorrectUserActionError,
  Note,
  OutFactory,
  SearchNotesRequestOptionalFields,
  ThorgClientProvider,
  Val,
  ValType,
} from '@thorg/core-shared';
import { PlaceHolder1Val, ThorgServerClient } from '@thorg/core';
import { ConfigManagerL1, UserMessageFactory } from '@thorg/core';
import { Out } from '@thorg/core-shared';
import { QuickPickFormatter, ThorgQuickPickItem } from '../../../../userIO';

export abstract class QuickSearchInSubtreeBase implements NamedCommand {
  protected out: Out;

  constructor(
    protected readonly searchProvider: QuickSearchProvider,
    protected readonly thorgClientProvider: ThorgClientProvider,
    protected readonly editorState: EditorState,
    protected readonly quickPickFormatter: QuickPickFormatter,
    protected readonly configManager: ConfigManagerL1,
    protected readonly userMessageFactory: UserMessageFactory,
    outFactory: OutFactory
  ) {
    this.out = outFactory.getOutForClass("QuickSearchInSubtreeBase");
  }

  abstract get id(): string;

  func(): Promise<void> {
    return this.showQuickSearchInputFilteredToSubtree();
  }

  private async showQuickSearchInputFilteredToSubtree() {
    const pathOfCurrentFocusedNote = this.editorState.getPathOfCurrentFocusedNote();

    if (!pathOfCurrentFocusedNote) {
      throw new IncorrectUserActionError({
        userMessage: this.userMessageFactory.inSubtreeSearchRequiresNoteOpen(),
        message: 'user-attempted-to-perform-in-subtree-search-without-note-open',
      });
    }

    const placeHolder1Val = this.getPlaceholderTemplate();

    const nameTruncationLength = (await this.getMaxLengthForQuickPickLabel()) - placeHolder1Val.affixesLength();

    const focusedNote = await (
      await this.getThorgClient()
    ).getNoteByPath({
      notePath: pathOfCurrentFocusedNote,
      noteNameTruncationMaxLength: nameTruncationLength,
    });

    let nameTruncated = focusedNote.nameTruncated;
    if (!nameTruncated) {
      nameTruncated = focusedNote.name;

      this.out.warnNoWaiting(
        'note_name_truncated_is_undefined_falling_back_to_full_name',
        new Val(focusedNote.name, ValType.NOTE_NAME, 'focused_note_name')
      );
    }

    const placeholder = placeHolder1Val.format(nameTruncated);

    await this.searchProvider.showQuickSearchInputImpl(
      (query: string) => this.performQuickSearchInSubtree(query, focusedNote),
      placeholder
    );
  }

  private async getThorgClient(): Promise<ThorgServerClient> {
    return this.thorgClientProvider.getClient();
  }

  protected abstract getPlaceholderTemplate(): PlaceHolder1Val;

  private async performQuickSearchInSubtree(
    query: string,
    focusedNote: Note
  ): Promise<{ items: ThorgQuickPickItem[]; searchQuery: string }> {
    const searchParams = {
      searchString: query,
      inSubtreeNameFilter: focusedNote.name,
      noteNameTruncationMaxLength: await this.getMaxLengthForQuickPickLabel(),
      ...this.getAdditionalSearchParams(),
    };

    const response = await (await this.getThorgClient()).searchNotes(searchParams);
    const items = this.quickPickFormatter.formatResultsForQuickSearch(response.previews);
    return { items, searchQuery: query };
  }

  protected abstract getAdditionalSearchParams(): SearchNotesRequestOptionalFields;

  private async getMaxLengthForQuickPickLabel(): Promise<number> {
    return await this.configManager.getMaxLengthForQuickPickLabel();
  }
}
