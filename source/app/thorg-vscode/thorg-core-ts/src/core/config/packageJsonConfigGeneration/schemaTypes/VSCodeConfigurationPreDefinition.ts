import {
  ConfigurationSectionKey,
  ConfigurationSectionTitle,
  DescriptionCoreShard,
  DocNoteIdV2,
  FullyResolvedConfigurationKey,
  KeyInConfigurationSection,
} from '@thorg/core-shared';
import {
  ConfigDefaultValue,
  VSCodeConfigurationProperty,
  VSCodeConfigurationScope,
  VSCodeConfigurationType,
} from './VSCodeConfigurationDefinition';

/** Pre {@link VSCodeConfigurationProperty} */
export interface VSCodeConfigurationPreProperty {
  readonly type: VSCodeConfigurationType;
  readonly default: ConfigDefaultValue;
  readonly scope: VSCodeConfigurationScope;
  readonly pattern?: string;
  readonly minLength?: number;
  readonly maxLength?: number;
  readonly minimum?: number;
  readonly maximum?: number;
  readonly items?: VSCodeConfigurationProperty;
  readonly properties?: Record<string, VSCodeConfigurationProperty>;
  readonly enum?: readonly unknown[];
  readonly enumDescriptions?: readonly string[];

  // TODO: ?!? we have markdown description, try to use that when formulating the final message.
  readonly markdownDescription?: string;
  readonly deprecationMessage?: string;
  readonly markdownDeprecationMessage?: string;

  /** This isn't ready description but a key input into the description.
   *
   *  This will get added onto from the other metadata we know about this configuration value,
   *  to make it more useful for the user. */
  readonly descriptionCoreShard: DescriptionCoreShard;
  readonly doesRequireRestart: boolean;
  readonly docNoteId?: DocNoteIdV2;
}

export type PrePropertyConfig = {
  ResolvedKey: FullyResolvedConfigurationKey;
  UnresolvedKey: KeyInConfigurationSection;
  Config: VSCodeConfigurationPreProperty;
};

export type PrePropertyConfigSection = {
  Title: ConfigurationSectionTitle;
  SectionKey: ConfigurationSectionKey;
  PreProperties: {
    [key: string]: PrePropertyConfig;
  };
};
