import {
  ConfigurationSectionKey,
  FullyResolvedConfigurationKey,
  KeyInConfigurationSection,
} from '@thorg/core-shared';

export class SectionKeyMaker {
  constructor(private readonly sectionKey: ConfigurationSectionKey) {}

  makeKey(keyInSection: KeyInConfigurationSection): FullyResolvedConfigurationKey {
    return `${this.sectionKey}.${keyInSection}` as FullyResolvedConfigurationKey;
  }
}
