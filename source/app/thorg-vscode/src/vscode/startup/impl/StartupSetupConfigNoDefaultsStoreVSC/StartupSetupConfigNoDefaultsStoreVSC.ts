import * as vscode from 'vscode';
import {
  ThorgCoreConstants,
  StartupSetupConfigNoDefaults,
  StartupSetupConfigNoDefaultsStore,
} from '@thorg/core';
import { ConfigurationSectionKey } from '@thorg/core-shared';
import { VSCodeConfigurationStoreBase, ConfigurationMapping, ConfigurationField } from '../../../config/storeBase';

const STARTUP_SECTION_V2 = ThorgCoreConstants.VSCode.ConfigV2.Sections.StartupSetup;

/**
 * Implementation of StartupSetupConfigNoDefaultsStore using VSCode workspace settings API.
 *
 * Maps to VSCode settings under `thorg.globalStartupSetup.*`
 *
 * Extends the generic VSCodeConfigurationStoreBase to provide type-safe
 * configuration management with minimal boilerplate code.
 */
export class StartupSetupConfigNoDefaultsStoreVSC
  extends VSCodeConfigurationStoreBase<StartupSetupConfigNoDefaults>
  implements StartupSetupConfigNoDefaultsStore
{
  protected getConfigurationSectionKey(): ConfigurationSectionKey {
    return STARTUP_SECTION_V2.SectionKey;
  }

  protected getConfigurationMapping(): ConfigurationMapping<StartupSetupConfigNoDefaults> {
    return {
      machineName: ConfigurationField.from(STARTUP_SECTION_V2.PreProperties.MachineName),
      thorgUsername: ConfigurationField.from(STARTUP_SECTION_V2.PreProperties.ThorgUsername),
      javaExecutablePath: ConfigurationField.from(STARTUP_SECTION_V2.PreProperties.JavaExecutablePath),
    };
  }

  protected getConfigurationTarget(): vscode.ConfigurationTarget {
    return vscode.ConfigurationTarget.Global;
  }
}
