import * as vscode from 'vscode';
import {
  Out,
  OutFactory,
  ThorgClientProvider,
  Val,
  ValError,
  ValType,
  WikiLinkCompletionItem,
} from '@thorg/core-shared';

/**
 * Regex to extract wiki-link query from line prefix.
 *
 * Matches `[[` followed by any characters except `]`, capturing the query.
 * Examples:
 * - `[[` -> query = ``
 * - `[[aut` -> query = `aut`
 * - `[[some text` -> query = `some text`
 * - `text [[nested` -> query = `nested`
 * - `[[closed]]more` -> no match (closing brackets present)
 */
const WIKI_LINK_QUERY_REGEX = /\[\[([^\]]*?)$/;


/**
 *  See {@link WikiLinkCompletionProvider}
 *
 * this is here for navigation. */
class WikiAutoCompleteProvider {
}

/**
 * [Wiki Auto Complete Provider](thorg://notes/06ccdjvniwik49o0mqikqo0y9)
 *
 * VSCode completion provider for wiki-link auto-completion.
 *
 * Triggers when the user types `[[` in a markdown file and invokes
 * CTRL+space (or when triggered by the `[` character).
 *
 * Returns note suggestions from the server, ordered by relevance.
 *
 * @AnchorPoint("anchor_point.aOaZZAKuKeMB2bKCxvH2kHud.E")
 */
export class WikiLinkCompletionProvider implements vscode.CompletionItemProvider {
  private readonly out: Out;

  constructor(
    private readonly thorgClientProvider: ThorgClientProvider,
    outFactory: OutFactory
  ) {
    this.out = outFactory.getOutForClass('WikiLinkCompletionProvider');
  }

  async provideCompletionItems(
    document: vscode.TextDocument,
    position: vscode.Position,
    _token: vscode.CancellationToken,
    _context: vscode.CompletionContext
  ): Promise<vscode.CompletionItem[] | undefined> {
    // Extract query from wiki-link context
    const query = this.extractWikiLinkQuery(document, position);
    if (query === undefined) {
      // Not in wiki-link context - let other providers handle
      return undefined;
    }

    // Check server availability
    if (!this.thorgClientProvider.isClientReady()) {
      this.out.debugNoWaiting('server_not_ready_for_wiki_link_completion');
      return [];
    }

    try {
      const client = this.thorgClientProvider.getClientOrThrow();
      const response = await client.activeMarkdownEditorClient.getWikiLinkAutoCompletions({
        query: query,
        maxResults: 20,
      });

      this.out.debugNoWaiting(
        'wiki_link_completions_received',
        new Val(response.items.length, ValType.COUNT, 'items_count'),
        new Val(query, ValType.SEARCH_QUERY, 'query')
      );

      return response.items.map((item, index) => this.toCompletionItem(item, index));
    } catch (error: unknown) {
      // Log error but don't throw - completion providers should never throw
      this.out.warnNoWaiting(
        'wiki_link_completion_failed',
        new ValError(error)
      );
      return [];
    }
  }

  /**
   * Extracts the wiki-link query from the current line.
   *
   * @returns The query string if in wiki-link context, undefined otherwise
   */
  extractWikiLinkQuery(
    document: vscode.TextDocument,
    position: vscode.Position
  ): string | undefined {
    const linePrefix = document.lineAt(position).text.substring(0, position.character);
    const match = linePrefix.match(WIKI_LINK_QUERY_REGEX);
    return match ? match[1] : undefined;
  }

  /**
   * Converts a server completion item to a VSCode completion item.
   */
  private toCompletionItem(item: WikiLinkCompletionItem, index: number): vscode.CompletionItem {
    const completion = new vscode.CompletionItem(
      item.noteName,
      vscode.CompletionItemKind.Reference
    );

    // Vault for disambiguation
    completion.detail = item.vaultName;

    // Title as documentation (if different from name)
    if (item.noteTitle !== item.noteName) {
      completion.documentation = new vscode.MarkdownString(item.noteTitle);
    }

    // Insert just the note name (user types closing ]])
    completion.insertText = item.noteName;

    // Preserve server ordering with '!' prefix to appear above other providers
    completion.sortText = '!' + String(index).padStart(4, '0');

    return completion;
  }
}

// Export query extraction for testing
export { WIKI_LINK_QUERY_REGEX };
