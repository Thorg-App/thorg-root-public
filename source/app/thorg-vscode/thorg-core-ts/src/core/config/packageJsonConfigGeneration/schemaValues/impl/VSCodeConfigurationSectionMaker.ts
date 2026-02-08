import { FullyResolvedConfigurationKey, getTypedKeys } from '@thorg/core-shared';
import {
  PrePropertyConfigSection,
  VSCodeConfigurationPreProperty,
  VSCodeConfigurationProperty,
} from '../../schemaTypes';
import { DescriptionUtilV2 } from './DescriptionUtil';

export class VSCodeConfigurationSectionMaker {
  makeSection(sectionPreProp: PrePropertyConfigSection) {
    const preProperties = sectionPreProp.PreProperties;

    // Functional approach using map and Object.fromEntries
    const resultPropertiesMap: Record<FullyResolvedConfigurationKey, VSCodeConfigurationProperty> =
      Object.fromEntries(
        getTypedKeys(preProperties).map((key) => {
          const element = preProperties[key];

          return [element.ResolvedKey, this.formatToPropertyConfig(element.Config)];
        })
      );

    return {
      title: sectionPreProp.Title,
      properties: resultPropertiesMap,
    };
  }

  private formatToPropertyConfig(preConfig: VSCodeConfigurationPreProperty): VSCodeConfigurationProperty {
    // Destructure to exclude the field you don't want
    const { descriptionCoreShard, doesRequireRestart, docNoteId, ...restOfFields } = preConfig;

    return {
      ...restOfFields,
      markdownDescription: this.formatDescription(preConfig),
    } satisfies VSCodeConfigurationProperty;
  }

  private formatDescription(preConfig: VSCodeConfigurationPreProperty): string {
    return DescriptionUtilV2.formatDescription({
      content: preConfig.descriptionCoreShard,
      doesRequireRestart: preConfig.doesRequireRestart,
      docNoteIdV2: preConfig.docNoteId,
      scope: preConfig.scope,
      defaultValue: preConfig.default,
    });
  }
}
