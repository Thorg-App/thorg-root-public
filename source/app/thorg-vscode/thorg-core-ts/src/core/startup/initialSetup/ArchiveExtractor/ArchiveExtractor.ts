import { promises as fs } from 'fs';
import * as path from 'path';
import decompress from 'decompress';

import { ArchiveExtractionError } from './ArchiveExtractionError';
import { Out, OutFactory, Val, ValType } from '@thorg/core-shared';
import { AbsoluteFilePath } from '../../../file';

/**
 * Handles extraction of various archive formats (tar.gz, zip, etc.) to specified directories.
 */
export class ArchiveExtractor {
  private readonly out: Out;

  constructor(outFactory: OutFactory) {
    this.out = outFactory.getOutForClass("ArchiveExtractor");
  }

  /**
   * Extracts an archive to the specified directory.
   *
   * @param archivePath - Path to the archive file
   * @param extractionDir - Directory to extract files to
   * @returns Promise that resolves when extraction is complete
   * @throws ArchiveExtractionError if extraction fails
   */
  async extractArchive(archivePath: AbsoluteFilePath, extractionDir: string): Promise<void> {
    this.out.infoNoWaiting(
      'ArchiveExtractor_extractArchive_started',
      new Val(archivePath, ValType.FILE_PATH, 'archive'),
      new Val(extractionDir, ValType.FILE_PATH, 'destination')
    );

    await fs.mkdir(extractionDir, { recursive: true });

    try {
      await decompress(archivePath.path, extractionDir, {
        strip: 1,
        filter: (file) => {
          this.validateExtractionPath(file.path);
          return true;
        },
      });

      this.out.infoNoWaiting(
        'ArchiveExtractor_extractArchive_success',
        new Val(extractionDir, ValType.FILE_PATH, 'extracted_to')
      );
    } catch (error) {
      if (error instanceof ArchiveExtractionError) {
        throw error;
      }

      throw ArchiveExtractionError.extractionFailure(error as Error, archivePath, extractionDir);
    }
  }

  /**
   * Validates that a file path from an archive is safe for extraction.
   *
   * @param fileName - The file path from the archive entry
   * @throws ArchiveExtractionError if the path is unsafe
   *
   * @example
   * // These malicious paths would be rejected:
   * validateExtractionPath("../../../etc/passwd")     // Path traversal to system files
   * validateExtractionPath("/etc/passwd")              // Absolute path to system file
   * validateExtractionPath("/root/.bashrc")            // Absolute path to root config
   * validateExtractionPath("C:\\Windows\\System32\\drivers\\etc\\hosts") // Windows absolute
   *
   * @example
   * // These safe paths would be accepted:
   * validateExtractionPath("data/config.json")         // Relative path within extraction dir
   */
  private validateExtractionPath(fileName: string): void {
    // Reject paths with directory traversal
    if (fileName.includes('..')) {
      throw ArchiveExtractionError.fileSystemError(
        new Error(`Path traversal attempt in archive: ${fileName}`),
        fileName
      );
    }

    // Reject absolute paths (they would ignore extraction directory)
    if (path.isAbsolute(fileName)) {
      throw ArchiveExtractionError.fileSystemError(
        new Error(`Absolute path not allowed in archive: ${fileName}`),
        fileName
      );
    }
  }
}
