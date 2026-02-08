import { JsonFile } from '../JsonFile';
import { AbsoluteFilePath } from '../../path';

/**
 * Represents $WORKSPACE/.thorg/data/config.json
 * */
export class ThorgConfigFile extends JsonFile {
  constructor(path: AbsoluteFilePath) {
    super(path);
  }
}
