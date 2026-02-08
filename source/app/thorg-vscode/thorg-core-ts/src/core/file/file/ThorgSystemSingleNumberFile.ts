// noinspection ES6PreferShortImport
import { AbsoluteFilePath } from '../path/AbsoluteFilePath';
import { AsgardFile } from './AsgardFile';
import { FileError } from '../exception/FileError';
import { Val, ValType } from '@thorg/core-shared';

export enum SingleValueFileDescription {
  SERVER_PID = 'server PID file',
  SERVER_PORT = 'server PORT file',
}

/**
 * Text File that holds a single value.
 *
 * It's is specifically thorg system file as it will log the contents of the file with
 * ValType.THORG_SYSTEM_FILE_CONTENT level of sensitivity.
 * */
export class ThorgSystemSingleNumberFile {
  private readonly file: AsgardFile;
  private readonly description: SingleValueFileDescription;

  constructor(path: AbsoluteFilePath, description: SingleValueFileDescription) {
    this.description = description;
    this.file = new AsgardFile(path);
  }

  public get path(): AbsoluteFilePath {
    return this.file.path;
  }

  async existsAsync(): Promise<boolean> {
    return await this.file.existsAsync();
  }


  async getValue(): Promise<number> {
    await this.file.verifyExistsAsync(); // Throws an error if the file does not exist

    const fileContentString = await this.file.readText();
    const trimmedString = fileContentString.trim();

    // Check if the string is empty after trimming (e.g., file was empty or contained only whitespace)
    // Number("") would result in 0, which might be a misleading value if the file is meant to explicitly hold a number.
    if (trimmedString === '') {
      throw new FileError({
        message: `File contents are empty or consists only of whitespace. Expected a single number."`,
        values: [
          this.file.path.toVal(this.description),
          new Val(fileContentString, ValType.THORG_SYSTEM_FILE_CONTENT),
        ],
      });
    }

    // Convert the trimmed string to a number.
    // Number() is generally stricter than parseFloat() for full string conversion
    // (e.g., Number("123foo") is NaN, while parseFloat("123foo") is 123).
    const numericValue = Number(trimmedString);

    // Check if the conversion resulted in NaN (Not a Number).
    // This catches cases like "abc" or other non-numeric strings.
    if (isNaN(numericValue)) {
      throw new FileError({
        message: `File content is not a valid number."`,
        values: [
          this.file.path.toVal(this.description),
          new Val(fileContentString, ValType.THORG_SYSTEM_FILE_CONTENT),
        ],
      });
    }

    return numericValue;
  }

  delete() {
    return this.file.delete()
  }

  toVal(): Val{
    // This is a file, and it is in fact user specific since
    // it will have workspace path in it.
    return new Val(this.file, ValType.FILE)
  }
}
