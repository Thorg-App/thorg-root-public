import { IDirectory } from '../../Directory';
import { DirectoryServerTmp } from '../DirectoryServerTmp';
import { WorkspaceLogsDirectory } from '../../surface/WorkspaceLogsDirectory/WorkspaceLogsDirectory';

/**
 * [$WORKSPACE_DIR/.thorg/tmp](thorg://notes/bd8lpwe6w6pv4c0trzcawds)
 *
 *  @AnchorPoint("anchor_point.bFEdaUHY7zXLLUY8bWlql0pG.E")*/
export interface DirectoryThorgWorkspaceTmp extends IDirectory {
  readonly __brand: typeof DirectoryThorgWorkspaceTmp.BRAND;
  // TODO: RENAME this field!!
  readonly tmpDir: DirectoryServerTmp;

  readonly logs: WorkspaceLogsDirectory;
}

export namespace DirectoryThorgWorkspaceTmp {
  export const BRAND = 'DirectoryThorgWorkspaceTmp' as const;
}
