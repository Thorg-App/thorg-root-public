import { Disposable } from '@thorg/core-shared';

/** Handler interface for focus note changes. */
export interface FocusNoteChangeHandler extends Disposable {
  /** Handler used for logging purposes. */
  readonly handlerName: string;

  /**
   * @param notePath path of the focused note, NULL when we don't have an editor focused,
   *  or the focused editor is not a markdown file.*/
  handleFocusChange(notePath: string | null): Promise<void>;
}
