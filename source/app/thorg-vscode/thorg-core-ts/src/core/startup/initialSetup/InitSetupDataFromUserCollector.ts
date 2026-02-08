import { InitialSetupWizardData, StartupSetupConfigNoDefaults } from './InitialSetupFlowRunner';

export interface InitSetupDataFromUserCollector {
  /**
   * @returns Promise that resolves to the complete {@link InitialSetupWizardData}
   *          object if successful, undefined if cancelled
   *  */
  getThorgInitialSetupDataFromUser(
    preExistingSettings: StartupSetupConfigNoDefaults
  ): Promise<InitialSetupWizardData | undefined>;
}
