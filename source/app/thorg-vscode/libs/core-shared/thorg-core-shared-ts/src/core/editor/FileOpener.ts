/**
 * Abstract interface for opening files in the editor by path.
 */
export interface FileOpener {
  /**
   * Opens a file in the editor by its absolute path.
   *
   * @param absolutePath - The absolute file path to open
   */
  openFilePath(absolutePath: string): Promise<void>;
}
