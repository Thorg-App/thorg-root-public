// noinspection ES6PreferShortImport
import { AbsoluteFilePath } from '../../core/file/path/AbsoluteFilePath';
import { verifySimple } from '@thorg/core-shared';
import { Directory } from '../../core';
import { PathFinder } from '../../core/file/path/PathFinder';
import { DevConstants } from '../DevConstants';

/** Helper to get parent directory, failing if already at root. */
function parentOrFail(dir: Directory): Directory {
  const parent = dir.parent();

  if (parent === null) {
    throw new Error(`Cannot get parent of root directory: ${dir.path.path}`);
  }

  return parent;
}

/** Class with responsibilities for helping to find paths for tests.
 *
 *  ### Why are we not using env variables?
 *  Why are we finding paths by relativity and not using environment variables?
 *  This is to make it easier to run tests through [npm] scripts without having to
 *  source our bash environment. Which is most useful when running under coding agents
 *  such as Cursor.
 *  */
export class TestPathFinder implements PathFinder {
  /** Path to thorgServer.jar that has been copied to the VSC directory.
   *
   *  See [CopyUberServerJarToVscDirMain](thorg://notes/d4zlpfjpvm3kof80w26ms6n) script
   *  for copying to this directory. */
  thorgServerJarPath(): AbsoluteFilePath {
    return this.thorgVSCodeDir().resolve('server').resolve('thorgServer.jar');
  }

  eulaVersionFilePath(): AbsoluteFilePath {
    return this.thorgVSCodeDir().resolve('data').resolve('eula').resolve('eula.version');
  }

  eulaMarkdownFilePath(): AbsoluteFilePath {
    return this.thorgVSCodeDir().resolve('EULA.md');
  }

  async nonGitWorktreeThorgRoot(): Promise<Directory> {
    // Two cases:
    // 1) we are working directly in original THORG_ROOT
    //    - Example: /usr/local/workplace/thorg-root/source/app/thorg-vscode
    // 2) we are on a git worktree
    //    - /usr/local/workplace/thorg-root/source/app/thorg-vscode/.worktree/branch-name/source/app/thorg-vscode
    //
    // ### Reference Doc:
    // [Git Worktree Usage in thorg-vscode](thorg://notes/t77tyy6s3y74h90l2c4p55n)
    let thorgRoot: Directory;
    const vscDir = this.thorgVSCodeDir();
    if (vscDir.path.toString().includes(DevConstants.GIT_WORKTREE_DIR_NAME)) {
      // Navigate up 8 levels from worktree path
      thorgRoot = parentOrFail(
        parentOrFail(
          parentOrFail(
            parentOrFail(parentOrFail(parentOrFail(parentOrFail(parentOrFail(vscDir)))))
          )
        )
      );
    } else {
      // Navigate up 3 levels: thorg-vscode -> app -> source -> thorg-root
      thorgRoot = parentOrFail(parentOrFail(parentOrFail(vscDir)));
    }

    // Check for the presence of thorg_root_marker file
    const markerFile = thorgRoot.resolve('thorg_root_marker');
    verifySimple(
      await markerFile.existsAsync(),
      `Thorg root marker file not found. Expected at: ${markerFile.path}`
    );

    return thorgRoot;
  }

  /**
   * @AnchorPoint("anchor_point.IPhsdFr5ZSImVKD8zvOWkiIS") */
  async thorgDevCliJarPathOriginal(): Promise<AbsoluteFilePath> {
    // thorg-root/source/libraries/kotlin-mp/kotlin-jvm/thorgDevCli/build/libs/thorgDevCli-1.0.0-uberJar.jar
    const thorgRoot = await this.nonGitWorktreeThorgRoot();
    return thorgRoot
      .resolve('source')
      .resolve('libraries')
      .resolve('kotlin-mp')
      .resolve('kotlin-jvm')
      .resolve('thorgDevCli')
      .resolve('build')
      .resolve('libs')
      .resolve('thorgDevCli-1.0.0-uberJar.jar');
  }

  async thorgDevCliJarPathCached(): Promise<AbsoluteFilePath> {
    return (await this.thorgVSCodeDir().resolveDirectory('.dev_out').mkdirs()).resolve('thorgDevCli-uberJar.jar');
  }

  private thorgVSCodeDir(): Directory {
    const workingDir = process.cwd();

    verifySimple(workingDir !== undefined, 'Working directory must be defined');
    verifySimple(
      workingDir.endsWith('thorg-vscode'),
      `Working directory must end with 'thorg-vscode' when working with VSC plugin workingDir=[${workingDir}]`
    );

    return new Directory(workingDir);
  }
}
