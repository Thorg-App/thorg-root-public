import { ThorgConfigProvider } from '../ThorgConfigProvider';
import { ThorgBackendConfig } from '../../ThorgBackendConfig';
import { VisitHistoryConfigData } from '../../../visitHistory';
import { StartupSetupConfigNoDefaults } from '../../../startup';
import { AdvancedConfigData } from '../../AdvancedConfig';

export class ThorgConfigProviderImpl implements ThorgConfigProvider {
  constructor(
    private readonly workspace: string,
    private readonly startupSetupConfigNoDefaults: StartupSetupConfigNoDefaults,
    private readonly visitHistoryConfigData: VisitHistoryConfigData,
    private readonly advancedConfigData: AdvancedConfigData
  ) {}

  getThorgBackendConfigNow(): ThorgBackendConfig {
    return {
      startup: {
        workspacePath: this.workspace,
        thorgUsername: this.startupSetupConfigNoDefaults.thorgUsername,
        machineName: this.startupSetupConfigNoDefaults.machineName,
      },
      visit: {
        minVisitationTimeMillis: this.visitHistoryConfigData.minVisitationFocusTimeMillis,
        autoUnfocusTtlMillis: this.visitHistoryConfigData.autoUnfocusTtlSeconds * 1000,
      },
      advancedConfig: {
        logLevel: this.advancedConfigData.logLevel,
      },
    };
  }
}
