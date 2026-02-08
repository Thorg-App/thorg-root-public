import { StartupSetupConfigNoDefaults } from '../ThorgInitialSetupData';
import { verifyAllKeysHavePresentValuesInObject } from '@thorg/core-shared';

export class InitialSetupFlowResult {
  private constructor(
    public readonly isReadyForStartup: boolean,
    public readonly initialSetupData?: StartupSetupConfigNoDefaults
  ) {}

  public static userCancelled(): InitialSetupFlowResult {
    return new InitialSetupFlowResult(false);
  }

  /** If you run into issues in this method take a look at {@link InitSetupPersistableFilteringValidator}
   * to see if your data got filtered out. */
  public static ready(initialSetupData: StartupSetupConfigNoDefaults): InitialSetupFlowResult {
    verifyAllKeysHavePresentValuesInObject(initialSetupData);

    return new InitialSetupFlowResult(true, {
      machineName: initialSetupData.machineName,
      thorgUsername: initialSetupData.thorgUsername,
      javaExecutablePath: initialSetupData.javaExecutablePath,
    });
  }
}
