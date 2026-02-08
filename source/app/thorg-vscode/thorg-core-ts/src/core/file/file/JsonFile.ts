// noinspection ES6PreferShortImport

import { AsgardFile } from './AsgardFile';
import { FileError } from '../exception/FileError';
import { ThorgBaseError, Val, ValType } from '@thorg/core-shared';
import { AbsoluteFilePath } from '../path/AbsoluteFilePath';

export class JsonFile extends AsgardFile {
  constructor(path: AbsoluteFilePath) {
    super(path);
  }

  public async readJson<T>(): Promise<T> {
    const content = await this.readText();

    try {
      return JSON.parse(content) as T;
    } catch (error: any) {
      throw new FileError({
        message: `Failed to parse JSON from file.`,
        filePath: this.path,
        cause: error,
      });
    }
  }

  public async writeJson<T>(data: T, indent?: number | string): Promise<void> {
    const jsonContent = await this.toJson(data);

    await this.writeText(jsonContent);
  }

  private async toJson<T>(data: T) {
    try {
      return JSON.stringify(data, null, 2);
    } catch (err: any) {
      throw new ThorgBaseError({
        message: `Failed to stringify data to JSON.`,
        values: [new Val(data, ValType.DATA_TO_STRINGIFY_TO_JSON)],
      });
    }
  }
}
