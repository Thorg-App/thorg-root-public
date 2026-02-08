import { promises as fs } from 'fs';
import { FileFinder, FileFinderResult } from '../FileFinder';
import { AbsoluteFilePath } from '../../path/AbsoluteFilePath';
import { RelativeFilePath } from '../../path/RelativeFilePath';
import { Out, OutFactory, Val, ValError, ValType } from '@thorg/core-shared';

/**
 * Node.js fs-based implementation of FileFinder.
 *
 * Searches for files by walking up the directory hierarchy using the Node.js fs module.
 */
export class FileFinderNodeFs implements FileFinder {
  private readonly out: Out;

  constructor(outFactory: OutFactory) {
    this.out = outFactory.getOutForClass('FileFinderNodeFs');
  }

  async findFileUpHierarchy(
    startDirectory: AbsoluteFilePath,
    relativePathPattern: RelativeFilePath
  ): Promise<FileFinderResult | null> {
    let currentSearchDir = startDirectory;
    let previousDir: AbsoluteFilePath | null = null;

    // Walk up the directory hierarchy until we reach the root
    while (currentSearchDir.path !== previousDir?.path) {
      const candidateFilePath = currentSearchDir.resolve(relativePathPattern.path);

      if (await this.fileExists(candidateFilePath)) {
        this.out.debugNoWaiting(
          'Found file',
          candidateFilePath.toVal('found-file-path'),
          currentSearchDir.toVal('ancestor-directory')
        );

        return {
          foundFilePath: candidateFilePath,
          ancestorDirectory: currentSearchDir,
        };
      }

      previousDir = currentSearchDir;
      const parent = currentSearchDir.parent();

      if (parent === null) {
        // Reached the root without finding the file
        break;
      }

      currentSearchDir = parent;
    }

    this.out.debugNoWaiting(
      'File not found in hierarchy',
      startDirectory.toVal('start-directory'),
      relativePathPattern.toVal('relative-path-pattern')
    );

    return null;
  }

  /**
   * Checks if a file exists at the given path.
   */
  private async fileExists(filePath: AbsoluteFilePath): Promise<boolean> {
    try {
      await fs.access(filePath.path, fs.constants.F_OK);
      return true;
    } catch (error) {
      // File does not exist or is not accessible
      this.out.debugNoWaiting(
        'File does not exist or is not accessible',
        filePath.toVal('file-path'),
        new ValError(error)
      );
      return false;
    }
  }
}
