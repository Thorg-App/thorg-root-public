import * as vscode from 'vscode';
import { ThorgCoreConstants, AdvancedConfigDataReader, AdvancedConfigData } from '@thorg/core';
import { ConfigurationSectionKey } from '@thorg/core-shared';
import { ConfigurationMapping, VSCodeConfigurationReaderBase } from './storeBase';

const ADVANCED_CONFIG_SECTION = ThorgCoreConstants.VSCode.ConfigV2.Sections.AdvancedConfig;

/**
 * Implementation of AdvancedConfigDataReader using VSCode workspace settings API.
 *
 * Maps to VSCode settings under `thorg.advancedConfig.*`
 */
export class AdvancedConfigDataReaderVSC
  extends VSCodeConfigurationReaderBase<AdvancedConfigData>
  implements AdvancedConfigDataReader
{
  protected getConfigurationSectionKey(): ConfigurationSectionKey {
    return ADVANCED_CONFIG_SECTION.SectionKey;
  }

  protected getConfigurationMapping(): ConfigurationMapping<AdvancedConfigData> {
    return {
      logLevel: {
        configKey: ADVANCED_CONFIG_SECTION.PreProperties.LogLevel.UnresolvedKey,
        defaultValue: ADVANCED_CONFIG_SECTION.PreProperties.LogLevel.Config.default,
      },
    };
  }

  protected getConfigurationTarget(): vscode.ConfigurationTarget {
    return vscode.ConfigurationTarget.Global;
  }
}
