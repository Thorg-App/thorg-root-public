import { ThorgServerStarterOptions } from './ThorgServerStarterOptions';
import fs from 'fs/promises';
import { ThorgServerStarterError } from './ThorgServerStarterError';
import { ThorgServerStarterErrorMessages } from './ThorgServerStarterErrorMessages';
import { Val, ValType } from '@thorg/core-shared';

/** Class to hold methods in regards to verification to slim down the code from ThorgServerStarter */
export class ThorgServerStarterVerifier {
  async verifyWorkspacePathExists(options: ThorgServerStarterOptions) {
    try {
      const workspaceStat = await fs.stat(options.thorgBackendConfig.startup.workspacePath);

      if (!workspaceStat.isDirectory()) {
        // noinspection ExceptionCaughtLocallyJS
        throw new ThorgServerStarterError({
          message: ThorgServerStarterErrorMessages.WORKSPACE_PATH_NOT_DIRECTORY,
          values: [new Val(options.thorgBackendConfig.startup.workspacePath, ValType.PATH_STR, 'workspacePath')],
        });
      }
    } catch (err: unknown) {
      throw new ThorgServerStarterError({
        message: ThorgServerStarterErrorMessages.WORKSPACE_PATH_ACCESS_FAILED,
        cause: err instanceof Error ? err : new Error(String(err)),
        values: [new Val(options.thorgBackendConfig.startup.workspacePath, ValType.PATH_STR, 'workspacePath')],
      });
    }
  }

  async verifyJarFileExists(options: ThorgServerStarterOptions) {
    try {
      const jarStat = await fs.stat(options.jarPath.path);

      if (!jarStat.isFile()) {
        // noinspection ExceptionCaughtLocallyJS
        throw new ThorgServerStarterError({
          message: ThorgServerStarterErrorMessages.JAR_EXISTS_BUT_IS_NOT_A_FILE,
          values: [new Val(options.jarPath, ValType.PATH_STR, 'jarPath')],
        });
      }
    } catch (err: unknown) {
      throw new ThorgServerStarterError({
        message: ThorgServerStarterErrorMessages.JAR_ACCESS_FAILED,
        cause: err instanceof Error ? err : new Error(String(err)),
        values: [new Val(options.jarPath, ValType.PATH_STR, 'jarPath')],
      });
    }
  }

  verifyWorkspacePathIsPresent(options: ThorgServerStarterOptions) {
    if (!options.thorgBackendConfig.startup.workspacePath) {
      throw new ThorgServerStarterError({
        message: ThorgServerStarterErrorMessages.MISSING_WORKSPACE_PATH,
        values: [new Val(options, ValType.OBJ_USER_SPECIFIC, 'optionsSnapshot')],
      });
    }
  }

  verifyJarPathIsPresent(options: ThorgServerStarterOptions) {
    if (!options.jarPath) {
      throw new ThorgServerStarterError({
        message: ThorgServerStarterErrorMessages.MISSING_JAR_PATH,
        values: [new Val(options, ValType.OBJ_USER_SPECIFIC, 'optionsSnapshot')],
      });
    }
  }
}
