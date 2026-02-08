/**
 * Configuration state collected from initial setup wizard, when the user
 * runs Thorg for the first time on a machine.
 *
 * To get closer to the settings that we need this will be further transformed
 * into {@link StartupSetupConfigNoDefaults}.
 */
export interface InitialSetupWizardData {
  /**
   * [machineName](thorg://notes/e2utao7fadssxpunp5tqy7m)
   *
   * @AnchorPoint("anchor_point.V9FTQwxLHVIkmnbWzinTNeRu")
   *  */
  machineName: string;

  /**
   * [Thorg Username](thorg://notes/oymhwzewnffkk0stcymyssy)
   *
   * @AnchorPoint("anchor_point.jBdPbL6yiAneesEEatUzDX79.E")
   * */
  thorgUsername: string;

  shouldDownloadJava: boolean;
}
