import { com } from '@thorg/kotlin-core-shared';

type MarkdownNativeEditorChangeApiRequest =
  com.thorg.core.shared.vsc.MarkdownNativeEditorChangeApiRequest;
type MarkdownThorgWYSIWYGEditorChangeApiRequest =
  com.thorg.core.shared.vsc.MarkdownThorgWYSIWYGEditorChangeApiRequest;
type NativeEditorChangeApiResponse =
  com.thorg.core.shared.vsc.NativeEditorChangeApiResponse;
type WebviewEditorChangeApiResponse =
  com.thorg.core.shared.vsc.WebviewEditorChangeApiResponse;

// Wiki-link auto-completion types (TypeScript interfaces matching Kotlin structure)

/**
 * Request for wiki-link auto-completion.
 * Matches Kotlin `WikiLinkAutoCompleteApiRequest`.
 */
export interface WikiLinkAutoCompleteApiRequest {
  /** The search query string (can be empty for recently visited notes) */
  query: string;
  /** Maximum number of results to return */
  maxResults: number;
}

/**
 * Response for wiki-link auto-completion.
 * Matches Kotlin `WikiLinkAutoCompleteApiResponse`.
 */
export interface WikiLinkAutoCompleteApiResponse {
  /** Completion suggestions ordered by relevance */
  items: WikiLinkCompletionItem[];
}

/**
 * A single wiki-link auto-completion suggestion.
 * Matches Kotlin `WikiLinkCompletionItem`.
 */
export interface WikiLinkCompletionItem {
  /** Note name (original case) */
  noteName: string;
  /** Unique note identifier */
  noteId: string;
  /** Note title (from frontmatter) */
  noteTitle: string;
  /** Name of the vault containing this note */
  vaultName: string;
  /** Absolute path to the vault directory */
  vaultPath: string;
}

/**
 * Client interface for active markdown editor operations.
 *
 * Handles bidirectional sync between native VSCode editor and WYSIWYG webview,
 * as well as wiki-link auto-completion. The server acts as the single source
 * of truth for markdown content.
 *
 * Two sync endpoints exist because:
 * - Native changes: VSCode already writes to disk; server just broadcasts to webview
 * - Webview changes: Server writes to disk AND broadcasts to extension host
 *
 * The two sync endpoints accept different request formats:
 * - Native: sends complete document content (including frontmatter)
 * - WYSIWYG: sends pre-split content (markdown body + frontmatter JSON)
 *
 * Access via {@link ThorgServerClient.activeMarkdownEditorClient}.
 */
export interface MarkdownEditorThorgServerClient {
  /**
   * Send a markdown change originating from the native VSCode text editor.
   *
   * The server will parse the full document to extract frontmatter and markdown body,
   * then broadcast an SSE event to the MAIN_WEBVIEW stream so the webview can update
   * its WYSIWYG representation.
   *
   * @param request - The request containing full document content
   * @returns Response with NativeEditorChangeStatus (PROCESSED, DROPPED_AS_ECHO, VALIDATION_ERROR, MALFORMED, FRONTMATTER_NOT_PRESENT, FRONTMATTER_MISSING_ID)
   */
  sendChangeFromNative(
    request: MarkdownNativeEditorChangeApiRequest
  ): Promise<NativeEditorChangeApiResponse>;

  /**
   * Send a markdown change originating from the webview WYSIWYG editor.
   *
   * The server will process the change and broadcast an SSE event to the
   * EXT_HOST stream so the extension can update the native text document.
   *
   * @param request - The request containing markdown body and frontmatter JSON
   * @returns Response with WebviewEditorChangeStatus (PROCESSED, DROPPED_AS_ECHO, VALIDATION_ERROR)
   */
  sendChangeFromWebview(
    request: MarkdownThorgWYSIWYGEditorChangeApiRequest
  ): Promise<WebviewEditorChangeApiResponse>;

  /**
   * Get wiki-link auto-completion suggestions.
   *
   * Called when the user triggers completion in a wiki-link context
   * (e.g., after typing `[[` in a markdown editor).
   *
   * @param request - The request containing query and maxResults
   * @returns Response with completion items ordered by relevance
   */
  getWikiLinkAutoCompletions(
    request: WikiLinkAutoCompleteApiRequest
  ): Promise<WikiLinkAutoCompleteApiResponse>;
}

// Re-export types for consumers
export type {
  MarkdownNativeEditorChangeApiRequest,
  MarkdownThorgWYSIWYGEditorChangeApiRequest,
  NativeEditorChangeApiResponse,
  WebviewEditorChangeApiResponse,
};
