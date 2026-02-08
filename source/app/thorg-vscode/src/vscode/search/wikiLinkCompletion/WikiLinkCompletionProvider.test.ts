import { describe, it, expect, vi, beforeEach } from 'vitest';
import * as vscode from 'vscode';
import { WikiLinkCompletionProvider, WIKI_LINK_QUERY_REGEX } from './WikiLinkCompletionProvider';
import {
  NoOpOutFactory,
  ThorgClientProvider,
  WikiLinkCompletionItem,
} from '@thorg/core-shared';

describe('WikiLinkCompletionProvider', () => {
  describe('WIKI_LINK_QUERY_REGEX', () => {
    describe('GIVEN various line prefixes', () => {
      describe('WHEN extracting wiki-link query', () => {
        it('THEN "[[" returns empty string', () => {
          const match = '[['.match(WIKI_LINK_QUERY_REGEX);
          expect(match).not.toBeNull();
          expect(match![1]).toBe('');
        });

        it('THEN "[[query" returns "query"', () => {
          const match = '[[query'.match(WIKI_LINK_QUERY_REGEX);
          expect(match).not.toBeNull();
          expect(match![1]).toBe('query');
        });

        it('THEN "[[multi word query" returns "multi word query"', () => {
          const match = '[[multi word query'.match(WIKI_LINK_QUERY_REGEX);
          expect(match).not.toBeNull();
          expect(match![1]).toBe('multi word query');
        });

        it('THEN "text [[nested" returns "nested"', () => {
          const match = 'text [[nested'.match(WIKI_LINK_QUERY_REGEX);
          expect(match).not.toBeNull();
          expect(match![1]).toBe('nested');
        });

        it('THEN "[[closed]]more" returns undefined (no match)', () => {
          const match = '[[closed]]more'.match(WIKI_LINK_QUERY_REGEX);
          expect(match).toBeNull();
        });

        it('THEN "no brackets" returns undefined (no match)', () => {
          const match = 'no brackets'.match(WIKI_LINK_QUERY_REGEX);
          expect(match).toBeNull();
        });

        it('THEN "[single bracket" returns undefined (no match)', () => {
          const match = '[single bracket'.match(WIKI_LINK_QUERY_REGEX);
          expect(match).toBeNull();
        });

        it('THEN "[[with.dots.in.name" returns "with.dots.in.name"', () => {
          const match = '[[with.dots.in.name'.match(WIKI_LINK_QUERY_REGEX);
          expect(match).not.toBeNull();
          expect(match![1]).toBe('with.dots.in.name');
        });
      });
    });
  });

  describe('WikiLinkCompletionProvider', () => {
    let provider: WikiLinkCompletionProvider;
    let mockThorgClientProvider: ThorgClientProvider;
    let mockActiveMarkdownEditorClient: {
      getWikiLinkAutoCompletions: ReturnType<typeof vi.fn>;
    };
    let mockThorgClient: {
      activeMarkdownEditorClient: typeof mockActiveMarkdownEditorClient;
    };

    /**
     * Creates a minimal mock TextDocument with a single line of text.
     */
    const createMockDocument = (lineText: string): vscode.TextDocument => {
      return {
        lineAt: (_line: number) => ({
          text: lineText,
        }),
      } as unknown as vscode.TextDocument;
    };

    beforeEach(() => {
      mockActiveMarkdownEditorClient = {
        getWikiLinkAutoCompletions: vi.fn(),
      };

      mockThorgClient = {
        activeMarkdownEditorClient: mockActiveMarkdownEditorClient,
      };

      mockThorgClientProvider = {
        isClientReady: vi.fn().mockReturnValue(true),
        getClientOrThrow: vi.fn().mockReturnValue(mockThorgClient),
        getClient: vi.fn().mockResolvedValue(mockThorgClient),
        setServerClient: vi.fn(),
      } as unknown as ThorgClientProvider;

      provider = new WikiLinkCompletionProvider(
        mockThorgClientProvider,
        new NoOpOutFactory()
      );
    });

    describe('extractWikiLinkQuery', () => {

      it('GIVEN "[[query" at position 7 WHEN extracting THEN returns "query"', () => {
        const doc = createMockDocument('[[query');
        const position = new vscode.Position(0, 7);

        const result = provider.extractWikiLinkQuery(doc, position);

        expect(result).toBe('query');
      });

      it('GIVEN "[[" at position 2 WHEN extracting THEN returns empty string', () => {
        const doc = createMockDocument('[[');
        const position = new vscode.Position(0, 2);

        const result = provider.extractWikiLinkQuery(doc, position);

        expect(result).toBe('');
      });

      it('GIVEN "no brackets" WHEN extracting THEN returns undefined', () => {
        const doc = createMockDocument('no brackets');
        const position = new vscode.Position(0, 11);

        const result = provider.extractWikiLinkQuery(doc, position);

        expect(result).toBeUndefined();
      });
    });

    describe('provideCompletionItems', () => {
      const mockToken: vscode.CancellationToken = {
        isCancellationRequested: false,
        onCancellationRequested: vi.fn(),
      };

      const mockContext: vscode.CompletionContext = {
        triggerKind: vscode.CompletionTriggerKind.Invoke,
        triggerCharacter: undefined,
      };

      it('GIVEN not in wiki-link context WHEN providing completions THEN returns undefined', async () => {
        const doc = createMockDocument('no brackets here');
        const position = new vscode.Position(0, 16);

        const result = await provider.provideCompletionItems(doc, position, mockToken, mockContext);

        expect(result).toBeUndefined();
        expect(mockThorgClientProvider.isClientReady).not.toHaveBeenCalled();
      });

      it('GIVEN server not ready WHEN providing completions THEN returns empty array', async () => {
        const doc = createMockDocument('[[query');
        const position = new vscode.Position(0, 7);
        vi.mocked(mockThorgClientProvider.isClientReady).mockReturnValue(false);

        const result = await provider.provideCompletionItems(doc, position, mockToken, mockContext);

        expect(result).toEqual([]);
        expect(mockActiveMarkdownEditorClient.getWikiLinkAutoCompletions).not.toHaveBeenCalled();
      });

      it('GIVEN server ready and items returned WHEN providing completions THEN returns mapped items', async () => {
        const doc = createMockDocument('[[test');
        const position = new vscode.Position(0, 6);
        const serverItems: WikiLinkCompletionItem[] = [
          {
            noteName: 'test.note',
            noteId: 'id-1',
            noteTitle: 'Test Note Title',
            vaultName: 'my-vault',
            vaultPath: '/path/to/vault',
          },
          {
            noteName: 'test.another',
            noteId: 'id-2',
            noteTitle: 'test.another', // Same as name
            vaultName: 'other-vault',
            vaultPath: '/path/to/other',
          },
        ];

        vi.mocked(mockActiveMarkdownEditorClient.getWikiLinkAutoCompletions).mockResolvedValue({
          items: serverItems,
        });

        const result = await provider.provideCompletionItems(doc, position, mockToken, mockContext);

        expect(result).toHaveLength(2);

        // First item
        expect(result![0].label).toBe('test.note');
        expect(result![0].detail).toBe('my-vault');
        expect(result![0].documentation).toBeDefined();
        expect(result![0].insertText).toBe('test.note');
        expect(result![0].sortText).toBe('!0000');
        expect(result![0].kind).toBe(vscode.CompletionItemKind.Reference);

        // Second item - documentation not set because title === name
        expect(result![1].label).toBe('test.another');
        expect(result![1].detail).toBe('other-vault');
        expect(result![1].documentation).toBeUndefined();
        expect(result![1].sortText).toBe('!0001');
      });

      it('GIVEN server error WHEN providing completions THEN returns empty array', async () => {
        const doc = createMockDocument('[[test');
        const position = new vscode.Position(0, 6);

        vi.mocked(mockActiveMarkdownEditorClient.getWikiLinkAutoCompletions).mockRejectedValue(
          new Error('Network error')
        );

        const result = await provider.provideCompletionItems(doc, position, mockToken, mockContext);

        expect(result).toEqual([]);
      });

      it('GIVEN server returns empty items WHEN providing completions THEN returns empty array', async () => {
        const doc = createMockDocument('[[nonexistent');
        const position = new vscode.Position(0, 13);

        vi.mocked(mockActiveMarkdownEditorClient.getWikiLinkAutoCompletions).mockResolvedValue({
          items: [],
        });

        const result = await provider.provideCompletionItems(doc, position, mockToken, mockContext);

        expect(result).toEqual([]);
      });
    });
  });
});
