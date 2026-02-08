import { Disposable } from '@thorg/core-shared';

/**
 * Handler interface for active markdown native editor changes.
 *
 * Implementations receive document changes from the native VSCode editor
 * and process them (e.g., send to server for sync with webview).
 */
export interface ActiveMarkdownNativeEditorChangeHandler extends Disposable {
  /** Handler name used for logging purposes. */
  readonly handlerName: string;

  /**
   * Handle a document change from the native editor.
   *
   * @param filePath - Absolute path to the markdown file
   * @param fullDocument - Complete document content including frontmatter
   * @param timestampMillis - Client timestamp when the change was made
   */
  handleChange(filePath: string, fullDocument: string, timestampMillis: number): Promise<void>;
}
