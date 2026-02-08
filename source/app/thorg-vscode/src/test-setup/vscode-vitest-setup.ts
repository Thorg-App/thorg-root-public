import { vi } from 'vitest';

/**
 * VSCode API Mocking for Vitest Tests in thorg-vscode/src
 *
 * This file sets up mocking for the 'vscode' module specifically for tests in the
 * `/usr/local/workplace/thorg-root/source/app/thorg-vscode/src` directory tree.
 *
 * **Scope**: This setup is ONLY for VSCode extension layer tests, not for library tests.
 * - ✅ Use for: thorg-vscode/src tests (*.test.ts and *.integtest.ts files)
 * - ❌ NOT for: thorg-core-ts, thorg-presentation, thorg-core-shared-ts library tests
 *
 * The library layers (thorg-core-ts, etc.) have their own vitest configs and should not
 * import VSCode APIs directly - they operate at a lower abstraction level.
 *
 * This file enables testing VSCode extension code in a Node.js environment where the
 * actual VSCode APIs are not available.
 *
 * ## How VSCode Import Mocking Works:
 *
 * 1. **Mock Registration**:
 *    - `vi.mock('vscode', ...)` tells vitest to replace ALL imports of 'vscode' with our mock
 *    - This registration happens globally and affects every test file that uses this setup.
 *
 * 2. **Setup File Loading**:
 *    - This file is loaded via `setupFiles: ['./src/test-setup/vscode-vitest-setup.ts']` in vitest config
 *    - Configured in: `src/vitest.unittest.config.mts` and `src/vitest.integtest.config.mts`
 *    - Runs BEFORE any test files, ensuring the mock is registered early
 *
 * 3. **Import Resolution Process**:
 *    When test code contains: `import * as vscode from 'vscode'`
 *
 *    Vitest follows this process:
 *    - Check for registered mocks: "Is there a mock for 'vscode'?" → Yes!
 *    - Return mock instead of real module: Instead of loading actual VSCode API, return our mock
 *    - Bind to variable: The `vscode` variable now contains our mock object
 *
 * 4. **Runtime Behavior**:
 *    When test code calls: `vscode.window.onDidChangeTextEditorSelection(callback)`
 *    It's actually calling: `mockObject.window.onDidChangeTextEditorSelection(callback)`
 *    Which is: `vi.fn()(callback)`
 *
 * 5. **Benefits**:
 *    - No real VSCode: The actual VSCode API never gets loaded - completely replaced
 *    - Consistent across files: Every `import ... from 'vscode'` gets the same mock
 *    - TypeScript compatibility: Mock structure maintains type compatibility
 *    - Function spies: `vi.fn()` enables call tracking, return value setting, etc.
 *
 * This allows tests to use VSCode APIs like `vscode.window.onDidChangeTextEditorSelection`
 * even though we're running in Node.js - they're using our mock functions, not real VSCode APIs.
 */

// In-memory configuration store for mocking workspace settings
const configurationStore = new Map<string, Map<string, any>>();

// Helper to get or create section store
const getSectionStore = (section: string): Map<string, any> => {
  if (!configurationStore.has(section)) {
    configurationStore.set(section, new Map());
  }
  return configurationStore.get(section)!;
};

// Create mock functions that persist across calls
const createConfigurationMock = (section: string) => {
  const sectionStore = getSectionStore(section);
  return {
    get: vi.fn((key: string, defaultValue?: any) => {
      return sectionStore.has(key) ? sectionStore.get(key) : defaultValue;
    }),
    update: vi.fn(async (key: string, value: any, target?: any) => {
      sectionStore.set(key, value);
    }),
  };
};

// Store configuration mocks by section to ensure persistence
const configurationMocks = new Map<string, ReturnType<typeof createConfigurationMock>>();

// Export reset function for tests to clear configuration state
export const resetMockConfiguration = () => {
  configurationStore.clear();
  configurationMocks.clear();
};

vi.mock('vscode', () => ({
  window: {
    onDidChangeTextEditorSelection: vi.fn(),
    onDidChangeTextEditorVisibleRanges: vi.fn(),
  },
  workspace: {
    getConfiguration: vi.fn((section?: string) => {
      const sectionKey = section || '';

      // Return existing mock if we have one, otherwise create new
      if (!configurationMocks.has(sectionKey)) {
        configurationMocks.set(sectionKey, createConfigurationMock(sectionKey));
      }

      return configurationMocks.get(sectionKey)!;
    }),
  },
  TextEditorSelectionChangeKind: {
    Keyboard: 1,
    Mouse: 2,
    Command: 3,
  },
  ConfigurationTarget: {
    Global: 1,
    Workspace: 2,
    WorkspaceFolder: 3,
  },
  Disposable: {
    from: vi.fn(),
  },
  // Position class for cursor/document positions
  Position: class Position {
    constructor(public line: number, public character: number) {}
  },
  // CompletionItem for auto-completion providers
  CompletionItem: class CompletionItem {
    label: string;
    kind?: number;
    detail?: string;
    documentation?: unknown;
    insertText?: string;
    sortText?: string;
    constructor(label: string, kind?: number) {
      this.label = label;
      this.kind = kind;
    }
  },
  CompletionItemKind: {
    Reference: 18,
    Text: 0,
    Method: 1,
    Function: 2,
    Constructor: 3,
    Field: 4,
    Variable: 5,
    Class: 6,
    Interface: 7,
    Module: 8,
    Property: 9,
    Snippet: 14,
    Keyword: 13,
    File: 16,
    Folder: 18,
  },
  CompletionTriggerKind: {
    Invoke: 0,
    TriggerCharacter: 1,
    TriggerForIncompleteCompletions: 2,
  },
  MarkdownString: class MarkdownString {
    constructor(public value?: string) {}
  },
  languages: {
    registerCompletionItemProvider: vi.fn(),
  },
}));
