import { describe, it, expect, beforeEach, afterEach, vi } from 'vitest';
import * as vscode from 'vscode';
import {
  ActiveMarkdownNativeEditorChangeListener,
  DEBOUNCE_DELAY_MS,
} from './ActiveMarkdownNativeEditorChangeListener';
import { ActiveMarkdownNativeEditorChangeHandler } from './ActiveMarkdownNativeEditorChangeHandler';
import { OutFactory, Out } from '@thorg/core-shared';

/** Creates a mock markdown document for testing. */
function createMockMarkdownDocument(
  filePath: string,
  content: string
): vscode.TextDocument {
  return {
    uri: { fsPath: filePath },
    getText: vi.fn().mockReturnValue(content),
  } as unknown as vscode.TextDocument;
}

/** Creates a mock text editor with the given document. */
function createMockTextEditor(document: vscode.TextDocument): vscode.TextEditor {
  return { document } as vscode.TextEditor;
}

/** Sets up the active editor with a markdown document. */
function setupActiveMarkdownEditor(
  filePath: string,
  content: string
): { document: vscode.TextDocument; editor: vscode.TextEditor } {
  const document = createMockMarkdownDocument(filePath, content);
  const editor = createMockTextEditor(document);
  (vscode.window as any).activeTextEditor = editor;
  return { document, editor };
}

vi.mock('vscode', () => ({
  workspace: {
    onDidChangeTextDocument: vi.fn(),
  },
  window: {
    onDidChangeActiveTextEditor: vi.fn(),
    activeTextEditor: undefined as vscode.TextEditor | undefined,
  },
}));

