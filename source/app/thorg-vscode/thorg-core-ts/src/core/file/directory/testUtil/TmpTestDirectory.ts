import { Directory } from '../Directory';
import { AbsoluteFilePath } from '../../path';

export class TmpTestDirectory extends Directory {
  constructor(path: AbsoluteFilePath) {
    super(path);
  }
}
