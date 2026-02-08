import * as vscode from 'vscode';
import { ThorgCoreConstants } from '@thorg/core';
import { ConfigurationSectionKey } from '@thorg/core-shared';
import { ConfigurationMapping, VSCodeConfigurationReaderBase } from '../config/storeBase';
import { VisitHistoryConfigDataReader, VisitHistoryConfigData } from '@thorg/core';

const VISIT_HISTORY_SECTION = ThorgCoreConstants.VSCode.ConfigV2.Sections.VisitHistory;

/**
 * Implementation of VisitHistoryConfigDataReader using VSCode workspace settings API.
 *
 * Maps to VSCode settings under `thorg.visitHistory.*`
 *
 * #refactor: move under ${THORG_VSCODE_ROOT:?}/src/vscode/config/surface as this class is living by itself here taking up the top level namespace visitHistory
 */
export class VisitHistoryConfigDataReaderVSC
  extends VSCodeConfigurationReaderBase<VisitHistoryConfigData>
  implements VisitHistoryConfigDataReader
{
  protected getConfigurationSectionKey(): ConfigurationSectionKey {
    return VISIT_HISTORY_SECTION.SectionKey;
  }

  protected getConfigurationMapping(): ConfigurationMapping<VisitHistoryConfigData> {
    return {
      minVisitationFocusTimeMillis: {
        configKey: VISIT_HISTORY_SECTION.PreProperties.MinVisitationFocusTimeMillis.UnresolvedKey,
        defaultValue: VISIT_HISTORY_SECTION.PreProperties.MinVisitationFocusTimeMillis.Config.default,
      },
      autoUnfocusTtlSeconds: {
        configKey: VISIT_HISTORY_SECTION.PreProperties.AutoUnfocusTtlSeconds.UnresolvedKey,
        defaultValue: VISIT_HISTORY_SECTION.PreProperties.AutoUnfocusTtlSeconds.Config.default,
      },
    };
  }

  protected getConfigurationTarget(): vscode.ConfigurationTarget {
    return vscode.ConfigurationTarget.Global;
  }
}
