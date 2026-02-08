import { AbsoluteFilePath } from '../path/AbsoluteFilePath';
import { RelativeFilePath } from '../path/RelativeFilePath';

/**
 * Result of a file search operation.
 *
 * Contains both the found file path and the ancestor directory where it was found.
 */
export interface FileFinderResult {
  /**
   * The absolute path to the found file.
   */
  readonly foundFilePath: AbsoluteFilePath;

  /**
   * The ancestor directory where the file was found.
   * This is the directory that contains the file (directly or at the relative path).
   */
  readonly ancestorDirectory: AbsoluteFilePath;
}

/**
 * Finds files by searching up the directory hierarchy.
 *
 * Supports two search modes:
 * 1. Direct child: File must be directly under an ancestor directory
 * 2. Deep child: File is at a relative path deeper under an ancestor directory
 *
 * @example
 * ```typescript
 * // Direct child search (e.g., 'dendron.yml')
 * const result = await fileFinder.findFileUpHierarchy(
 *   new AbsoluteFilePath('/workspace/projects/foo'),
 *   new RelativeFilePath('dendron.yml')
 * );
 * // Checks: /workspace/projects/foo/dendron.yml
 * //         /workspace/projects/dendron.yml
 * //         /workspace/dendron.yml
 *
 * // Deep child search (e.g., '.thorg/data/workspace_config.json')
 * const result = await fileFinder.findFileUpHierarchy(
 *   new AbsoluteFilePath('/workspace/projects/some-project'),
 *   new RelativeFilePath('.thorg/data/workspace_config.json')
 * );
 * // Checks: /workspace/projects/some-project/.thorg/data/workspace_config.json
 * //         /workspace/projects/.thorg/data/workspace_config.json
 * //         /workspace/.thorg/data/workspace_config.json
 * ```
 */
export interface FileFinder {
  /**
   * Searches for a file by walking up the directory hierarchy.
   *
   * Starting from `startDirectory`, checks if `relativePathPattern` exists
   * (either as a direct child or deep child). If not found, moves to the parent
   * directory and repeats until the file is found or the root is reached.
   *
   * @param startDirectory - The directory to start searching from.
   * @param relativePathPattern - The relative path pattern to search for.
   *                              Can be a simple filename (e.g., 'dendron.yml') or
   *                              a deeper path (e.g., '.thorg/data/workspace_config.json').
   * @returns FileFinderResult if found, null otherwise.
   */
  findFileUpHierarchy(
    startDirectory: AbsoluteFilePath,
    relativePathPattern: RelativeFilePath
  ): Promise<FileFinderResult | null>;
}
