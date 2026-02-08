import { Branded } from '../type';

export type NoteId = Branded<string, 'NoteId'>;

export type CommandId = Branded<string, 'CommandId'>;


// http://localhost:${port}/
export type ServerBaseUrl = Branded<string, 'ServerBaseUrl'>;
export const ServerBaseUrlUtil = {
  getPort(url: ServerBaseUrl): number {
    const match = url.match(/localhost:(\d+)/);
    if (!match) {
      throw new Error(`Invalid ServerBaseUrl: ${url}`);
    }
    return parseInt(match[1], 10);
  }
} as const;

export type AbsolutePath = Branded<string, 'Path'>;

export type NoteIdWithPath = {
  noteId: NoteId;
  path: AbsolutePath;
};

/**
 * Min Visitation Time: FOCUS event only gets recorded if you spent X amount of time within that note
 *
 * [Min Visitation Time](thorg://notes/uuopjd9qtf8raq8b6dreoll) */
export type MinVisitationThresholdMillis = Branded<number, 'MinVisitationThresholdMillis'>;

export type ConfigurationSectionTitle = Branded<string, 'ConfigurationSectionTitle'>;

/** VSCode configuration section key.  */
export type ConfigurationSectionKey = Branded<string, 'ConfigurationSectionKey'>;

/**
 * Suffix key within the VSCode configuration section. This key is NOT fully resolved
 * by itself and needs to have ({@link ConfigurationSectionKey} + ".") prefixed to it
 * to have the value of {@link FullyResolvedConfigurationKey} */
export type KeyInConfigurationSection = Branded<string, 'KeyInConfigurationSection'>;

// TODO: Rename to ResolvedConfigurationKey
/** Combination of ({@link ConfigurationSectionKey} + "." + {@link KeyInConfigurationSection})  */
export type FullyResolvedConfigurationKey = Branded<string, 'FullyResolvedConfigurationKey'>;

export type DescriptionCoreShard = Branded<string, 'DescriptionCoreShard'>;

export type MachineNameSimple = Branded<string, 'MachineNameSimple'>;
export type ThorgUsernameSimple = Branded<string, 'ThorgUsernameSimple'>;
export type JavaExecutablePathSimple = Branded<string, 'JavaExecutablePathSimple'>;

/** Stamp in millis since epoch of when Thorg extension started last activation. */
export type ThorgActivationStartMillis = Branded<number, 'ThorgActivationStartMillis'>;
