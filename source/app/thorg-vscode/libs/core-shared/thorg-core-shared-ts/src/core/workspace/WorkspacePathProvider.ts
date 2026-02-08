/**
 * Abstract interface for getting workspace folder paths.
 */
export interface WorkspacePathProvider {
  /**
   * Gets the path of the first workspace folder, or null if no workspace is open.
   *
   * @returns The file system path of the first workspace folder, or null
   */
  getFirstWorkspaceFolderPath(): string | null;
}
