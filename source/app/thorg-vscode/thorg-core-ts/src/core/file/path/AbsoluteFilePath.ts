// noinspection ES6PreferShortImport

import * as path from 'path';
import { promises as fsAsync } from 'fs';
import { FileError } from '../exception/FileError';
import { Val, ValType } from '@thorg/core-shared';

export class AbsoluteFilePath {
  // Immutable storage
  constructor(private readonly absolutePath: string) {}

  private cachedName: string | null = null;

  /**
   * Exposes the absolute filesystem path.
   *
   * Naming as `path` keeps consumers concise.
   */
  public get path(): string {
    return this.absolutePath;
  }

  public toString(): string {
    return this.path;
  }

  public contains(subPath: string): boolean {
    return this.absolutePath.includes(subPath);
  }

  /**
   * Deletes the file or directory if it exists.
   *
   * IF it is a directory the contents of directory will be deleted recursively. */
  async deleteIfExists(): Promise<void> {
    // The force option makes it not throw if the path doesn't exist.
    // The recursive option handles both files and directories.
    await fsAsync.rm(this.absolutePath, { recursive: true, force: true });
  }

  /**
   * Resolves a sub-path against this `FilePath`'s absolute path.
   *
   * If `subPath` is an absolute path, it will be returned as a new `FilePath`.
   * Otherwise, `subPath` will be joined to this `FilePath`'s path.
   * This method ensures cross-platform path resolution.
   *
   * @param subPath The path segment or absolute path to resolve.
   * @returns A new `FilePath` instance representing the resolved path.
   *
   * @example
   * ```
   * const base = new FilePath("/usr/local");
   * base.resolve("bin").path; // -> "/usr/local/bin" (on POSIX)
   * base.resolve("../share").path; // -> "/usr/share" (on POSIX)
   * base.resolve("/etc/hosts").path; // -> "/etc/hosts" (on POSIX, subPath is absolute)
   *
   * const winBase = new FilePath("C:\\Users\\Default");
   * winBase.resolve("Desktop").path; // -> "C:\\Users\\Default\\Desktop"
   * winBase.resolve("..\\Public").path; // -> "C:\\Users\\Public"
   * winBase.resolve("D:\\Data").path; // -> "D:\\Data" (subPath is absolute)
   * ```
   */
  resolve(subPath: string): AbsoluteFilePath {
    const resolvedPath = path.resolve(this.absolutePath, subPath);

    return new AbsoluteFilePath(resolvedPath);
  }

  /**
   * Returns the parent directory of this path, or `null` if this path has no parent.
   *
   * A path has no parent when it is a root path (e.g., "/" on Unix or "C:\" on Windows).
   *
   * @returns A new `FilePath` instance representing the parent directory, or `null` if at root.
   *
   * @example
   * ```
   * const filePath = new FilePath("/usr/local/bin");
   * filePath.parent()?.path; // -> "/usr/local"
   *
   * const winPath = new FilePath("C:\\Users\\Default\\Desktop");
   * winPath.parent()?.path; // -> "C:\\Users\\Default"
   *
   * const rootPath = new FilePath("/");
   * rootPath.parent(); // -> null (root has no parent)
   *
   * const winRootPath = new FilePath("C:\\");
   * winRootPath.parent(); // -> null (drive root has no parent)
   * ```
   */
  parent(): AbsoluteFilePath | null {
    const parentPath = path.dirname(this.absolutePath);

    // If dirname returns the same path, we're at root (no parent)
    if (parentPath === this.absolutePath) {
      return null;
    }

    return new AbsoluteFilePath(parentPath);
  }

  /**
   * Returns the file or directory name (the last segment of the path).
   *
   * The result is computed once on first access and cached for subsequent calls.
   * Works correctly on both Unix and Windows paths.
   *
   * @returns The name portion of the path (e.g., "file.txt" from "/usr/local/file.txt"
   *          or "file.txt" from "C:\Users\file.txt").
   *
   * @example
   * ```
   * const filePath = new FilePath("/usr/local/bin/script.sh");
   * filePath.name(); // -> "script.sh"
   *
   * const winPath = new FilePath("C:\\Users\\Default\\file.txt");
   * winPath.name(); // -> "file.txt"
   *
   * const dirPath = new FilePath("/usr/local/bin/");
   * dirPath.name(); // -> "bin" (trailing slash is handled)
   * ```
   */
  public name(): string {
    if (this.cachedName === null) {
      this.cachedName = path.basename(this.absolutePath);
    }
    return this.cachedName;
  }

  async doesNotExistAsync(): Promise<boolean> {
    return !(await this.existsAsync());
  }

  /**
   * Checks if the file or directory at this path exists.
   * @returns Promise that resolves to `true` if the path exists, `false` otherwise.
   */
  async existsAsync(): Promise<boolean> {
    try {
      await fsAsync.access(this.absolutePath);
      return true;
    } catch {
      return false;
    }
  }

  async verifyExistsAsync(extraInfo: string = ''): Promise<void> {
    if (!(await this.existsAsync())) {
      let message = 'File or directory does not exist';

      if (extraInfo !== '') {
        message += ` extraInfo=[${extraInfo}]`;
      }

      throw new FileError({
        message: message,
        filePath: this,
      });
    }
  }

  async verifyDoesNotExistAsync(extraInfo: string = ''): Promise<void> {
    if (await this.existsAsync()) {
      let message = 'File or directory exists expected not to exist.';

      if (extraInfo !== '') {
        message += ` extraInfo=[${extraInfo}]`;
      }

      throw new FileError({
        message: message,
        filePath: this,
      });
    }
  }

  async verifyIsFileAsync(): Promise<this> {
    await this.verifyExistsAsync();

    const stat = await fsAsync.stat(this.absolutePath);

    if (!stat.isFile()) {
      throw new FileError({
        message: 'Path exists but is not a file',
        filePath: this,
      });
    }

    return this;
  }

  async verifyIsDirectoryAsync(): Promise<void> {
    await this.verifyExistsAsync();

    const stat = await fsAsync.stat(this.absolutePath);

    if (!stat.isDirectory()) {
      throw new FileError({
        message: 'Path exists but is not a directory',
        filePath: this,
      });
    }
  }

  toVal(description: string): Val {
    return new Val(this.absolutePath, ValType.PATH_STR, description);
  }

  async isDirectory(): Promise<boolean> {
    return (await fsAsync.stat(this.absolutePath)).isDirectory();
  }

  async isFile(): Promise<boolean> {
    return (await fsAsync.stat(this.absolutePath)).isFile();
  }
}
