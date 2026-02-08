import { AbsoluteFilePath } from '../../path';
import { Directory } from '../Directory';
import { DirectoryServerInstance } from './DirectoryServerInstance';

export class DirectoryServerTmp extends Directory {
  constructor(path: AbsoluteFilePath) {
    super(path);
  }

  public get instance(): DirectoryServerInstance {
    return new DirectoryServerInstance(this.resolve('instance'));
  }
}
