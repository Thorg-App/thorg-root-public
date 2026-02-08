import { ThorgCoreConstants, VisualPreferencesConfigDataReader } from '@thorg/core';
import { ConfigurationMapping, VSCodeConfigurationReaderBase } from '../../../config/storeBase';
import { ConfigurationSectionKey } from '@thorg/core-shared';
import vscode from 'vscode';
import { VisualPreferencesConfigData } from '@thorg/core';

const WORKSPACE_SECTION = ThorgCoreConstants.VSCode.ConfigV2.Sections.VisualPreferences;

export class VisualPreferencesConfigDataReaderVSC
  extends VSCodeConfigurationReaderBase<VisualPreferencesConfigData>
  implements VisualPreferencesConfigDataReader
{
  protected getConfigurationSectionKey(): ConfigurationSectionKey {
    return WORKSPACE_SECTION.SectionKey;
  }

  protected getConfigurationMapping(): ConfigurationMapping<VisualPreferencesConfigData> {
    return {
      vscQuickPickMaxLabelLength: {
        configKey: WORKSPACE_SECTION.PreProperties.VscQuickPickMaxLabelLength.UnresolvedKey,
        defaultValue: WORKSPACE_SECTION.PreProperties.VscQuickPickMaxLabelLength.Config.default,
      },
    };
  }

  protected getConfigurationTarget(): vscode.ConfigurationTarget {
    return vscode.ConfigurationTarget.Global;
  }
}
