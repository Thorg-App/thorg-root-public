import { Val, ValType } from '../../../logging';

export class DocNoteIdV2Util {
  static formatAsMarkdownLink(docNoteId: DocNoteIdV2) {
    return `[${docNoteId.conciseTitle}](https://notes.thorg.app/notes/${docNoteId.noteId})`;
  }

  static toVal(docNoteId: DocNoteIdV2): Val {
    return new Val(docNoteId, ValType.DOC_NOTE_ID_V2)
  }
}

export interface DocNoteIdV2 {
  conciseTitle: string;
  noteId: string;
}

export const DocNoteIds = {
  VisualPreferences_VSC_QuickPick_MaxLabelLength: {
    conciseTitle: 'VSC Max Label Length For QuickPick.',
    noteId: 'n44yr1mk4wfgkbqeprbeef9',
  },
  HowToSubmitLogs: {
    conciseTitle: 'How to Submit Logs',
    noteId: '2sn38ayspyg7wa9xgc58k0i',
  },
  /**
   * [Min Visitation Time: FOCUS event only gets recorded if you spent X amount of time within that note](thorg://notes/uuopjd9qtf8raq8b6dreoll) */
  VisitHistory_MinVisitTime: {
    conciseTitle: 'Min Visitation Time to record Visit Event.',
    noteId: 'uuopjd9qtf8raq8b6dreoll',
  },
  /**
   * [Auto Unfocus](thorg://notes/dlmzh8fzpgfvujmarcr4yvq)
   */
  VisitHistory_AutoUnfocus: {
    conciseTitle: 'Auto Unfocus TTL',
    noteId: 'dlmzh8fzpgfvujmarcr4yvq',
  },
  MachineName: {
    conciseTitle: 'Machine Name',
    noteId: 'e2utao7fadssxpunp5tqy7m',
  },
  ThorgUsername: {
    conciseTitle: 'Thorg Username',
    noteId: 'oymhwzewnffkk0stcymyssy',
  },
  JavaExecutablePath: {
    conciseTitle: 'Java Executable Path',
    noteId: 'qpv82ki9dujubuqmr35xv49',
  },
  ServerPort: {
    conciseTitle: 'Server port',
    noteId: '7ml5vti6lmwp7uduze2k51f',
  },
  /**
   * [Thorg logLevel](thorg://notes/ada5k5zyiv1eo708qnnhaoo)
   */
  AdvancedConfig_LogLevel: {
    conciseTitle: 'Thorg logLevel',
    noteId: 'ada5k5zyiv1eo708qnnhaoo',
  },
  ServerMaxHeapSpaceMB: {
    conciseTitle: 'Server Max Heap Space (MB)',
    noteId: '3xvs3e0l16z9sdpzharssj2',
  },
  /**
   * [Finding Workspace](thorg://notes/n1z4f4vgtbg00dxh7o5cwen)
   */
  FindingWorkspace: {
    conciseTitle: 'Finding Workspace',
    noteId: 'n1z4f4vgtbg00dxh7o5cwen',
  },
  /**
   * [Thorg Activated](thorg://notes/29zw0woa1ul1wgmtr5rt8d3)
   */
  ThorgActivated: {
    conciseTitle: 'Thorg Activated',
    noteId: '29zw0woa1ul1wgmtr5rt8d3',
  },
  /**
   * [Quick Search In Subtree of Current Note](thorg://notes/204kbxavabzre3vkydtnapi)
   */
  SearchQuickInSubtree: {
    conciseTitle: 'Quick Search In Subtree',
    noteId: '204kbxavabzre3vkydtnapi',
  },
  /**
   * [Thorg Initial Startup](thorg://notes/7gr36nu8ci0fe5gloidls1z)
   */
  InitialStartupSetup: {
    conciseTitle: 'Initial Startup Setup',
    noteId: '7gr36nu8ci0fe5gloidls1z',
  },
  /**
   * [Configuration Changes That Require Restart](thorg://notes/cvu186ppbgiy9k75q8d4e04)
   */
  ConfigRequiresThorgRestart: {
    conciseTitle: 'Config Requires Restart',
    noteId: 'cvu186ppbgiy9k75q8d4e04',
  },
} as const satisfies Record<string, DocNoteIdV2>;
