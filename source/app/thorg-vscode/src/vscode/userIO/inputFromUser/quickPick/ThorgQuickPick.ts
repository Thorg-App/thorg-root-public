import * as vscode from 'vscode';
import { QuickPick } from 'vscode';
import {
  ExistingNoteForNavigation,
  MatchedNotePreview,
  NoteCreationEligibilityReason,
} from '@thorg/core-shared';

/** Regular search result item */
export interface ThorgQuickPickNoteItem extends vscode.QuickPickItem {
  readonly itemType: 'note';
  readonly matched: MatchedNotePreview;
  readonly noteFilePath: string;
  label: string;
}

/** Special item for creating a new note */
export interface ThorgQuickPickCreateNewItem extends vscode.QuickPickItem {
  readonly itemType: 'create-new';
  readonly searchQuery: string;
  label: string;
}

/** Informational item shown when note creation is not possible */
export interface ThorgQuickPickCannotCreateItem extends vscode.QuickPickItem {
  readonly itemType: 'cannot-create';
  /** Human-readable reason why the note cannot be created */
  readonly reason: string;
  /**
   * Structured reason for ineligibility.
   * Enables programmatic handling without string parsing.
   */
  readonly eligibilityReason: NoteCreationEligibilityReason | null;
  /**
   * Existing notes when eligibilityReason is NOTE_ALREADY_EXISTS.
   * Empty array otherwise. Used for navigation to existing notes.
   */
  readonly existingNotes: ExistingNoteForNavigation[];
  label: string;
}

/** Union of all quick pick item types */
export type ThorgQuickPickItem = ThorgQuickPickNoteItem | ThorgQuickPickCreateNewItem | ThorgQuickPickCannotCreateItem;

/**
 * Type guard to check if a quick pick item is a note item.
 * Use this for type-safe access to the `matched` property.
 */
export function isNoteItem(item: ThorgQuickPickItem): item is ThorgQuickPickNoteItem {
  return item.itemType === 'note';
}

/**
 * Type guard to check if a quick pick item is a create-new item.
 */
export function isCreateNewItem(item: ThorgQuickPickItem): item is ThorgQuickPickCreateNewItem {
  return item.itemType === 'create-new';
}

/**
 * Type guard to check if a quick pick item is a cannot-create item.
 */
export function isCannotCreateItem(item: ThorgQuickPickItem): item is ThorgQuickPickCannotCreateItem {
  return item.itemType === 'cannot-create';
}

/**
 * This quick pick is designed to work with ThorgServer as turns off matching
 * that VSCode would do by default (so that we control it on server)
 * and allows us to control the sorting order.
 *
 * IF you want to have a SIMPLE quick pick with some items this is NOT the one to use.
 * */
export interface ThorgQuickPick extends QuickPick<ThorgQuickPickItem> {
  /**
   * sortByLabel is Supported in VSCode since 2020 but not added to the
   * type definition files 🤯. So we need to add this ourselves to the extended
   * type of `QuickPick` and it gets picked up by VSCode code.
   *
   * See https://github.com/microsoft/vscode/issues/73904#issuecomment-680298036
   *
   * Without setting this our sort order is not respected
   * [Issue Quick Pick Sort Order](thorg://notes/20mp06d7ybg1lsq5qz6tjkj)
   */
  sortByLabel?: boolean;
}

export class ThorgQuickPickFactory {
  static create(): ThorgQuickPick {
    const quickPick = vscode.window.createQuickPick<ThorgQuickPickItem>() as ThorgQuickPick;

    /**
     * Without setting this our sort order is not respected
     * [Issue Quick Pick Sort Order](thorg://notes/20mp06d7ybg1lsq5qz6tjkj) */
    quickPick.sortByLabel = false;

    /**
     * By setting this value to true by default the quick pick will stay open even if
     * we switch focus application away from VSCode and come back to VSCode.
     * It will also stay open when user clicks somewhere on the note.
     * The user needs to press 'Esc' key to close the lookup window.
     * */
    quickPick.ignoreFocusOut = true;

    /**
     * We are handling the matching ourselves at thorg server level and below.
     * Hence, we want to turn off any matching that quick pick would do for us */
    quickPick.matchOnDetail = false;
    quickPick.matchOnDescription = false;

    /** By default we aren't allowing selection of many items in quick pick. */
    quickPick.canSelectMany = false;

    return quickPick;
  }
}
