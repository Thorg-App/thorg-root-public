import { AbsoluteFilePath } from '../../../core';

/**
 * Represents a test workspace created for integration testing.
 *
 * Encapsulates the workspace file path and provides test-specific
 * functionality for working with workspace directories.
 */
export class TestWorkspace {
  constructor(
    private readonly workspacePath: AbsoluteFilePath,
    readonly initialNoteCount: number
  ) {}

  /**
   * Gets the workspace directory path.
   */
  get path(): AbsoluteFilePath {
    return this.workspacePath;
  }

  /**
   * Gets the string representation of the workspace path.
   * Convenient for logging and debugging.
   */
  get pathString(): string {
    return this.workspacePath.path;
  }

  /**
   * Resolves a sub-path within the workspace directory.
   *
   * @param subPath The relative path within the workspace
   * @returns A FilePath representing the resolved path
   */
  resolve(subPath: string): AbsoluteFilePath {
    return this.workspacePath.resolve(subPath);
  }

  /**
   * Verifies that the workspace directory exists.
   * Delegates to the underlying FilePath verification.
   */
  async verifyExistsAsync(): Promise<void> {
    await this.workspacePath.verifyExistsAsync();
  }

  toString(): string {
    return `TestWorkspace{path=${this.pathString}, initialNoteCount=${this.initialNoteCount}}`;
  }
}
