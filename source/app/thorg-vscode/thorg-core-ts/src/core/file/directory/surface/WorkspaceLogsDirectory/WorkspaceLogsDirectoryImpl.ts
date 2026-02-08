import { Directory } from '../../Directory';
import { DirectoryThorgWorkspaceTmp } from '../../specific';
import { WorkspaceLogsDirectory } from './WorkspaceLogsDirectory';

/** [$WORKSPACE_DIR/.thorg/tmp/logs](thorg://notes/tdmvkl8kc4l9x67wmnb1gde) */
export class WorkspaceLogsDirectoryImpl extends Directory implements WorkspaceLogsDirectory {
  readonly __brand = WorkspaceLogsDirectory.BRAND;

  constructor(parentDir: DirectoryThorgWorkspaceTmp) {
    super(parentDir.resolve('logs'));
  }
}
