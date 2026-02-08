import {
  MatchedNotePreview,
  NoteCreationEligibility,
  Out,
  OutFactory,
  Val,
  ValType,
} from '@thorg/core-shared';
import { NoteUtil } from '@thorg/core';
import {
  ThorgQuickPickCannotCreateItem,
  ThorgQuickPickCreateNewItem,
  ThorgQuickPickItem,
  ThorgQuickPickNoteItem,
} from './ThorgQuickPick';

export class QuickPickFormatter {
  private out: Out;

  constructor(outFactory: OutFactory) {
    this.out = outFactory.getOutForClass('QuickPickFormatter');
  }

  public formatResultsForQuickSearch(realResults: MatchedNotePreview[]): ThorgQuickPickNoteItem[] {
    // Delegate to main method with create-new disabled
    const notEligible: NoteCreationEligibility = {
      isEligibleForNewNote: false,
      noteNameForCreation: '',
      reasonWhyNotEligible: null,
      reason: null,
      existingNotes: [],
    };
    return this.formatResultsForQuickSearchWithCreateOption(realResults, notEligible) as ThorgQuickPickNoteItem[];
  }

  /**
   * Creates a "Create new note" quick pick item.
   * @param searchQuery The search query that will become the new note name
   */
  public createNewNoteItem(searchQuery: string): ThorgQuickPickCreateNewItem {
    return {
      itemType: 'create-new',
      label: '$(add) Create new note',
      description: `"${searchQuery}"`,
      detail: 'Create a new note with this name',
      searchQuery: searchQuery,
      alwaysShow: true,
    };
  }

  /**
   * Creates a "Cannot create note" quick pick item from eligibility info.
   * Label varies based on reason:
   * - NOTE_ALREADY_EXISTS: Actionable "Go to existing" prompt
   * - INVALID_FILE_NAME: Non-actionable error message
   */
  public cannotCreateNoteItem(eligibility: NoteCreationEligibility): ThorgQuickPickCannotCreateItem {
    const isNavigable = eligibility.reason === 'NOTE_ALREADY_EXISTS' && eligibility.existingNotes.length > 0;
    const label = isNavigable
      ? `$(warning) Cannot create. Go to existing '${eligibility.noteNameForCreation}' instead?`
      : '$(error) Cannot create note';

    return {
      itemType: 'cannot-create',
      label: label,
      description: isNavigable ? undefined : `"${eligibility.noteNameForCreation}"`,
      detail: eligibility.reasonWhyNotEligible ?? undefined,
      reason: eligibility.reasonWhyNotEligible ?? '',
      eligibilityReason: eligibility.reason,
      existingNotes: eligibility.existingNotes,
      alwaysShow: true,
    };
  }

  /**
   * Formats search results for quick search, optionally adding a "Create new note" option
   * or showing why creation is not possible.
   */
  public formatResultsForQuickSearchWithCreateOption(
    realResults: MatchedNotePreview[],
    eligibility: NoteCreationEligibility
  ): ThorgQuickPickItem[] {
    const noteItems: ThorgQuickPickNoteItem[] = realResults.map((matched) =>
      this.mapMatchedToQuickPickItem(matched)
    );

    if (eligibility.isEligibleForNewNote) {
      return [...noteItems, this.createNewNoteItem(eligibility.noteNameForCreation)];
    }

    // Show why creation is not possible when there's a search query and a reason
    const hasSearchQuery = (eligibility.noteNameForCreation?.length ?? 0) > 0;
    if (hasSearchQuery && eligibility.reasonWhyNotEligible !== null) {
      return [...noteItems, this.cannotCreateNoteItem(eligibility)];
    }

    return noteItems;
  }

  private formatDescription(matched: MatchedNotePreview) {
    return matched.preview.description || '';
  }

  private formatMainLabel(matched: MatchedNotePreview) {
    if (matched.preview.nameTruncated) {
      return matched.preview.nameTruncated;
    } else {
      this.out.warnNoWaiting('nameTruncated is undefined, falling back to full name');

      // Fallback to the full name if no truncated version is available.
      return matched.preview.name;
    }
  }

  private getFilePath(result: MatchedNotePreview): string {
    return NoteUtil.getFilePath(result);
  }

  private formatDetail(matched: MatchedNotePreview): string {
    if (matched === undefined) {
      this.out.errorNoWaiting('formatDetail given undefined note');

      return 'undefined';
    }

    if (matched.preview.truncatedMarkdown === undefined) {
      this.out.warnNoWaiting(
        'formatDetail given note with undefined truncatedMarkdown',
        new Val(matched, ValType.NOTE)
      );
    }

    const safeMarkdown = matched.preview.truncatedMarkdown || '';

    return `[${NoteUtil.vaultNameWithoutPath(matched)}][${matched.preview.title}] ${safeMarkdown}`;
  }

  /**
   * Maps a MatchedNotePreview to a ThorgQuickPickNoteItem.
   * Centralizes the mapping logic to maintain DRY principle.
   */
  private mapMatchedToQuickPickItem(matched: MatchedNotePreview): ThorgQuickPickNoteItem {
    return {
      itemType: 'note' as const,
      label: this.formatMainLabel(matched),
      description: this.formatDescription(matched),
      detail: this.formatDetail(matched),
      noteFilePath: this.getFilePath(matched),
      matched: matched,
      // Disable VSCode's built-in filtering - we handle filtering server-side
      alwaysShow: true,
    };
  }
}
