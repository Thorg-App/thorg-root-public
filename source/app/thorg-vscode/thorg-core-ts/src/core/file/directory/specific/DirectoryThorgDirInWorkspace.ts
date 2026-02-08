import { Directory } from '../Directory';
import { AbsoluteFilePath } from '../../path/AbsoluteFilePath';
import { DirectoryThorgWorkspaceData } from './DirectoryThorgWorkspaceData';
import { DirectoryThorgWorkspaceTmpImpl } from './DirectoryThorgWorkspaceTmp/DirectoryThorgWorkspaceTmpImpl';
import { DirectoryThorgWorkspaceTmp } from './DirectoryThorgWorkspaceTmp/DirectoryThorgWorkspaceTmp';

/**
 * [Thorg Directory (.thorg)](thorg://notes/cwa47cpquo4v899advakgt7)
 *
 * This is the directory that will contain thorg specific files.
 *
 * And will live under $WORKSPACE_DIR/.thorg
 *
 * This directory will contain two types of files:
 * 1) those that are envisioned to be source-controlled and long-lived like visitation history and
 * 2) ephemeral files like lucene search index, and logs.
 * */
export class DirectoryThorgDirInWorkspace extends Directory {
  constructor(path: AbsoluteFilePath) {
    super(path);
  }

  public get dataDir(): DirectoryThorgWorkspaceData {
    return new DirectoryThorgWorkspaceData(this.resolve('data'));
  }

  public get tmpDir(): DirectoryThorgWorkspaceTmp {
    return new DirectoryThorgWorkspaceTmpImpl(this.resolve('tmp'));
  }
}
