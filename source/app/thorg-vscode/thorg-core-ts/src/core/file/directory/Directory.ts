import { AbsoluteFilePath } from '../path/AbsoluteFilePath';
import { promises as fsPromises } from 'fs';
import { Val, ValType } from '@thorg/core-shared';
import { FileError } from '../exception/FileError';

/**
 * Base interface for all directory types in the system.
 *
 * IMPORTANT: All interfaces extending IDirectory must include a brand property:
 *   readonly __brand: 'TypeName';
 *
 * This ensures compile-time type discrimination and prevents structural typing bugs.
 *
 * NOTE: Naming of [IDirectory] is temporary (to avoid modifying too many files already in flight)
 * we should aim for 'DirectoryImpl'/Directory naming rather than Directory/IDirectory */
export interface IDirectory {
  readonly path: AbsoluteFilePath;

  deleteIfExists(): Promise<this>;

  parent(): Directory | null;

  endsWith(subPath: string): boolean;

  resolve(relativePath: string): AbsoluteFilePath;

  resolveDirectory(relativePath: string): Directory;

  toVal(description?: string): Val;

  verifyExistsAsync(): Promise<this>;

  verifyDoesNotExistAsync(extraInfo?: string): Promise<this>;

  exists(): Promise<any>;

  /**
   * Asynchronously creates the directory represented by this object, including any necessary but nonexistent parent directories.
   * If the directory already exists, the Promise is resolved without an error.
   *
   * This method is analogous to `mkdir -p` in Unix or `Files.createDirectories` in Java.
   *
   * @returns A Promise that resolves to `void` when the directory has been successfully created or already exists.
   * @throws {Error} If the directory cannot be created due to an underlying file system error
   *         (e.g., insufficient permissions, a component of the path already exists but is not a directory,
   *         or other system-specific errors like an invalid path).
   */
  mkdirs(): Promise<this>;

  recreateDeletingPreExistingFiles(): Promise<this>;
}

export class Directory implements IDirectory {
  private readonly _path: AbsoluteFilePath;

  // Overload signatures
  constructor(path: AbsoluteFilePath);
  constructor(path: string);

  // Implementation
  constructor(path: AbsoluteFilePath | string) {
    if (typeof path === 'string') {
      this._path = new AbsoluteFilePath(path);
    } else {
      this._path = path;
    }
  }

  get path(): AbsoluteFilePath {
    return this._path;
  }

  async deleteIfExists(): Promise<this> {
    await this._path.deleteIfExists();

    return this;
  }

  parent(): Directory | null {
    const parentPath = this._path.parent();
    if (parentPath === null) {
      return null;
    }
    return new Directory(parentPath);
  }

  endsWith(subPath: string): boolean {
    return this._path.path.endsWith(subPath);
  }

  resolve(relativePath: string): AbsoluteFilePath {
    return this._path.resolve(relativePath);
  }

  resolveDirectory(relativePath: string): Directory {
    const resolvedPath = this._path.resolve(relativePath);

    return new Directory(resolvedPath);
  }

  toVal(description?: string): Val {
    return new Val(this._path.path, ValType.FILE_PATH, description);
  }

  async verifyExistsAsync(): Promise<this> {
    if (!(await this.exists())) {
      let msg = 'Directory does not exist';

      throw new FileError({
        message: msg,
        filePath: this._path,
      });
    }

    return this;
  }

  async verifyDoesNotExistAsync(extraInfo?: string): Promise<this> {
    if (await this.exists()) {
      let msg = 'Directory already exists';

      if (extraInfo) {
        msg += ` extraInfo=[${extraInfo}]`;
      }

      throw new FileError({
        message: msg,
        filePath: this._path,
      });
    }

    return this;
  }

  async exists() {
    return await this._path.existsAsync();
  }

  /**
   * Asynchronously creates the directory represented by this object, including any necessary but nonexistent parent directories.
   * If the directory already exists, the Promise is resolved without an error.
   *
   * This method is analogous to `mkdir -p` in Unix or `Files.createDirectories` in Java.
   *
   * @returns A Promise that resolves to `void` when the directory has been successfully created or already exists.
   * @throws {Error} If the directory cannot be created due to an underlying file system error
   *         (e.g., insufficient permissions, a component of the path already exists but is not a directory,
   *         or other system-specific errors like an invalid path).
   */
  async mkdirs(): Promise<this> {
    const dirPath = this._path.path; // Get the string representation of the FilePath

    // Use fs.promises.mkdir with the recursive option set to true.
    // This handles creating all parent directories if they don't exist.
    // It also ensures that no error is thrown if the directory already exists.
    await fsPromises.mkdir(dirPath, { recursive: true });

    return this;
  }

  async recreateDeletingPreExistingFiles(): Promise<this> {
    await this.deleteIfExists();
    await this.mkdirs();

    return this;
  }
}
