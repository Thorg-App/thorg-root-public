import { AbsoluteFilePath } from '../../../path';
import { DirectoryServerTmp } from '../DirectoryServerTmp';
import { Directory } from '../../Directory';
import { DirectoryThorgWorkspaceTmp } from './DirectoryThorgWorkspaceTmp';
import { WorkspaceLogsDirectory } from '../../surface/WorkspaceLogsDirectory/WorkspaceLogsDirectory';
import { WorkspaceLogsDirectoryImpl } from '../../surface/WorkspaceLogsDirectory/WorkspaceLogsDirectoryImpl';

/**
 * [$WORKSPACE_DIR/.thorg/tmp](thorg://notes/bd8lpwe6w6pv4c0trzcawds)
 * */
export class DirectoryThorgWorkspaceTmpImpl extends Directory implements DirectoryThorgWorkspaceTmp {
  readonly __brand = DirectoryThorgWorkspaceTmp.BRAND;

  constructor(path: AbsoluteFilePath) {
    super(path);
  }

  public get tmpDir(): DirectoryServerTmp {
    return new DirectoryServerTmp(this.resolve('server'));
  }

  public get logs(): WorkspaceLogsDirectory {
    return new WorkspaceLogsDirectoryImpl(this);
  }
}
