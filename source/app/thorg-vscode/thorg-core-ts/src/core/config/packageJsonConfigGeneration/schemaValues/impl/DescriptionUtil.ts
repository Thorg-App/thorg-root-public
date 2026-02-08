import { DescriptionCoreShard, DocNoteIds, DocNoteIdV2, DocNoteIdV2Util } from '@thorg/core-shared';
import { ConfigDefaultValue, VSCodeConfigurationScope } from '../../schemaTypes/VSCodeConfigurationDefinition';

export class DescriptionUtilV2 {
  static formatDescription(input: {
    content: DescriptionCoreShard;
    doesRequireRestart: boolean;
    docNoteIdV2?: DocNoteIdV2;
    scope: VSCodeConfigurationScope;
    defaultValue: ConfigDefaultValue;
  }) {
    if (input.content.length < 15) {
      throw Error(`Description=[${input.content}] is too short, presuming there is a mistype.`);
    }

    const stringArr = [
      input.content,
      this.formatDefaultValueString(input),
      this.formatSeeMoreDocNoteString(input),
      this.formatScopeInfoString(input),
      this.formatRequiresRestartString(input),
    ];

    return stringArr.filter((str) => str.length > 0).join(' ');
  }

  private static formatScopeInfoString(input: {
    content: string;
    doesRequireRestart: boolean;
    docNoteIdV2?: DocNoteIdV2;
    scope: VSCodeConfigurationScope;
    defaultValue: ConfigDefaultValue;
  }) {
    return DescriptionUtilV2.getScopeInfo(input.scope);
  }

  private static formatRequiresRestartString(input: {
    content: string;
    doesRequireRestart: boolean;
    docNoteIdV2?: DocNoteIdV2;
    scope: VSCodeConfigurationScope;
    defaultValue: ConfigDefaultValue;
  }) {
    let requireRestartString = '';
    if (input.doesRequireRestart) {
      requireRestartString = `For change to take effect **requires** Thorg [restart](https://notes.thorg.app/notes/${DocNoteIds.ConfigRequiresThorgRestart.noteId}).`;
    } else {
      requireRestartString = 'Does NOT require Thorg Restart.';
    }
    return requireRestartString;
  }

  private static formatSeeMoreDocNoteString(input: {
    content: string;
    doesRequireRestart: boolean;
    docNoteIdV2?: DocNoteIdV2;
    scope: VSCodeConfigurationScope;
    defaultValue: ConfigDefaultValue;
  }) {
    let docNoteString = '';
    if (input.docNoteIdV2) {
      docNoteString = `See more info at ${DocNoteIdV2Util.formatAsMarkdownLink(input.docNoteIdV2)}.`;
    }
    return docNoteString;
  }

  private static formatDefaultValueString(input: {
    content: string;
    doesRequireRestart: boolean;
    docNoteIdV2?: DocNoteIdV2;
    scope: VSCodeConfigurationScope;
    defaultValue: ConfigDefaultValue;
  }) {
    let defaultValueString = '';
    if (input.defaultValue) {
      defaultValueString = `Default value is ${input.defaultValue}.`;
    }
    return defaultValueString;
  }

  private static getScopeInfo(scope: VSCodeConfigurationScope) {
    // Documentation Look for 'scope' at
    // https://code.visualstudio.com/api/references/contribution-points#contributes.configuration
    switch (scope) {
      case 'application':
        return 'This is user level setting and IS synced across machines.';
      case 'machine':
        return 'This setting is specific to this machine and is NOT synced.';
      case 'resource':
        return "This setting has 'resource' scope, you can set it in your User level settings or it can be overridden in your workspace settings.";
      default:
        throw new Error(
          `Not implemented for ${scope} we aren't expecting its usage for now for Thorg in our configuration.`
        );
    }
  }
}
