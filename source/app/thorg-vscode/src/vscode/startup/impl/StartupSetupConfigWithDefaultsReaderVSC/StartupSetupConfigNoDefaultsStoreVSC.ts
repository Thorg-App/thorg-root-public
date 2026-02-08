import * as vscode from 'vscode';
import {
  ThorgCoreConstants,
  StartupSetupConfigWithDefaults,
  StartupSetupConfigWithDefaultsReader,
} from '@thorg/core';
import { ConfigurationSectionKey } from '@thorg/core-shared';
import {
  ConfigurationMapping,
  ConfigurationField,
  VSCodeConfigurationReaderBase,
} from '../../../config/storeBase';

const STARTUP_SECTION_V2 = ThorgCoreConstants.VSCode.ConfigV2.Sections.StartupSetup;

export class StartupSetupConfigWithDefaultsReaderVSC
  extends VSCodeConfigurationReaderBase<StartupSetupConfigWithDefaults>
  implements StartupSetupConfigWithDefaultsReader
{
  protected getConfigurationSectionKey(): ConfigurationSectionKey {
    return STARTUP_SECTION_V2.SectionKey;
  }

  protected getConfigurationMapping(): ConfigurationMapping<StartupSetupConfigWithDefaults> {
    return {
      maxHeapMemoryInMB: ConfigurationField.from(STARTUP_SECTION_V2.PreProperties.ServerMaxHeapSpaceMB),
    };
  }

  protected getConfigurationTarget(): vscode.ConfigurationTarget {
    return vscode.ConfigurationTarget.Global;
  }
}
