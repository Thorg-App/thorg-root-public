import { MaxHeapMemoryInMB } from '../../../../../../configuration';
import { JavaExecutablePathSimple, MachineNameSimple, ThorgUsernameSimple } from '@thorg/core-shared';

/**
 * There are two ways that this will be modified by:
 * - On startup from {@link InitialSetupFlowRunner}
 * - From configuration: {@link ThorgCoreConstants.VSCode.ConfigV2}
 *
 * These values MUST be entered or at least approved by user upon start up.
 * For values where we want to rely on defaults user {@link StartupSetupConfigWithDefaults}
 *
 * Related: [Vsc Will Auto Fill the Default on Read](thorg://notes/o3okobrqmpztd0k6bphjbx6)
 * */
export interface StartupSetupConfigNoDefaults {
  /** [machineName](thorg://notes/e2utao7fadssxpunp5tqy7m) */
  machineName: MachineNameSimple;

  /** [Thorg Username](thorg://notes/oymhwzewnffkk0stcymyssy) */
  thorgUsername: ThorgUsernameSimple;

  /** [javaExecutablePath](thorg://notes/qpv82ki9dujubuqmr35xv49) */
  javaExecutablePath: JavaExecutablePathSimple;
}

/**
 * This is split out from {@link StartupSetupConfigNoDefaults} as these values can
 * have reasonable defaults, and we want to AVOID inadvertently writing DEFAULT
 * values that we were given by VSC back into user configuration as user provided
 * values. Hence, we keep these separate from {@linkStartupSetupConfigNoDefaults}
 * which do NOT have default values that we would use without user approving of them.
 *
 * Related: [Vsc Will Auto Fill the Default on Read](thorg://notes/o3okobrqmpztd0k6bphjbx6)
 * */
export interface StartupSetupConfigWithDefaults {
  maxHeapMemoryInMB: MaxHeapMemoryInMB;
}
