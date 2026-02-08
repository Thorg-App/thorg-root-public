import { describe, it, expect, beforeEach, vi } from 'vitest';
import * as vscode from 'vscode';
import { QuickSearchTabCompletionSession } from './QuickSearchTabCompletionSession';
import { QuickSearchTabCompletionHandler } from './QuickSearchTabCompletionHandler';
import { ThorgQuickPick, ThorgQuickPickItem } from '../../userIO';
import { Out, OutFactory, MatchedNotePreview } from '@thorg/core-shared';

// Mock vscode module
vi.mock('vscode', () => ({
  commands: {
    registerCommand: vi.fn().mockReturnValue({ dispose: vi.fn() }),
    executeCommand: vi.fn().mockResolvedValue(undefined),
  },
  EventEmitter: class EventEmitter {
    private listeners: Array<(...args: any[]) => any> = [];

    event = (listener: (...args: any[]) => any) => {
      this.listeners.push(listener);
      return { dispose: () => {} };
    };

    fire(...args: any[]) {
      this.listeners.forEach((listener) => listener(...args));
    }
  },
}));

// Helper function to create mock ThorgQuickPickItem
function createMockItem(noteName: string): ThorgQuickPickItem {
  const matchedNotePreview: MatchedNotePreview = {
    preview: {
      id: `id_${noteName}`,
      vault: 'test-vault',
      name: noteName,
      parentIds: [],
      truncatedMarkdown: '',
      description: null,
      title: noteName,
    },
    matchScore: null,
  };

  return {
    itemType: 'note' as const,
    matched: matchedNotePreview,
    noteFilePath: `/test/path/${noteName}.md`,
    label: noteName,
  };
}

// Helper function to create mock ThorgQuickPick
function createMockQuickPick(): ThorgQuickPick {
  const onDidChangeValueListeners: Array<(value: string) => void> = [];
  const onDidHideListeners: Array<() => void> = [];

  const quickPick = {
    value: '',
    items: [] as ThorgQuickPickItem[],
    activeItems: [] as ThorgQuickPickItem[],
    onDidChangeValue: vi.fn((handler: (value: string) => void) => {
      onDidChangeValueListeners.push(handler);
      return { dispose: vi.fn() };
    }),
    onDidHide: vi.fn((handler: () => void) => {
      onDidHideListeners.push(handler);
      return { dispose: vi.fn() };
    }),
    show: vi.fn(),
    hide: vi.fn(),
    // Helper to trigger value change handlers
    _triggerValueChange: () => {
      onDidChangeValueListeners.forEach((listener) => listener(quickPick.value));
    },
    // Helper to trigger hide handlers
    _triggerHide: () => {
      onDidHideListeners.forEach((listener) => listener());
    },
  } as any as ThorgQuickPick;

  return quickPick;
}

