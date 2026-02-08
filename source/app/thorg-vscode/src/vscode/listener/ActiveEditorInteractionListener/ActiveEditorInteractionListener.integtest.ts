import { describe, it, expect, beforeEach, afterEach, vi } from 'vitest';
import * as vscode from 'vscode';
import { ActiveEditorInteractionListener } from './ActiveEditorInteractionListener';
import {
  ThorgServerClient,
  OutFactory,
  Out,
  VisitAction,
  ThorgClientProvider,
} from '@thorg/core-shared';

describe('ActiveEditorInteractionListener Integration Tests', () => {
  let activeEditorInteractionListener: ActiveEditorInteractionListener;
  let mockThorgServerClient: ThorgServerClient;
  let mockOutFactory: OutFactory;
  let mockOut: Out;
  let selectionChangeCallback: (event: vscode.TextEditorSelectionChangeEvent) => void;
  let visibleRangesChangeCallback: (event: vscode.TextEditorVisibleRangesChangeEvent) => void;

  beforeEach(() => {
    vi.useFakeTimers();
    vi.clearAllMocks();

    mockOut = {
      debugNoWaiting: vi.fn(),
      errorNoWaiting: vi.fn(),
    } as any as Out;

    mockOutFactory = {
      getOutForClass: vi.fn().mockReturnValue(mockOut),
    } as any as OutFactory;

    mockThorgServerClient = {
      enqueueVisitEventByNotePath: vi.fn().mockResolvedValue(undefined),
    } as any as ThorgServerClient;

    const mockSelectionSubscription = { dispose: vi.fn() };
    const mockVisibleRangesSubscription = { dispose: vi.fn() };

    (vscode.window.onDidChangeTextEditorSelection as any).mockImplementation((callback: any) => {
      selectionChangeCallback = callback;
      return mockSelectionSubscription as vscode.Disposable;
    });

    (vscode.window.onDidChangeTextEditorVisibleRanges as any).mockImplementation((callback: any) => {
      visibleRangesChangeCallback = callback;
      return mockVisibleRangesSubscription as vscode.Disposable;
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
    vi.useRealTimers();
  });

  describe('end-to-end interaction flow', () => {
    let mockTextEditor: vscode.TextEditor;
    let mockDocument: vscode.TextDocument;
    const testNotePath = '/workspace/notes/test-note.md';

    beforeEach(() => {
      mockDocument = {
        uri: { fsPath: testNotePath },
      } as vscode.TextDocument;

      mockTextEditor = {
        document: mockDocument,
      } as vscode.TextEditor;

      // Mock activeTextEditor to match the text editor in events
      (vscode.window as any).activeTextEditor = mockTextEditor;
    });

    it('should handle selection change event and send focus event to server', async () => {
      const selectionEvent: vscode.TextEditorSelectionChangeEvent = {
        textEditor: mockTextEditor,
        selections: [],
        kind: vscode.TextEditorSelectionChangeKind.Mouse,
      };

      selectionChangeCallback(selectionEvent);

      // Wait for async processing
      await vi.runAllTimersAsync();

      expect(mockThorgServerClient.enqueueVisitEventByNotePath).toHaveBeenCalledWith({
        notePath: testNotePath,
        action: VisitAction.FOCUS,
        timestampMillisSinceEpoch: expect.any(Number),
      });
      expect(mockOut.debugNoWaiting).toHaveBeenCalledWith(
        'Sent FOCUS event for note interaction',
        expect.objectContaining({
          value: testNotePath,
          valType: expect.objectContaining({ name: 'FILE_PATH' }),
        })
      );
    });

    it('should handle visible ranges change event and send focus event to server', async () => {
      const visibleRangesEvent: vscode.TextEditorVisibleRangesChangeEvent = {
        textEditor: mockTextEditor,
        visibleRanges: [],
      };

      visibleRangesChangeCallback(visibleRangesEvent);

      // Wait for async processing
      await vi.runAllTimersAsync();

      expect(mockThorgServerClient.enqueueVisitEventByNotePath).toHaveBeenCalledWith({
        notePath: testNotePath,
        action: VisitAction.FOCUS,
        timestampMillisSinceEpoch: expect.any(Number),
      });
    });

    it('should throttle rapid events for the same note', async () => {
      const selectionEvent: vscode.TextEditorSelectionChangeEvent = {
        textEditor: mockTextEditor,
        selections: [],
        kind: vscode.TextEditorSelectionChangeKind.Mouse,
      };

      // First event should go through
      selectionChangeCallback(selectionEvent);
      await vi.runAllTimersAsync();

      expect(mockThorgServerClient.enqueueVisitEventByNotePath).toHaveBeenCalledTimes(1);

      // Second event should be throttled
      selectionChangeCallback(selectionEvent);
      await vi.runAllTimersAsync();

      expect(mockThorgServerClient.enqueueVisitEventByNotePath).toHaveBeenCalledTimes(1);

      // After throttle interval, should go through again
      vi.advanceTimersByTime(5000);
      selectionChangeCallback(selectionEvent);
      await vi.runAllTimersAsync();

      expect(mockThorgServerClient.enqueueVisitEventByNotePath).toHaveBeenCalledTimes(2);
    });

    it('should send visit events for all files (server determines if it is a note)', async () => {
      const nonMarkdownDocument = {
        uri: { fsPath: '/workspace/src/code.ts' },
      } as vscode.TextDocument;

      const nonMarkdownEditor = {
        document: nonMarkdownDocument,
      } as vscode.TextEditor;

      // Set as active editor
      (vscode.window as any).activeTextEditor = nonMarkdownEditor;

      const selectionEvent: vscode.TextEditorSelectionChangeEvent = {
        textEditor: nonMarkdownEditor,
        selections: [],
        kind: vscode.TextEditorSelectionChangeKind.Mouse,
      };

      selectionChangeCallback(selectionEvent);
      await vi.runAllTimersAsync();

      // Client sends visit event for all files - server will determine if it's a note
      expect(mockThorgServerClient.enqueueVisitEventByNotePath).toHaveBeenCalledWith({
        notePath: '/workspace/src/code.ts',
        action: VisitAction.FOCUS,
        timestampMillisSinceEpoch: expect.any(Number),
      });
    });

    it('should handle server errors gracefully', async () => {
      const serverError = new Error('Server connection failed');
      mockThorgServerClient.enqueueVisitEventByNotePath = vi.fn().mockRejectedValue(serverError);

      // Ensure mockTextEditor is set as active (already set in beforeEach, but explicit here for clarity)
      (vscode.window as any).activeTextEditor = mockTextEditor;

      const selectionEvent: vscode.TextEditorSelectionChangeEvent = {
        textEditor: mockTextEditor,
        selections: [],
        kind: vscode.TextEditorSelectionChangeKind.Mouse,
      };

      selectionChangeCallback(selectionEvent);
      await vi.runAllTimersAsync();

      expect(mockOut.errorNoWaiting).toHaveBeenCalledWith(
        'Failed to record FOCUS event to server',
        expect.objectContaining({
          value: testNotePath,
          valType: expect.objectContaining({ name: 'FILE_PATH' }),
        }),
        expect.objectContaining({
          valType: expect.objectContaining({ name: 'ERROR_TS' }),
          error: serverError,
        })
      );
    });

    it('should ignore events from non-active editors', async () => {
      // Create a different editor that is NOT the active one
      const backgroundDocument = {
        uri: { fsPath: '/workspace/notes/background-note.md' },
      } as vscode.TextDocument;

      const backgroundEditor = {
        document: backgroundDocument,
      } as vscode.TextEditor;

      // Keep mockTextEditor as active, but fire event for backgroundEditor
      (vscode.window as any).activeTextEditor = mockTextEditor;

      const selectionEvent: vscode.TextEditorSelectionChangeEvent = {
        textEditor: backgroundEditor, // Event from non-active editor
        selections: [],
        kind: vscode.TextEditorSelectionChangeKind.Mouse,
      };

      selectionChangeCallback(selectionEvent);
      await vi.runAllTimersAsync();

      // Should NOT send visit event since the editor is not active
      expect(mockThorgServerClient.enqueueVisitEventByNotePath).not.toHaveBeenCalled();
    });

    it('should ignore visible ranges events from non-active editors', async () => {
      // Create a different editor that is NOT the active one
      const backgroundDocument = {
        uri: { fsPath: '/workspace/notes/background-note.md' },
      } as vscode.TextDocument;

      const backgroundEditor = {
        document: backgroundDocument,
      } as vscode.TextEditor;

      // Keep mockTextEditor as active, but fire event for backgroundEditor
      (vscode.window as any).activeTextEditor = mockTextEditor;

      const visibleRangesEvent: vscode.TextEditorVisibleRangesChangeEvent = {
        textEditor: backgroundEditor, // Event from non-active editor
        visibleRanges: [],
      };

      visibleRangesChangeCallback(visibleRangesEvent);
      await vi.runAllTimersAsync();

      // Should NOT send visit event since the editor is not active
      expect(mockThorgServerClient.enqueueVisitEventByNotePath).not.toHaveBeenCalled();
    });
  });
});
