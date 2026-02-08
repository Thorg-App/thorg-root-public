import { ThorgBaseError, ThorgErrorOptions } from '@thorg/core-shared';
import { Val } from '@thorg/core-shared';
import { ValType } from '@thorg/core-shared';
import { AbsoluteFilePath } from '../path/AbsoluteFilePath';

/**
 * Options for constructing a {@link FileError}.
 * Extends {@link ThorgErrorOptions} to include an optional file path.
 */
export interface FileErrorOptions extends ThorgErrorOptions {
  /**
   * The path of the file related to this error.
   * Can be a string or a {@link AbsoluteFilePath} instance.
   */
  filePath?: AbsoluteFilePath;

  filePathDescription?: string;

  attemptedWriteContent?: string | undefined;
}

/**
 * Custom error class for file-related operations.
 * This class extends {@link ThorgBaseError} to provide structured error information
 * specific to file operations, optionally including the path of the file involved.
 *
 * @example
 * ```typescript
 * import { FileError, FileErrorOptions } from './FileError'; // Adjust path as necessary
 * import { FilePath } from '../FilePath'; // Adjust path as necessary
 * import { Val } from '@thorg/core-shared';
 * import { ValType } from '@thorg/core-shared';
 *
 * const problematicPath = new FilePath("/path/to/nonexistent.txt");
 * if (!problematicPath.exists()) {
 *   throw new FileError({
 *     message: "File not found",
 *     filePath: problematicPath,
 *     // Optionally, add more context values
 *     // values: [new Val("some other context", ValType.NOTE, undefined, "otherContext")]
 *   });
 * }
 *
 * // Example with string path and cause
 * const anotherPath = "/another/path/error.log";
 * try {
 *   // some file operation that fails
 *   throw new Error("Underlying I/O issue");
 * } catch (e: any) {
 *   throw new FileError({
 *     message: "Failed to write to log",
 *     filePath: anotherPath,
 *     cause: e
 *   });
 * }
 * ```
 */
export class FileError extends ThorgBaseError {
  /**
   * The file path associated with this error, if provided and resolved to a string.
   * This offers direct, type-safe access to the path string.
   */
  public readonly filePath?: string;

  /**
   * Constructs a new `FileError`.
   * @param opts - Options for configuring the error, conforming to {@link FileErrorOptions}.
   */
  constructor(opts: FileErrorOptions) {
    // Prepare options for ThorgBaseError constructor
    // Start with a mutable copy of existing values, or an empty array if none.
    const currentValues: Val[] = opts.values ? [...opts.values] : [];
    let resolvedPathString: string | undefined = undefined;

    if (opts.filePath) {
      resolvedPathString = opts.filePath.path;

      // Add the filePath as a Val if it's a non-empty string
      if (resolvedPathString && resolvedPathString.length > 0) {
        currentValues.push(new Val(resolvedPathString, ValType.FILE_PATH, opts.filePathDescription));
      } else {
        // If opts.filePath was provided but resolved to an empty or undefined string,
        // set resolvedPathString to undefined to reflect it wasn't meaningfully processed.
        resolvedPathString = undefined;
      }
    }

    const baseOpts: ThorgErrorOptions = {
      message: opts.message,
      cause: opts.cause,
      values: currentValues.length > 0 ? Object.freeze(currentValues) : undefined,
    };

    super(baseOpts);
    this.name = FileError.name;
    this.filePath = resolvedPathString;

    // Ensure correct prototype chain for instanceof checks, consistent with ThorgServerStarterError
    Object.setPrototypeOf(this, FileError.prototype);
  }
}
