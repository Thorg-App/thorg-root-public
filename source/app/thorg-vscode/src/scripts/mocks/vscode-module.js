module.exports = {
  ExtensionContext: class {
    constructor() {
      this.subscriptions = [];
      this.extensionPath = '';
      this.extensionUri = {};
      this.globalState = {};
      this.workspaceState = {};
      this.secrets = {};
      this.extensionMode = {};
      this.storageUri = {};
      this.globalStorageUri = {};
      this.logUri = {};
      this.logPath = '';
    }
    asAbsolutePath(relativePath) {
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
    activeTextEditor: {
      document: {
        getText: () => '',
        fileName: 'test.md',
        positionAt: (index) => ({ line: 0, character: index }),
      },
      selection: { start: { line: 0, character: 0 }, end: { line: 0, character: 0 } },
    },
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
    parse: (str) => ({ toString: () => str }),
    file: (path) => ({ fsPath: path }),
  },
  StatusBarAlignment: {
    Left: 1,
    Right: 2,
  },
  Selection: class {
    constructor(start, end) {
      this.start = start;
      this.end = end;
    }
  },
  Position: class {
    constructor(line, character) {
      this.line = line;
      this.character = character;
    }
  },
  Range: class {
    constructor(start, end) {
      this.start = start;
      this.end = end;
    }
  },
};
