// noinspection ES6PreferShortImport

import { Directory } from '../Directory';
import { AbsoluteFilePath } from '../../path/AbsoluteFilePath';
import { ThorgConfigFile } from '../../file/specific/ThorgConfigFile';
import { WorkspaceConfigJsonFile } from '../../file/specific/WorkspaceConfigJsonFile';

/**
 * [Thorg Directory (.thorg)](thorg://notes/cwa47cpquo4v899advakgt7)/data
 *
 * Files that are meant to be source controlled and long-lived.
 *
 * $WORKSPACE_DIR/.thorg/data
 *  */
export class DirectoryThorgWorkspaceData extends Directory {
  private _workspaceConfigJsonFile?: WorkspaceConfigJsonFile;

  constructor(path: AbsoluteFilePath) {
    super(path);
  }

  configFile(): ThorgConfigFile {
    return new ThorgConfigFile(this.resolve('config.json'));
  }

  /**
   * Returns the workspace_config.json file accessor.
   *
   * The instance is cached to ensure read-then-write workflows preserve unknown fields
   * (including doc fields managed by the Kotlin server).
   *
   * [$THORG_WORKSPACE/.thorg/data/workspace_config.json](thorg://notes/owzao3g9z470tvkvcr2aj02)
   */
  workspaceConfigJsonFile(): WorkspaceConfigJsonFile {
    if (!this._workspaceConfigJsonFile) {
      this._workspaceConfigJsonFile = new WorkspaceConfigJsonFile(this.resolve('workspace_config.json'));
    }
    return this._workspaceConfigJsonFile;
  }
}
