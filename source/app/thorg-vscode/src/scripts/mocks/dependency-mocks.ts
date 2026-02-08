import { createVSCodeMock } from './vscode-mock';

/**
 * Create minimal mocks for all command factory dependencies
 */
export function createDependencyMocks(): any {
  const vscode = createVSCodeMock();

  return {
    context: new vscode.ExtensionContext(),
    outFactory: {
      getOutForClass: () => ({
        info: () => {},
        warn: () => {},
        error: () => {},
        debug: () => {},
        developer: () => {},
      }),
    },
    statusBar: {
      showStatusMessage: () => {},
      hide: () => {},
      clear: () => {},
    },
    userNotifier: {
      showInfo: () => Promise.resolve(),
      showError: () => Promise.resolve(),
      showWarning: () => Promise.resolve(),
      notifyUser: () => Promise.resolve(),
    },
    userMessageFactory: {},
    errorProcessor: {
      processError: () => {},
      processException: () => {},
    },
    configurationManager: {
      getConfiguration: () => ({}),
      getServerPort: () => 8080,
      getWorkspaceRoot: () => '/workspace',
      isValid: () => true,
    },
    thorgServerClient: {
      isConnected: () => false,
      connect: () => Promise.resolve({ success: true }),
      disconnect: () => Promise.resolve(),
      ping: () => Promise.resolve({ success: true }),
      searchNotes: () => Promise.resolve({ notes: [] }),
    },
    versionProvider: {
      getVersion: () => '0.0.0',
    },
    quickPickFormatter: {
      format: () => [],
    },
    editorActions: {
      openDocument: () => Promise.resolve(),
      getActiveTextEditor: () => undefined,
      getSelection: () => undefined,
    },
    editorState: {},
    vscodeGitUtil: {},
    thorgAwareEditorState: {},
    userMessageBuilder: {},
    combinedLogsCollector: {
      collect: () => Promise.resolve({ outputFilePath: { path: '/mock/log.txt' }, successCount: 0 }),
      collectInMemory: () => Promise.resolve({ lines: [], errors: [] }),
    },
    notUnderSCMHomeDirectory: {
      combinedLogs: { resolve: () => ({ path: '/mock/combined-logs' }), mkdirs: () => Promise.resolve() },
      userMessages: { resolve: () => ({ path: '/mock/user-messages' }), mkdirs: () => Promise.resolve() },
    },
    thorgActivationStartMillis: Date.now(),
    quickSearchTabCompletionHandler: {
      onTabComplete: () => ({ dispose: () => {} }),
    },
    pendingWalkthroughFlagManager: {
      setFlag: () => Promise.resolve(),
      consumeFlag: () => Promise.resolve(false),
    },
  };
}
