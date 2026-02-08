// noinspection ES6PreferShortImport

import { AbsoluteFilePath } from '../path/AbsoluteFilePath';
import { promises as fs } from 'fs';
import { Directory } from '../directory/Directory';

export class AsgardFile {
  constructor(private readonly _path: AbsoluteFilePath) {}

  public get path(): AbsoluteFilePath {
    return this._path;
  }

  public get parent(): Directory | null {
    const parentPath = this._path.parent();
    if (parentPath === null) {
      return null;
    }
    return new Directory(parentPath);
  }

  public async doesNotExistAsync(): Promise<boolean> {
    return !(await this.path.existsAsync());
  }

  public async existsAsync(): Promise<boolean> {
    return await this.path.existsAsync();
  }

  public async delete(): Promise<void> {
    await fs.unlink(this.path.path);
  }

  /**
   * Reads a UTF-8 text file and returns its contents.
   */
  async readText(): Promise<string> {
    // will reject if the file doesn’t exist or can’t be read
    return await fs.readFile(this.path.path, 'utf-8');
  }

  /**
   * Asynchronously copies the file represented by this object to a new location.
   *
   * @param destinationPath The FilePath object representing the destination file path.
   *                       The parent directory of the destinationPath must already exist.
   *                       If it doesn't, `fs.copyFile` will throw an error.
   * @returns A Promise that resolves to `void` when the file has been successfully copied.
   * @throws {Error} If the file cannot be copied (e.g., source file not found,
   *         destination directory does not exist, permissions issues).
   */
  public async copyTo(destinationPath: AbsoluteFilePath): Promise<void> {
    const sourceFilePath = this._path.path; // Get the string path of the current file
    const destFilePath = destinationPath.path; // Get the string path of the destination file

    await fs.copyFile(sourceFilePath, destFilePath);
  }

  async verifyExistsAsync(): Promise<void> {
    await this._path.verifyExistsAsync();
  }

  /**
   * Writes UTF-8 text content to the file.
   * This will overwrite the entire file content if it exists.
   */
  async writeText(content: string): Promise<void> {
    // fs.writeFile is expected to perform proper file closing after write.
    await fs.writeFile(this.path.path, content, 'utf-8');
  }

  async appendLine(line: string) {
    await fs.appendFile(this.path.path, line + '\n', 'utf-8');
  }

  async isExecutableAsync(): Promise<boolean> {
    try {
      const stats = await fs.stat(this.path.path);

      // Check if it's a regular file (not a directory)
      if (!stats.isFile()) {
        return false;
      }

      // Use fs.access to check for execute permission
      await fs.access(this.path.path, fs.constants.X_OK);
      return true;
    } catch (error) {
      // If fs.access throws, file is not executable or doesn't exist
      return false;
    }
  }

  static fromPathStr(path: string): AsgardFile {
    return new AsgardFile(new AbsoluteFilePath(path));
  }

  static fromPath(path: AbsoluteFilePath): AsgardFile {
    return new AsgardFile(path);
  }
}
