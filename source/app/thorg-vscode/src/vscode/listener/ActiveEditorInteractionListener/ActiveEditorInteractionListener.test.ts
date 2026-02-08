import { describe, it, expect, beforeEach, afterEach, vi } from 'vitest';
import * as vscode from 'vscode';
import { ActiveEditorInteractionListener } from './ActiveEditorInteractionListener';
import { ThorgServerClient, OutFactory, Out, ThorgClientProvider } from '@thorg/core-shared';

const mockThorgServerClient = vi.fn() as any as ThorgServerClient;
const mockOutFactory = vi.fn() as any as OutFactory;
const mockOut = vi.fn() as any as Out;

vi.mock('vscode', () => ({
  window: {
    onDidChangeTextEditorSelection: vi.fn(),
    onDidChangeTextEditorVisibleRanges: vi.fn(),
  },
}));

describe('ActiveEditorInteractionListener', () => {
  let activeEditorInteractionListener: ActiveEditorInteractionListener;
  let mockSelectionSubscription: vscode.Disposable;
  let mockVisibleRangesSubscription: vscode.Disposable;
  let selectionChangeCallback: (event: vscode.TextEditorSelectionChangeEvent) => void;
  let visibleRangesChangeCallback: (event: vscode.TextEditorVisibleRangesChangeEvent) => void;

  beforeEach(() => {
    vi.clearAllMocks();

    mockOut.debugNoWaiting = vi.fn();
    mockOut.errorNoWaiting = vi.fn();
    mockOutFactory.getOutForClass = vi.fn().mockReturnValue(mockOut);

    mockSelectionSubscription = { dispose: vi.fn() } as vscode.Disposable;
    mockVisibleRangesSubscription = { dispose: vi.fn() } as vscode.Disposable;

    (vscode.window.onDidChangeTextEditorSelection as any).mockImplementation((callback: any) => {
      selectionChangeCallback = callback;
      return mockSelectionSubscription;
    });

    (vscode.window.onDidChangeTextEditorVisibleRanges as any).mockImplementation((callback: any) => {
      visibleRangesChangeCallback = callback;
      return mockVisibleRangesSubscription;
    });

    const mockClientProvider = {
      getClient: vi.fn(() => {
        return Promise.resolve(mockThorgServerClient);
      }),
    } as any as ThorgClientProvider;

    activeEditorInteractionListener = new ActiveEditorInteractionListener(mockClientProvider, mockOutFactory);
  });

  afterEach(() => {
    activeEditorInteractionListener.dispose();
  });

  describe('constructor', () => {
    it('should initialize with correct out logger', () => {
      expect(mockOutFactory.getOutForClass).toHaveBeenCalledWith('ActiveEditorInteractionListener');
    });

    it('should set up event listeners', () => {
      expect(vscode.window.onDidChangeTextEditorSelection).toHaveBeenCalledTimes(1);
      expect(vscode.window.onDidChangeTextEditorVisibleRanges).toHaveBeenCalledTimes(1);
    });
  });

  describe('event handling', () => {
    let mockTextEditor: vscode.TextEditor;
    let mockDocument: vscode.TextDocument;

    beforeEach(() => {
      mockDocument = {
        uri: { fsPath: '/path/to/test.md' },
      } as vscode.TextDocument;

      mockTextEditor = {
        document: mockDocument,
      } as vscode.TextEditor;
    });

    describe('selection change events', () => {
      it('should handle selection change events', async () => {
        const mockEvent: vscode.TextEditorSelectionChangeEvent = {
          textEditor: mockTextEditor,
          selections: [],
          kind: 2, // Mouse
        };

        // Mock the internal handler behavior
        const handleInteractionSpy = vi.spyOn(activeEditorInteractionListener as any, 'handleSelectionChange');

        selectionChangeCallback(mockEvent);

        expect(handleInteractionSpy).toHaveBeenCalledWith(mockEvent);
      });

      it('should handle errors in selection change gracefully', async () => {
        const mockEvent: vscode.TextEditorSelectionChangeEvent = {
          textEditor: mockTextEditor,
          selections: [],
          kind: 2, // Mouse
        };

        // Trigger the callback
        selectionChangeCallback(mockEvent);

        // Allow async error handling to complete
        await new Promise((resolve) => setTimeout(resolve, 10));

        // Should not throw and should continue to work
        expect(() => selectionChangeCallback(mockEvent)).not.toThrow();
      });
    });

    describe('visible ranges change events', () => {
      it('should handle visible ranges change events', async () => {
        const mockEvent: vscode.TextEditorVisibleRangesChangeEvent = {
          textEditor: mockTextEditor,
          visibleRanges: [],
        };

        const handleInteractionSpy = vi.spyOn(activeEditorInteractionListener as any, 'handleVisibleRangesChange');

        visibleRangesChangeCallback(mockEvent);

        expect(handleInteractionSpy).toHaveBeenCalledWith(mockEvent);
      });

      it('should handle errors in visible ranges change gracefully', async () => {
        const mockEvent: vscode.TextEditorVisibleRangesChangeEvent = {
          textEditor: mockTextEditor,
          visibleRanges: [],
        };

        // Trigger the callback
        visibleRangesChangeCallback(mockEvent);

        // Allow async error handling to complete
        await new Promise((resolve) => setTimeout(resolve, 10));

        // Should not throw and should continue to work
        expect(() => visibleRangesChangeCallback(mockEvent)).not.toThrow();
      });
    });
  });

  describe('dispose', () => {
    it('should dispose of all event subscriptions', () => {
      activeEditorInteractionListener.dispose();

      expect(mockSelectionSubscription.dispose).toHaveBeenCalledTimes(1);
      expect(mockVisibleRangesSubscription.dispose).toHaveBeenCalledTimes(1);
    });

    it('should clear event subscriptions array', () => {
      activeEditorInteractionListener.dispose();

      const eventSubscriptions = (activeEditorInteractionListener as any).eventSubscriptions;
      expect(eventSubscriptions).toHaveLength(0);
    });

    it('should be safe to call dispose multiple times', () => {
      expect(() => {
        activeEditorInteractionListener.dispose();
        activeEditorInteractionListener.dispose();
        activeEditorInteractionListener.dispose();
      }).not.toThrow();
    });
  });
});
