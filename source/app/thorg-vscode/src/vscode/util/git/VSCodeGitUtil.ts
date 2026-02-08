import { GetModifiedFilesResult } from './data';

/** Interface to wrap VSCode Git utility. */
export interface VSCodeGitUtil {
  /**
   * Gets a list of modified files.
   *
   * The implementation is based off of [git.closeAllUnmodifiedEditors] command. */
  getModifiedFiles(): Promise<GetModifiedFilesResult>;
}
