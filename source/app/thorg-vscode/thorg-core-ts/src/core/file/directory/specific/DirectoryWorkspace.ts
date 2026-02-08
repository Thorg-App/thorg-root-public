import { Directory } from '../Directory';
import { AbsoluteFilePath } from '../../path/AbsoluteFilePath';
import { DirectoryThorgDirInWorkspace } from './DirectoryThorgDirInWorkspace';

/**
 * Represents directory of [Workspace](thorg://notes/37fx82rdmgup4t2m3bdz145) */
export class DirectoryWorkspace extends Directory {
  constructor(path: AbsoluteFilePath) {
    super(path);
  }

  public get thorgDir(): DirectoryThorgDirInWorkspace {
    return new DirectoryThorgDirInWorkspace(this.resolve('.thorg'));
  }
}
