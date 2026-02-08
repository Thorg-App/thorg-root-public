import { ThorgBaseError, ThorgErrorOptions, Val, ValType } from '@thorg/core-shared';
import { AbsoluteFilePath } from '../../../file';

/**
 * Error that occurs during archive extraction operations.
 */
export class ArchiveExtractionError extends ThorgBaseError {
  constructor(opts: ThorgErrorOptions) {
    super(opts);
  }

  /**
   * Creates an ArchiveExtractionError for extraction failures.
   */
  public static extractionFailure(
    cause: Error,
    archivePath: AbsoluteFilePath,
    extractionDir: string
  ): ArchiveExtractionError {
    return new ArchiveExtractionError({
      message: 'Failed to extract archive',
      cause,
      values: [
        new Val(archivePath, ValType.FILE_PATH, 'archive_path'),
        new Val(extractionDir, ValType.FILE_PATH, 'extraction_directory'),
      ],
    });
  }

  /**
   * Creates an ArchiveExtractionError for unsupported archive formats.
   */
  public static unsupportedFormat(archivePath: string): ArchiveExtractionError {
    return new ArchiveExtractionError({
      message: 'Unsupported archive format',
      values: [new Val(archivePath, ValType.FILE_PATH, 'archive_path')],
    });
  }

  /**
   * Creates an ArchiveExtractionError for file system operations during extraction.
   */
  public static fileSystemError(cause: Error, path: string): ArchiveExtractionError {
    return new ArchiveExtractionError({
      message: 'File system error during archive extraction',
      cause,
      values: [new Val(path, ValType.FILE_PATH, 'affected_path')],
    });
  }

  /**
   * Creates an ArchiveExtractionError for zip file open failures.
   */
  public static zipOpenFailure(cause: Error | null, archivePath: string): ArchiveExtractionError {
    return new ArchiveExtractionError({
      message: 'Failed to open zip file',
      cause: cause || undefined,
      values: [new Val(archivePath, ValType.FILE_PATH, 'archive_path')],
    });
  }

  /**
   * Creates an ArchiveExtractionError for zip read stream failures.
   */
  public static zipReadStreamFailure(
    cause: Error | null,
    archivePath: string,
    entryPath: string
  ): ArchiveExtractionError {
    return new ArchiveExtractionError({
      message: 'Failed to open read stream for zip entry',
      cause: cause || undefined,
      values: [
        new Val(archivePath, ValType.FILE_PATH, 'archive_path'),
        new Val(entryPath, ValType.FILE_PATH, 'entry_path'),
      ],
    });
  }
}
