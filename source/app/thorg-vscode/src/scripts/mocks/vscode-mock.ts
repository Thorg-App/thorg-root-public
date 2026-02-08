/**
 * Minimal VSCode API mock for command extraction
 */
export function createVSCodeMock(): any {
  return {
    ExtensionContext: class {
      subscriptions: any[] = [];
      extensionPath: string = '';
      extensionUri: any = {};
      globalState: any = {};
      workspaceState: any = {};
      secrets: any = {};
      extensionMode: any = {};
      storageUri: any = {};
      globalStorageUri: any = {};
      logUri: any = {};
      logPath: string = '';
      asAbsolutePath(relativePath: string): string {
        return relativePath;
      }
    },
    window: {
      showInformationMessage: () => Promise.resolve(),
      showErrorMessage: () => Promise.resolve(),
      showWarningMessage: () => Promise.resolve(),
      createStatusBarItem: () => ({
        text: '',
        tooltip: '',
        command: '',
        show: () => {},
        hide: () => {},
        dispose: () => {},
      }),
      createQuickPick: () => ({
        items: [],
        placeholder: '',
        show: () => {},
        hide: () => {},
        dispose: () => {},
        onDidChangeSelection: () => ({ dispose: () => {} }),
        onDidHide: () => ({ dispose: () => {} }),
      }),
      showQuickPick: () => Promise.resolve(undefined),
      activeTextEditor: null,
    },
    commands: {
      registerCommand: () => ({ dispose: () => {} }),
    },
    workspace: {
      getConfiguration: () => ({
        get: () => undefined,
        has: () => false,
        inspect: () => undefined,
        update: () => Promise.resolve(),
      }),
      workspaceFolders: [],
      getWorkspaceFolder: () => undefined,
    },
    Uri: {
      parse: (str: string) => ({ toString: () => str }),
      file: (path: string) => ({ fsPath: path }),
    },
    StatusBarAlignment: {
      Left: 1,
      Right: 2,
    },
    Selection: class {
      constructor(
        public start: any,
        public end: any
      ) {}
    },
    Position: class {
      constructor(
        public line: number,
        public character: number
      ) {}
    },
    Range: class {
      constructor(
        public start: any,
        public end: any
      ) {}
    },
  };
}
