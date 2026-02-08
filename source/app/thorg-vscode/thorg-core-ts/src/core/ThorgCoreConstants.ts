import { MaxHeapMemoryInMB, Port } from './configuration/simpleTypes';
import { JavaVersion } from './startup/initialSetup/JavaDownloader/data/JavaDownloadOptions';
import {
  ConfigurationSectionKey,
  ConfigurationSectionTitle,
  DescriptionCoreShard,
  DocNoteIds,
  FullyResolvedConfigurationKey,
  KeyInConfigurationSection,
  LogLevel,
  Minutes,
  MinVisitationThresholdMillis,
} from '@thorg/core-shared';

// This breaks the runtime activation if we import from ./startup
// noinspection ES6PreferShortImport
import { SYSTEM_NAME_CONFIG_CONSTANTS } from './startup/initialSetup/data/wizard/systemName';
import {
  PrePropertyConfigSection,
  VSCodeConfigurationPreProperty,
} from './config/packageJsonConfigGeneration/schemaTypes';

type ConfigV2Type = {
  Sections: {
    [sectionName: string]: PrePropertyConfigSection;
  };
};

const _MIN_JAVA_VERSION = 21;

export const ThorgCoreConstants = {
  MIN_JAVA_VERSION: _MIN_JAVA_VERSION,
  JAVA_VERSION_TO_USE_WHEN_DOWNLOADING: '21' as JavaVersion,
  VSCode: {
    ShowMessage: {
      /**
       * [delay-prior-to-showing](thorg://notes/vl9pv2z6qcwzx7f46tzdpte)
       *
       *  Arriving at this value experimentally,
       *  1ms worked on my machine.
       *  100ms worked on my machine
       *  500ms worked on my machine
       *
       * But if we don't put a delay and put 0 then message is lost.
       * Hence, putting a small delay.
       *  */
      DelayOnStartMillis: 100,
    },
    ConfigV2: {
      Sections: {
        /**
         * [thorg.visualPreferences - VSCode Config Section](https://notes.thorg.app/notes/vhwd4a1j7harqusss5jf4cz)
         * 
         * @AnchorPoint("anchor_point.T4wn2CoFQdh2GX1jHFhCxs77.E")
         * */
        VisualPreferences: {
          Title: 'Thorg - Visual Preferences' as ConfigurationSectionTitle,
          SectionKey: 'thorg.visualPreferences' as ConfigurationSectionKey,
          PreProperties: {
            /**
             * [VSC.QuickPick.MaxLength: Max Length of VSCode Quick Pick Labels (Before Truncation)](thorg://notes/n44yr1mk4wfgkbqeprbeef9)
             *
             * @AnchorPoint("anchor_point.ZVbeczqA7mo9u5Ugr7CW8t3h.E")
             * */
            VscQuickPickMaxLabelLength: {
              ResolvedKey: 'thorg.visualPreferences.vsc.quickPick.maxLabelLength' as FullyResolvedConfigurationKey,
              UnresolvedKey: 'vsc.quickPick.maxLabelLength' as KeyInConfigurationSection,
              Config: {
                type: 'number',
                default: 85,
                minimum: 50,
                maximum: 300,
                doesRequireRestart: false,
                descriptionCoreShard:
                  'Configuration for max length of label within [Quick Picks](https://code.visualstudio.com/api/ux-guidelines/quick-picks) used by Thorg. Beyond this value the labels will get truncated. You can vary this value based on the zoom level that you have in your VSCode.' as DescriptionCoreShard,
                docNoteId: DocNoteIds.VisualPreferences_VSC_QuickPick_MaxLabelLength,
                scope: 'machine',
              } satisfies VSCodeConfigurationPreProperty,
            },
          },
        } satisfies PrePropertyConfigSection,
        /** [thorg.visitHistory - VSCode Config Section](thorg://notes/ceumgh2e6k7rr77wc21i17d)
         *
         *  @AnchorPoint("anchor_point.dc7FFj7nvDfuccPM4s3ZiarW.E")
         *  */
        VisitHistory: {
          Title: 'Thorg - Visit History Settings' as ConfigurationSectionTitle,
          SectionKey: 'thorg.visitHistory' as ConfigurationSectionKey,
          PreProperties: {
            /** [thorg.visitHistory.minVisitationFocusTimeMillis - VSCode Config](thorg://notes/ari6coms474b3f7482fssf7)
             *
             * @AnchorPoint("anchor_point.fj2rI6fN2JnCWFGm1fCHJjAk.E")*/
            MinVisitationFocusTimeMillis: {
              ResolvedKey: 'thorg.visitHistory.minVisitationFocusTimeMillis' as FullyResolvedConfigurationKey,
              UnresolvedKey: 'minVisitationFocusTimeMillis' as KeyInConfigurationSection,
              Config: {
                type: 'number',
                default: 3000 as MinVisitationThresholdMillis,
                minimum: 0,
                maximum: Minutes.fromMinutes(10).toMillisRaw(),
                doesRequireRestart: true,
                docNoteId: DocNoteIds.VisitHistory_MinVisitTime,
                descriptionCoreShard:
                  "The minimum time (in milliseconds) you must spend focused on a note before Thorg records a FOCUS event. If you spend less time than this threshold, opening the note won't count as a visit. This prevents accidental visits from being recorded when you're quickly opening and closing notes (for example, when closing multiple notes in succession)." as DescriptionCoreShard,
                scope: 'application',
              },
            },
            /** [thorg.visitHistory.autoUnfocusTtlSeconds - VSConfig](thorg://notes/c0rgsvl4mmzcpod6kqohcmz)
             *
             *  @AnchorPoint("anchor_point.iSOFG5siRZYj4puDkmIt5Pzq.E") */
            AutoUnfocusTtlSeconds: {
              ResolvedKey: 'thorg.visitHistory.autoUnfocusTtlSeconds' as FullyResolvedConfigurationKey,
              UnresolvedKey: 'autoUnfocusTtlSeconds' as KeyInConfigurationSection,
              Config: {
                type: 'number',
                default: 180,
                minimum: 30,
                maximum: 1800,
                doesRequireRestart: true,
                docNoteId: DocNoteIds.VisitHistory_AutoUnfocus,
                descriptionCoreShard:
                  'The time (in seconds) of inactivity after which a focused note will be automatically unfocused. This helps keep visit history accurate by not recording extremely long focus sessions when you open a note and go grab a coffee.' as DescriptionCoreShard,
                scope: 'application',
              },
            },
          },
        } satisfies PrePropertyConfigSection,
        /**
         * [thorg.advancedConfig - VSCode Config Section](thorg://notes/te7ezdpptpispv07yxdo82p)
         *
         * @AnchorPoint("anchor_point.baVHYJDSGjfmeD5yizslcU5K.E")
         * */
        AdvancedConfig: {
          Title: 'Thorg - Advanced Configuration' as ConfigurationSectionTitle,
          SectionKey: 'thorg.advancedConfig' as ConfigurationSectionKey,
          PreProperties: {
            LogLevel: {
              ResolvedKey: 'thorg.advancedConfig.logLevel' as FullyResolvedConfigurationKey,
              UnresolvedKey: 'logLevel' as KeyInConfigurationSection,
              Config: {
                type: 'string',
                default: LogLevel.INFO,
                enum: Object.values(LogLevel),
                doesRequireRestart: true,
                descriptionCoreShard: 'Minimum log level for Thorg logs. Default: INFO.' as DescriptionCoreShard,
                docNoteId: DocNoteIds.AdvancedConfig_LogLevel,
                scope: 'application',
              } satisfies VSCodeConfigurationPreProperty,
            },
          },
        } satisfies PrePropertyConfigSection,
        /**
         * [thorg.thorgDeveloper - VSCode Config Section](thorg://notes/m5l938vwvyo976ujj6nxo64)
         *
         * @AnchorPoint("anchor_point.rcOxe1EXbbTcxD8oto4CsCT0.E")
         * */
        ThorgDeveloper: {
          SectionKey: 'thorg.thorgDeveloper' as ConfigurationSectionKey,
          Title: 'Thorg - Developers of Thorg' as ConfigurationSectionTitle,
          PreProperties: {
            /** [thorg.thorgDeveloper.developmentMode - VSCode Config](thorg://notes/2z1ttbnk0qxm9tn4qtlrsa2) */
            IsDevMode: {
              UnresolvedKey: 'developmentMode' as KeyInConfigurationSection,
              ResolvedKey: 'thorg.thorgDeveloper.developmentMode' as FullyResolvedConfigurationKey,
              Config: {
                type: 'boolean',
                default: false,
                doesRequireRestart: true,
                descriptionCoreShard:
                  'Enables development commands for Thorg developers. This option is for Developers of Thorg. If you are a user of Thorg: It is recommended to keep this disabled.' as DescriptionCoreShard,
                scope: 'application',
              },
            },
          },
        } satisfies PrePropertyConfigSection,
        /**
         * See {@link StartupSetupConfigNoDefaults} abstraction for accessing this data.
         *
         * [thorg.startupSetup - VSCode Config Section](thorg://notes/egi069zrnhxr6oosnxzepi9)
         *
         * @AnchorPoint("anchor_point.Rcxwv20rp1x65WFvNebhjd7d.E")
         * */
        StartupSetup: {
          SectionKey: 'thorg.startupSetup' as ConfigurationSectionKey,
          Title: 'Thorg - Startup Setup' as ConfigurationSectionTitle,
          PreProperties: {
            /** [thorg.startupSetup.machineName - VSCode Config](thorg://notes/yc04g3gke6y8ahfl8z7djhh)
             *
             *  @AnchorPoint("anchor_point.8v6PK5eRduKGsQt6Sw7xBvrY.E")
             *  */
            MachineName: {
              ResolvedKey: 'thorg.startupSetup.machineName' as FullyResolvedConfigurationKey,
              UnresolvedKey: 'machineName' as KeyInConfigurationSection,
              Config: {
                type: 'string',
                default: '',
                doesRequireRestart: true,
                docNoteId: DocNoteIds.MachineName,
                descriptionCoreShard:
                  "Unique name for this device among your devices (e.g., 'laptop', 'desktop'). Used to avoid Git merge conflicts for metadata." as DescriptionCoreShard,
                scope: 'machine',
                pattern: SYSTEM_NAME_CONFIG_CONSTANTS['Machine Name'].pattern,
                minLength: SYSTEM_NAME_CONFIG_CONSTANTS['Machine Name'].minLength,
                maxLength: SYSTEM_NAME_CONFIG_CONSTANTS['Machine Name'].maxLength,
              },
            },
            /**
             * [thorg.startupSetup.thorgUsername - VSCode Config](thorg://notes/0afgup3cstj4xevuniwaqw9)
             *
             * @AnchorPoint("anchor_point.ursu1XwlUgrHBmJeoaaysKPU.E")
             * */
            ThorgUsername: {
              UnresolvedKey: 'thorgUsername' as KeyInConfigurationSection,
              ResolvedKey: 'thorg.startupSetup.thorgUsername' as FullyResolvedConfigurationKey,
              Config: {
                type: 'string',
                default: '',
                doesRequireRestart: true,
                docNoteId: DocNoteIds.ThorgUsername,
                descriptionCoreShard:
                  'Your **Thorg Username** to enable sharing note metadata across devices. Use the SAME username across devices. Later this will also enable sharing with other users. Your GitHub username is recommended since it\'s already globally unique and consistent. If you do not have GitHub username it is recommended to user your full name in lowercase letters using hyphens like "john-doe".' as DescriptionCoreShard,
                scope: 'application',
                pattern: SYSTEM_NAME_CONFIG_CONSTANTS['Thorg Username'].pattern,
                minLength: SYSTEM_NAME_CONFIG_CONSTANTS['Thorg Username'].minLength,
                maxLength: SYSTEM_NAME_CONFIG_CONSTANTS['Thorg Username'].maxLength,
              },
            },
            /**
             * [thorg.startupSetup.javaExecutablePath - VSCode Config](thorg://notes/sb004az6ejo88tqd4ba7pe2)
             *
             * @AnchorPoint("anchor_point.sPjrr5Fs9JGBIrjuRVhPa6vN.E")*/
            JavaExecutablePath: {
              UnresolvedKey: 'javaExecutablePath' as KeyInConfigurationSection,
              ResolvedKey: 'thorg.startupSetup.javaExecutablePath' as FullyResolvedConfigurationKey,
              Config: {
                type: 'string',
                default: '',
                doesRequireRestart: true,
                docNoteId: DocNoteIds.JavaExecutablePath,
                descriptionCoreShard:
                  `Full Path to Java executable. Must be version ${_MIN_JAVA_VERSION}+. Required for Thorg server functionality. (eg. /path/your_java_home/bin/java)` as DescriptionCoreShard,
                scope: 'machine',
              },
            },
            /**
             * [thorg.startupSetup.serverMaxHeapSpaceMB - VSCode Config](thorg://notes/3xvs3e0l16z9sdpzharssj2)
             *
             * @AnchorPoint("anchor_point.1U3bGbWS9ROFNQp38GfxvGWZ.E")
             * */
            ServerMaxHeapSpaceMB: {
              UnresolvedKey: 'serverMaxHeapSpaceMB' as KeyInConfigurationSection,
              ResolvedKey: 'thorg.startupSetup.serverMaxHeapSpaceMB' as FullyResolvedConfigurationKey,
              Config: {
                type: 'number',
                /**
                 * Value that is likely to work on decently large workspaces,
                 * but without eating up too much RAM from the user. */
                default: 1024 as MaxHeapMemoryInMB,
                /**
                 * Minimum value allowed, to disallow users settings values
                 * that will likely error out. */
                minimum: 300 as MaxHeapMemoryInMB,
                maximum: 30000, // Maximum value allowed
                doesRequireRestart: true,
                descriptionCoreShard: 'Java Max Heap space in Megabytes for Thorg server.' as DescriptionCoreShard,
                scope: 'resource',
                docNoteId: DocNoteIds.ServerMaxHeapSpaceMB,
              },
            },
          },
        } satisfies PrePropertyConfigSection,
      },
    } satisfies ConfigV2Type,
  },
  Server: {
    Shutdown: {
      TIMEOUT_MILLIS: 5_000,
    }
  }
};
