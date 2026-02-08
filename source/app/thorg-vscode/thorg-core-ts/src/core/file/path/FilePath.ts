// noinspection ES6PreferShortImport

import * as nodePath from 'path';
import { Val, ValType, ThorgBaseError } from '@thorg/core-shared';
import { AbsoluteFilePath } from './AbsoluteFilePath';
import { RelativeFilePath } from './RelativeFilePath';

/**
 * Error thrown when attempting invalid FilePath conversions.
 *
 * @example
 * ```typescript
 * try {
 *   const filePath = FilePath.relative('src/main.ts');
 *   filePath.toAbsoluteFilePath(); // Throws FilePathConversionError
 * } catch (error) {
 *   if (error instanceof FilePathConversionError) {
 *     console.error('Cannot convert relative path to absolute');
 *   }
 * }
 * ```
 */
export class FilePathConversionError extends ThorgBaseError {
  constructor(message: string, pathValue: string) {
    super({
      message,
      values: [new Val(pathValue, ValType.PATH_STR, 'attempted path')],
    });
    this.name = FilePathConversionError.name;
    Object.setPrototypeOf(this, FilePathConversionError.prototype);
  }
}

/**
 * A file path that can be either absolute or relative.
 * Provides type-safe conversion methods and flags to check path type.
 *
 * This is a wrapper class that provides a unified interface for working with both
 * absolute and relative paths. Use the static factory methods to create instances,
 * and the conversion methods to extract the specific path type when needed.
 *
 * @example
 * ```typescript
 * // Create from string (auto-detected)
 * const path1 = FilePath.from('/usr/local/bin');
 * if (path1.isAbsolute) {
 *   const absolutePath = path1.toAbsoluteFilePath();
 * }
 *
 * // Create with explicit type
 * const path2 = FilePath.relative('src/main.ts');
 * if (path2.isRelative) {
 *   const relativePath = path2.toRelativeFilePath();
 * }
 *
 * // Create from typed instances
 * const absolutePath = new AbsoluteFilePath('/home/user/file.txt');
 * const path3 = FilePath.absolute(absolutePath);
 * ```
 */
export class FilePath {
  private constructor(
    private readonly pathString: string,
    private readonly _isAbsolute: boolean
  ) {}

  // ==================== Factory Methods ====================

  /**
   * Creates a FilePath from an absolute path string or AbsoluteFilePath instance.
   *
   * @param path - An absolute path string or AbsoluteFilePath instance.
   * @returns A new FilePath instance marked as absolute.
   *
   * @example
   * ```typescript
   * const path1 = FilePath.absolute('/usr/local/bin');
   * const path2 = FilePath.absolute(new AbsoluteFilePath('/home/user'));
   * ```
   */
  public static absolute(path: string | AbsoluteFilePath): FilePath {
    const pathString = typeof path === 'string' ? path : path.path;
    return new FilePath(pathString, true);
  }

  /**
   * Creates a FilePath from a relative path string or RelativeFilePath instance.
   *
   * @param path - A relative path string or RelativeFilePath instance.
   * @returns A new FilePath instance marked as relative.
   *
   * @example
   * ```typescript
   * const path1 = FilePath.relative('src/main.ts');
   * const path2 = FilePath.relative(new RelativeFilePath('config/app.json'));
   * ```
   */
  public static relative(path: string | RelativeFilePath): FilePath {
    const pathString = typeof path === 'string' ? path : path.path;
    return new FilePath(pathString, false);
  }

  /**
   * Creates a FilePath from a string or typed path instance, auto-detecting whether it's absolute or relative.
   *
   * For strings, uses Node.js path.isAbsolute() to determine the type.
   * For typed instances (AbsoluteFilePath, RelativeFilePath), uses the appropriate factory method.
   *
   * @param path - A path string, AbsoluteFilePath, or RelativeFilePath.
   * @returns A new FilePath instance with the correct type flag.
   *
   * @example
   * ```typescript
   * const path1 = FilePath.from('/usr/local/bin'); // absolute
   * const path2 = FilePath.from('src/main.ts'); // relative
   * const path3 = FilePath.from(new AbsoluteFilePath('/home/user')); // absolute
   * ```
   */
  public static from(path: string | AbsoluteFilePath | RelativeFilePath): FilePath {
    if (path instanceof AbsoluteFilePath) {
      return FilePath.absolute(path);
    } else if (path instanceof RelativeFilePath) {
      return FilePath.relative(path);
    } else {
      // string path - detect if absolute or relative
      const isAbsolute = nodePath.isAbsolute(path);
      return new FilePath(path, isAbsolute);
    }
  }

  // ==================== Properties ====================

  /**
   * Gets the path string.
   */
  public get path(): string {
    return this.pathString;
  }

  /**
   * Returns true if this path is absolute.
   */
  public get isAbsolute(): boolean {
    return this._isAbsolute;
  }

  /**
   * Returns true if this path is relative.
   */
  public get isRelative(): boolean {
    return !this._isAbsolute;
  }

  // ==================== Conversion Methods ====================

  /**
   * Converts this FilePath to an AbsoluteFilePath.
   *
   * @returns An AbsoluteFilePath instance.
   * @throws FilePathConversionError if this path is relative.
   *
   * @example
   * ```typescript
   * const filePath = FilePath.from('/usr/local/bin');
   * const absolutePath = filePath.toAbsoluteFilePath(); // OK
   *
   * const relativePath = FilePath.from('src/main.ts');
   * relativePath.toAbsoluteFilePath(); // Throws FilePathConversionError
   * ```
   */
  public toAbsoluteFilePath(): AbsoluteFilePath {
    if (!this._isAbsolute) {
      throw new FilePathConversionError(
        'Cannot convert relative path to AbsoluteFilePath',
        this.pathString
      );
    }
    return new AbsoluteFilePath(this.pathString);
  }

  /**
   * Converts this FilePath to a RelativeFilePath.
   *
   * @returns A RelativeFilePath instance.
   * @throws FilePathConversionError if this path is absolute.
   *
   * @example
   * ```typescript
   * const filePath = FilePath.from('src/main.ts');
   * const relativePath = filePath.toRelativeFilePath(); // OK
   *
   * const absolutePath = FilePath.from('/usr/local/bin');
   * absolutePath.toRelativeFilePath(); // Throws FilePathConversionError
   * ```
   */
  public toRelativeFilePath(): RelativeFilePath {
    if (this._isAbsolute) {
      throw new FilePathConversionError(
        'Cannot convert absolute path to RelativeFilePath',
        this.pathString
      );
    }
    return new RelativeFilePath(this.pathString);
  }

  // ==================== Utility Methods ====================

  public toString(): string {
    return this.pathString;
  }

  /**
   * Creates a Val instance for structured logging.
   *
   * @param description - Optional description for the Val. Defaults to 'file path'.
   * @returns A Val instance with ValType.PATH_STR.
   */
  public toVal(description?: string): Val {
    return new Val(this.pathString, ValType.PATH_STR, description ?? 'file path');
  }
}
