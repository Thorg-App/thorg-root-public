import { ServerRuntimeProvider, UserSetServerRuntimeInfo } from '../ServerRuntimeProvider';
import { StartupSetupConfigNoDefaults, StartupSetupConfigWithDefaults } from '../../initialSetup';
import { JavaExecutablePath } from '../../data/JavaExecutablePath';

/**
 * Implementation of ServerRuntimeProvider that sources configuration from ConfigManager
 * and Java path from JavaFindResult.
 */
export class ConfigBasedServerRuntimeProvider implements ServerRuntimeProvider {
  constructor(
    private readonly startupSetupConfigNoDefaults: StartupSetupConfigNoDefaults,
    private readonly startupSetupConfigWithDefaults: StartupSetupConfigWithDefaults
  ) {}

  async getRuntimeInfo(): Promise<UserSetServerRuntimeInfo> {
    return {
      javaExecutablePath: JavaExecutablePath.fromSimple(this.startupSetupConfigNoDefaults.javaExecutablePath),
      maxHeapMemoryMB: this.startupSetupConfigWithDefaults.maxHeapMemoryInMB,
    } satisfies UserSetServerRuntimeInfo;
  }
}