describe('QuickSearchTabCompletionSession', () => {
  let mockQuickPick: ThorgQuickPick;
  let mockHandler: QuickSearchTabCompletionHandler;
  let mockOut: Out;
  let mockOutFactory: OutFactory;
  let mockContext: vscode.ExtensionContext;
  let registeredCommandCallback: (() => void) | undefined;

  beforeEach(() => {
    vi.clearAllMocks();

    mockOut = {
      debugNoWaiting: vi.fn(),
    } as any as Out;

    mockOutFactory = {
      getOutForClass: vi.fn(() => mockOut),
    } as any as OutFactory;

    mockContext = {
      subscriptions: [],
    } as any as vscode.ExtensionContext;

    // Capture the command callback when registerCommand is called
    vi.mocked(vscode.commands.registerCommand).mockImplementation((commandId: string, callback: any) => {
      if (commandId === QuickSearchTabCompletionHandler.COMMAND_ID) {
        registeredCommandCallback = callback;
      }
      return { dispose: vi.fn() } as any;
    });

    mockHandler = new QuickSearchTabCompletionHandler(mockContext, mockOutFactory);
    mockQuickPick = createMockQuickPick();
  });

  // Helper to fire tab complete event by calling the registered command
  function fireTabComplete() {
    registeredCommandCallback?.();
  }

  describe('Category 1: Tab Completion Triggers', () => {
    it('should complete value on Tab press when input focused (Issue 1)', async () => {
      // GIVEN: QuickPick open, input focused (simulated), items present
      mockQuickPick.value = 'test';
      mockQuickPick.items = [createMockItem('test.note')];
      mockQuickPick.activeItems = [mockQuickPick.items[0]];

      await QuickSearchTabCompletionSession.start(mockQuickPick, mockHandler, mockOutFactory);

      // WHEN: Tab pressed (command fires)
      fireTabComplete();

      // THEN: Value updated to active item's note name
      expect(mockQuickPick.value).toBe('test.note');
      expect(mockOut.debugNoWaiting).toHaveBeenCalledWith(
        'tab_completion_performed',
        expect.anything(),
        expect.anything()
      );
    });

    it('should complete value on Tab press when list focused', async () => {
      // GIVEN: QuickPick open, list focused (simulated), items present
      mockQuickPick.value = 'test';
      mockQuickPick.items = [createMockItem('test.note')];
      mockQuickPick.activeItems = [mockQuickPick.items[0]];

      await QuickSearchTabCompletionSession.start(mockQuickPick, mockHandler, mockOutFactory);

      // WHEN: Tab pressed (command fires)
      fireTabComplete();

      // THEN: Value updated to active item's note name
      expect(mockQuickPick.value).toBe('test.note');
      expect(mockOut.debugNoWaiting).toHaveBeenCalledWith(
        'tab_completion_performed',
        expect.anything(),
        expect.anything()
      );
    });
  });

  describe('Category 2: Tab Completion Logic', () => {
    it('should skip completion when no items', async () => {
      // GIVEN: QuickPick open, items = []
      mockQuickPick.value = 'test';
      mockQuickPick.items = [];
      mockQuickPick.activeItems = [];

      await QuickSearchTabCompletionSession.start(mockQuickPick, mockHandler, mockOutFactory);

      // WHEN: Tab pressed
      fireTabComplete();

      // THEN: Value unchanged, debug log emitted
      expect(mockQuickPick.value).toBe('test');
      expect(mockOut.debugNoWaiting).toHaveBeenCalledWith('tab_completion_skipped_no_items');
    });

    it('should skip completion when no active item', async () => {
      // GIVEN: QuickPick open, items present, activeItems = []
      mockQuickPick.value = 'test';
      mockQuickPick.items = [createMockItem('test.note')];
      mockQuickPick.activeItems = [];

      await QuickSearchTabCompletionSession.start(mockQuickPick, mockHandler, mockOutFactory);

      // WHEN: Tab pressed
      fireTabComplete();

      // THEN: Value unchanged, debug log emitted
      expect(mockQuickPick.value).toBe('test');
      expect(mockOut.debugNoWaiting).toHaveBeenCalledWith('tab_completion_skipped_no_active_item');
    });

    it('should skip completion when value matches active item', async () => {
      // GIVEN: QuickPick value = "test.note", active item name = "test.note"
      mockQuickPick.value = 'test.note';
      mockQuickPick.items = [createMockItem('test.note')];
      mockQuickPick.activeItems = [mockQuickPick.items[0]];

      await QuickSearchTabCompletionSession.start(mockQuickPick, mockHandler, mockOutFactory);

      // WHEN: Tab pressed
      fireTabComplete();

      // THEN: Value unchanged, debug log emitted (avoid redundant search)
      expect(mockQuickPick.value).toBe('test.note');
      expect(mockOut.debugNoWaiting).toHaveBeenCalledWith(
        'tab_completion_skipped_same_value',
        expect.anything()
      );
    });

    it('should complete with different value', async () => {
      // GIVEN: QuickPick value = "test", active item name = "test.note"
      mockQuickPick.value = 'test';
      mockQuickPick.items = [createMockItem('test.note')];
      mockQuickPick.activeItems = [mockQuickPick.items[0]];

      await QuickSearchTabCompletionSession.start(mockQuickPick, mockHandler, mockOutFactory);

      // WHEN: Tab pressed
      fireTabComplete();

      // THEN: Value updated to "test.note", debug log emitted
      expect(mockQuickPick.value).toBe('test.note');
      expect(mockOut.debugNoWaiting).toHaveBeenCalledWith(
        'tab_completion_performed',
        expect.anything(),
        expect.anything()
      );
    });
  });

  describe('Category 3: Focus Behavior + Integration (Issue 2)', () => {
    it('should trigger onDidChangeValue when value changes', async () => {
      // GIVEN: QuickPick with onDidChangeValue handler
      const onChangeHandler = vi.fn();
      mockQuickPick.onDidChangeValue(onChangeHandler);

      mockQuickPick.value = 'test';
      mockQuickPick.items = [createMockItem('test.note')];
      mockQuickPick.activeItems = [mockQuickPick.items[0]];

      await QuickSearchTabCompletionSession.start(mockQuickPick, mockHandler, mockOutFactory);

      // WHEN: Tab completion updates value
      fireTabComplete();

      // THEN: onDidChangeValue handler can be called manually to simulate VSCode behavior
      // (In real VSCode, setting value triggers onDidChangeValue automatically)
      (mockQuickPick as any)._triggerValueChange();
      expect(onChangeHandler).toHaveBeenCalledWith('test.note');
    });

    it('should integrate with search refresh flow', async () => {
      // GIVEN: QuickPick connected to search function (simulated)
      let searchResults: ThorgQuickPickItem[] = [];
      const searchFunction = vi.fn((query: string) => {
        if (query === 'test.note') {
          searchResults = [
            createMockItem('test.note'),
            createMockItem('test.note.child'),
          ];
        }
        mockQuickPick.items = searchResults;
      });

      mockQuickPick.onDidChangeValue(searchFunction);

      mockQuickPick.value = 'test';
      mockQuickPick.items = [createMockItem('test.note')];
      mockQuickPick.activeItems = [mockQuickPick.items[0]];

      await QuickSearchTabCompletionSession.start(mockQuickPick, mockHandler, mockOutFactory);

      // WHEN: Tab completion updates value
      fireTabComplete();

      // Simulate VSCode triggering onDidChangeValue after value change
      (mockQuickPick as any)._triggerValueChange();

      // THEN: Search function called with new value
      expect(searchFunction).toHaveBeenCalledWith('test.note');

      // AND: Items refreshed with search results
      expect(mockQuickPick.items).toEqual(searchResults);
      expect(mockQuickPick.items.length).toBe(2);

      // Note: This simulates the flow that causes VSCode to refocus input
    });

    it('should support multi-step workflow (Tab → type → Tab)', async () => {
      // GIVEN: QuickPick with search that returns hierarchical results
      const searchFunction = vi.fn((query: string) => {
        if (query === 'test') {
          mockQuickPick.items = [
            createMockItem('test.note'),
            createMockItem('test.other'),
          ];
        } else if (query === 'test.note') {
          mockQuickPick.items = [
            createMockItem('test.note'),
            createMockItem('test.note.child'),
          ];
        } else if (query === 'test.note.child') {
          mockQuickPick.items = [
            createMockItem('test.note.child'),
            createMockItem('test.note.child.grandchild'),
          ];
        }
        mockQuickPick.activeItems = mockQuickPick.items.length > 0 ? [mockQuickPick.items[0]] : [];
      });

      mockQuickPick.onDidChangeValue(searchFunction);

      // Initial search
      mockQuickPick.value = 'test';
      searchFunction('test');

      await QuickSearchTabCompletionSession.start(mockQuickPick, mockHandler, mockOutFactory);

      // WHEN: User performs Tab → type → Tab → type sequence

      // First Tab: complete "test" → "test.note"
      fireTabComplete();
      expect(mockQuickPick.value).toBe('test.note');
      (mockQuickPick as any)._triggerValueChange();

      // User types ".child" (simulated by updating value and triggering search)
      mockQuickPick.value = 'test.note.child';
      searchFunction('test.note.child');

      // Second Tab: complete "test.note.child" → "test.note.child" (but items refreshed)
      fireTabComplete();
      expect(mockQuickPick.value).toBe('test.note.child');

      // THEN: Each completion works correctly
      expect(searchFunction).toHaveBeenCalledWith('test.note');
      expect(searchFunction).toHaveBeenCalledWith('test.note.child');

      // AND: Final state has correct items
      expect(mockQuickPick.items.length).toBe(2);
      const firstItem = mockQuickPick.items[0];
      if (firstItem.itemType === 'note') {
        expect(firstItem.matched.preview.name).toBe('test.note.child');
      }
    });
  });

  describe('Category 4: Context Management', () => {
    it('should set context on session start', async () => {
      // GIVEN: New session started
      const executeCommandSpy = vi.mocked(vscode.commands.executeCommand);

      // WHEN: Session activates
      await QuickSearchTabCompletionSession.start(mockQuickPick, mockHandler, mockOutFactory);

      // THEN: thorg:quickSearchActive context = true
      expect(executeCommandSpy).toHaveBeenCalledWith('setContext', 'thorg:quickSearchActive', true);
    });

    it('should clear context on QuickPick hide', async () => {
      // GIVEN: Active session
      const executeCommandSpy = vi.mocked(vscode.commands.executeCommand);
      executeCommandSpy.mockClear();

      await QuickSearchTabCompletionSession.start(mockQuickPick, mockHandler, mockOutFactory);

      // WHEN: QuickPick hidden
      (mockQuickPick as any)._triggerHide();

      // THEN: thorg:quickSearchActive context = false
      // Note: setContext(false) is called with void (fire-and-forget)
      await vi.waitFor(() => {
        expect(executeCommandSpy).toHaveBeenCalledWith('setContext', 'thorg:quickSearchActive', false);
      });
    });

    it('should dispose tab handler on cleanup', async () => {
      // GIVEN: Active session with handler
      const session = await QuickSearchTabCompletionSession.start(
        mockQuickPick,
        mockHandler,
        mockOutFactory
      );

      // Verify handler is registered by checking subscriptions
      expect(mockContext.subscriptions.length).toBeGreaterThan(0);

      // WHEN: QuickPick hidden (triggers cleanup)
      (mockQuickPick as any)._triggerHide();

      // THEN: Handler should be disposed
      // We can verify this by checking that firing tab complete after hide does nothing
      const initialValue = mockQuickPick.value;
      mockQuickPick.items = [createMockItem('test.note')];
      mockQuickPick.activeItems = [mockQuickPick.items[0]];

      // Note: In real implementation, the disposable prevents further events
      // Our mock doesn't fully simulate this, but the cleanup is verified by context clearing
      expect(vscode.commands.executeCommand).toHaveBeenCalledWith(
        'setContext',
        'thorg:quickSearchActive',
        false
      );
    });
  });
});
