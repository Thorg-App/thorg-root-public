// noinspection ES6PreferShortImport

import * as nodePath from 'path';
import { Val, ValType } from '@thorg/core-shared';
import { AbsoluteFilePath } from './AbsoluteFilePath';
import { Directory } from '../directory/Directory';

/**
 * Represents a relative file system path.
 * Immutable.
 *
 * @example
 * ```typescript
 * const relativePath = new RelativeFilePath('src/main.ts');
 * const absolutePath = relativePath.toAbsoluteFilePath(projectDirectory);
 * ```
 */
export class RelativeFilePath {
  private cachedName: string | null = null;

  /**
   * Creates a new RelativeFilePath.
   *
   * @param relativePath - A relative path string. Must not be absolute.
   * @throws Error if the provided path is absolute.
   */
  constructor(private readonly relativePath: string) {
    if (nodePath.isAbsolute(relativePath)) {
      throw new Error(`Path is absolute, expected relative: path=[${relativePath}]`);
    }
  }

  /**
   * Exposes the relative filesystem path.
   *
   * Naming as `path` keeps consumers concise.
   */
  public get path(): string {
    return this.relativePath;
  }

  /**
   * Returns the file or directory name (the last segment of the path).
   *
   * The result is computed once on first access and cached for subsequent calls.
   * Works correctly on both Unix and Windows paths.
   *
   * @returns The name portion of the path (e.g., "file.txt" from "dir/file.txt").
   *
   * @example
   * ```typescript
   * const relativePath = new RelativeFilePath('src/main.ts');
   * relativePath.name(); // -> "main.ts"
   * ```
   */
  public name(): string {
    if (this.cachedName === null) {
      this.cachedName = nodePath.basename(this.relativePath);
    }
    return this.cachedName;
  }

  /**
   * Converts this relative path to an absolute path by resolving it against a base directory.
   *
   * @param baseDirectory - The directory to resolve this relative path against.
   * @returns An AbsoluteFilePath representing the resolved path.
   *
   * @example
   * ```typescript
   * const relativePath = new RelativeFilePath('src/main.ts');
   * const projectDir = new Directory(new AbsoluteFilePath('/home/user/project'));
   * const absolutePath = relativePath.toAbsoluteFilePath(projectDir);
   * // absolutePath.path -> "/home/user/project/src/main.ts"
   * ```
   */
  public toAbsoluteFilePath(baseDirectory: Directory): AbsoluteFilePath {
    return baseDirectory.resolve(this.relativePath);
  }

  public toString(): string {
    return this.relativePath;
  }

  /**
   * Creates a Val instance for structured logging.
   *
   * @param description - Optional description for the Val. Defaults to 'relative path'.
   * @returns A Val instance with ValType.PATH_STR.
   */
  public toVal(description?: string): Val {
    return new Val(this.relativePath, ValType.PATH_STR, description ?? 'relative path');
  }
}
