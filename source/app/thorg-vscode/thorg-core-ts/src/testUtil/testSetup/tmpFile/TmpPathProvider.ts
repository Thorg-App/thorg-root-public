import { TmpTestDirectory } from '../../../core/file/directory/testUtil/TmpTestDirectory';
import { AbsoluteFilePath } from '../../../core';

export class TmpPathProvider {
  constructor(private readonly tmpTestDirectory: TmpTestDirectory) {}

  public getBrandNewTmpDirPath(): AbsoluteFilePath {
    return this.tmpTestDirectory.resolve(`tmpDir-${Date.now()}-${Math.random()}`);
  }
}
