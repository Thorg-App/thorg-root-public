import { describe, it, expect } from 'vitest';
import { ThorgCoreConstants } from './ThorgCoreConstants';
import { getTypedKeys } from '@thorg/core-shared';
import { PrePropertyConfigSection } from './config/packageJsonConfigGeneration/schemaTypes';

describe('ThorgCoreConstants.test', () => {
  describe('ThorgCoreConstants.VSCode.ConfigV2', () => {
    it('Make sure that ResolvedKey within PreProperty objects match the SectionKey of the section AND Make sure that ResolvedKey matches the SectionKey+UnresolvedKey.', () => {
      const sectionKeys = getTypedKeys(ThorgCoreConstants.VSCode.ConfigV2.Sections);

      sectionKeys.forEach((sectionKey) => {
        const section: PrePropertyConfigSection = ThorgCoreConstants.VSCode.ConfigV2.Sections[sectionKey];
        const prePropertyKeys = getTypedKeys(section.PreProperties);

        prePropertyKeys.forEach((key) => {
          const preProperty = section.PreProperties[key];

          expect(
            preProperty.ResolvedKey.startsWith('thorg.'),
            "preProperty.ResolvedKey=[${preProperty.ResolvedKey}] does not start with 'thorg.'"
          ).toBe(true);

          expect(
            preProperty.ResolvedKey.startsWith(section.SectionKey),
            `preProperty.ResolvedKey=[${preProperty.ResolvedKey}] does not start with section.SectionKey=[${section.SectionKey}]`
          ).toBe(true);

          expect(
            preProperty.ResolvedKey === section.SectionKey + '.' + preProperty.UnresolvedKey,
            `preProperty.ResolvedKey=[${preProperty.ResolvedKey}] does not equal (section.SectionKey + ".|" + preProperty.UnresolvedKey)=[${section.SectionKey + '.' + preProperty.UnresolvedKey}]`
          ).toBe(true);
        });
      });
    });
  });
});