describe('ActiveMarkdownNativeEditorChangeListener', () => {
  let listener: ActiveMarkdownNativeEditorChangeListener;
  let mockHandler: ActiveMarkdownNativeEditorChangeHandler;
  let mockOutFactory: OutFactory;
  let mockOut: Out;

  let documentChangeCallback: (event: vscode.TextDocumentChangeEvent) => void;
  let editorChangeCallback: () => void;
  let mockDocumentChangeSubscription: vscode.Disposable;
  let mockEditorChangeSubscription: vscode.Disposable;

  beforeEach(() => {
    vi.clearAllMocks();
    vi.useFakeTimers();

    // Setup mock Out
    mockOut = {
      debugNoWaiting: vi.fn(),
      errorNoWaiting: vi.fn(),
    } as unknown as Out;

    mockOutFactory = {
      getOutForClass: vi.fn().mockReturnValue(mockOut),
    } as unknown as OutFactory;

    // Setup mock handler
    mockHandler = {
      handlerName: 'MockHandler',
      handleChange: vi.fn().mockResolvedValue(undefined),
      dispose: vi.fn(),
    };

    // Setup mock subscriptions
    mockDocumentChangeSubscription = { dispose: vi.fn() };
    mockEditorChangeSubscription = { dispose: vi.fn() };

    (vscode.workspace.onDidChangeTextDocument as any).mockImplementation(
      (callback: (event: vscode.TextDocumentChangeEvent) => void) => {
        documentChangeCallback = callback;
        return mockDocumentChangeSubscription;
      }
    );

    (vscode.window.onDidChangeActiveTextEditor as any).mockImplementation(
      (callback: () => void) => {
        editorChangeCallback = callback;
        return mockEditorChangeSubscription;
      }
    );

    // Reset active editor
    (vscode.window as any).activeTextEditor = undefined;

    listener = new ActiveMarkdownNativeEditorChangeListener(mockHandler, mockOutFactory);
  });

  afterEach(() => {
    listener.dispose();
    vi.useRealTimers();
  });

  describe('constructor', () => {
    it('should initialize with correct out logger', () => {
      expect(mockOutFactory.getOutForClass).toHaveBeenCalledWith(
        'ActiveMarkdownNativeEditorChangeListener'
      );
    });

    it('should set up document change listener', () => {
      expect(vscode.workspace.onDidChangeTextDocument).toHaveBeenCalledTimes(1);
    });

    it('should set up active editor change listener', () => {
      expect(vscode.window.onDidChangeActiveTextEditor).toHaveBeenCalledTimes(1);
    });
  });

  describe('GIVEN a markdown document change in active editor', () => {
    let mockDocument: vscode.TextDocument;

    beforeEach(() => {
      const setup = setupActiveMarkdownEditor('/path/to/note.md', '# Test Content');
      mockDocument = setup.document;
    });

    describe('WHEN debounce timer expires', () => {
      it('THEN should call handler with correct parameters', async () => {
        const event = { document: mockDocument } as unknown as vscode.TextDocumentChangeEvent;

        documentChangeCallback(event);

        // Handler should not be called yet
        expect(mockHandler.handleChange).not.toHaveBeenCalled();

        // Advance time past debounce delay
        await vi.advanceTimersByTimeAsync(DEBOUNCE_DELAY_MS);

        expect(mockHandler.handleChange).toHaveBeenCalledTimes(1);
        expect(mockHandler.handleChange).toHaveBeenCalledWith(
          '/path/to/note.md',
          '# Test Content',
          expect.any(Number)
        );
      });
    });

    describe('WHEN multiple changes occur rapidly', () => {
      it('THEN should only call handler once with latest content', async () => {
        const PARTIAL_DELAY = DEBOUNCE_DELAY_MS / 3;

        // First change
        documentChangeCallback({ document: mockDocument } as unknown as vscode.TextDocumentChangeEvent);

        // Wait partial time (less than debounce)
        await vi.advanceTimersByTimeAsync(PARTIAL_DELAY);

        // Update the mock to return different content for subsequent call
        (mockDocument.getText as ReturnType<typeof vi.fn>).mockReturnValue('# Updated Content');

        // Second change (same document, different content)
        documentChangeCallback({ document: mockDocument } as unknown as vscode.TextDocumentChangeEvent);

        // Wait another partial time (still less than full debounce from second change)
        await vi.advanceTimersByTimeAsync(PARTIAL_DELAY);
        expect(mockHandler.handleChange).not.toHaveBeenCalled();

        // Wait remaining time to trigger debounce
        await vi.advanceTimersByTimeAsync(DEBOUNCE_DELAY_MS);

        expect(mockHandler.handleChange).toHaveBeenCalledTimes(1);
        expect(mockHandler.handleChange).toHaveBeenCalledWith(
          '/path/to/note.md',
          '# Updated Content',
          expect.any(Number)
        );
      });
    });
  });

  describe('GIVEN a non-markdown document change', () => {
    it('THEN should NOT call handler', async () => {
      // Note: Using createMockMarkdownDocument for non-md file - the function name
      // reflects structure (TextDocument), not file type
      const mockDocument = createMockMarkdownDocument('/path/to/file.ts', 'const x = 1;');
      const mockTextEditor = createMockTextEditor(mockDocument);
      (vscode.window as any).activeTextEditor = mockTextEditor;

      const event = { document: mockDocument } as unknown as vscode.TextDocumentChangeEvent;
      documentChangeCallback(event);

      await vi.advanceTimersByTimeAsync(DEBOUNCE_DELAY_MS);

      expect(mockHandler.handleChange).not.toHaveBeenCalled();
    });
  });

  describe('GIVEN a document change in non-active editor', () => {
    it('THEN should NOT call handler', async () => {
      // Set up active editor with one document
      setupActiveMarkdownEditor('/path/to/active.md', '# Active');

      // Create a different document that will receive the change event
      const backgroundDocument = createMockMarkdownDocument('/path/to/background.md', '# Background');

      // Change occurs in background document (not the active one)
      const event = { document: backgroundDocument } as unknown as vscode.TextDocumentChangeEvent;
      documentChangeCallback(event);

      await vi.advanceTimersByTimeAsync(DEBOUNCE_DELAY_MS);

      expect(mockHandler.handleChange).not.toHaveBeenCalled();
    });
  });

  describe('GIVEN a pending change WHEN active editor changes', () => {
    it('THEN should flush pending change immediately', async () => {
      const { document: mockDocument } = setupActiveMarkdownEditor(
        '/path/to/note.md',
        '# Test Content'
      );

      // Trigger change
      documentChangeCallback({ document: mockDocument } as unknown as vscode.TextDocumentChangeEvent);

      // Handler not called yet (debounce not expired)
      expect(mockHandler.handleChange).not.toHaveBeenCalled();

      // Trigger editor change (flush)
      editorChangeCallback();

      // Allow any pending promises to resolve
      await vi.advanceTimersByTimeAsync(0);

      // Handler should be called immediately
      expect(mockHandler.handleChange).toHaveBeenCalledTimes(1);
      expect(mockHandler.handleChange).toHaveBeenCalledWith(
        '/path/to/note.md',
        '# Test Content',
        expect.any(Number)
      );
    });
  });

  describe('dispose', () => {
    it('should dispose of all event subscriptions', () => {
      listener.dispose();

      expect(mockDocumentChangeSubscription.dispose).toHaveBeenCalledTimes(1);
      expect(mockEditorChangeSubscription.dispose).toHaveBeenCalledTimes(1);
    });

    it('should dispose handler', () => {
      listener.dispose();

      expect(mockHandler.dispose).toHaveBeenCalledTimes(1);
    });

    it('should flush pending change before cleanup', async () => {
      const { document: mockDocument } = setupActiveMarkdownEditor(
        '/path/to/note.md',
        '# Test Content'
      );

      // Trigger change
      documentChangeCallback({ document: mockDocument } as unknown as vscode.TextDocumentChangeEvent);

      // Dispose (should flush)
      listener.dispose();

      // Allow any pending promises to resolve
      await vi.advanceTimersByTimeAsync(0);

      expect(mockHandler.handleChange).toHaveBeenCalledTimes(1);
    });

    it('should be safe to call dispose multiple times', () => {
      expect(() => {
        listener.dispose();
        listener.dispose();
        listener.dispose();
      }).not.toThrow();
    });
  });
});
