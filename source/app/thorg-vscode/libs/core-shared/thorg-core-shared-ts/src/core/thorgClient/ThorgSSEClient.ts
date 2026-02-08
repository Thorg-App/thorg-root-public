import { com } from '@thorg/kotlin-core-shared';
import { ServerBaseUrl } from '../util';

type NoteInFocusSseEvent = com.thorg.core.shared.sse.NoteInFocusSseEvent;
type MarkdownContentChangedSseEvent = com.thorg.core.shared.sse.MarkdownContentChangedSseEvent;

/**
 * TypeScript literal types matching Kotlin SseEventTypes values.
 *
 * WHY DUPLICATED (DRY violation):
 * Kotlin/JS exports SseEventTypes constants as `string` type, not literal types.
 * TypeScript needs literal types (e.g., `'noteInFocus'` not `string`) for:
 * - Discriminated union narrowing
 * - Exhaustive switch checking
 * - Precise handler key types
 *
 * SYNC GUARANTEE: SseEventTypeValues.test.ts verifies these match Kotlin at runtime.
 *
 * @see com.thorg.core.shared.sse.SseEventTypes (Kotlin source of truth)
 */
export const SseEventTypeValues = {
  NOTE_IN_FOCUS: 'noteInFocus',
  ERROR: 'error',
  CONNECTED: 'connected',
  SSE_INTEG_TEST_EVENT: 'sseIntegTestEvent',
  MARKDOWN_CONTENT_CHANGED: 'markdownContentChanged',
} as const;

export type SseEventType = (typeof SseEventTypeValues)[keyof typeof SseEventTypeValues];

/**
 * SSE event for integration testing.
 *
 * Carries an arbitrary payload string that tests can set and verify.
 * Used by the SSE trigger endpoint to test event delivery without
 * depending on complex business logic.
 */
export interface SseIntegTestEvent {
  readonly eventId: { value: string };
  readonly timestampEventCreatedMillis: number;
  readonly eventType: string;
  readonly payload: string;
}

/**
 * Handler type contract for SSE events.
 * TypeScript enforces correct event type for each handler.
 *
 * Handlers are optional since not all consumers need all event types.
 * UPDATE THIS when adding new SSE event types.
 */
export type SseEventHandlers = {
  [SseEventTypeValues.NOTE_IN_FOCUS]?: (event: NoteInFocusSseEvent) => void;
  [SseEventTypeValues.SSE_INTEG_TEST_EVENT]?: (event: SseIntegTestEvent) => void;
  [SseEventTypeValues.MARKDOWN_CONTENT_CHANGED]?: (event: MarkdownContentChangedSseEvent) => void;
};

/**
 * Optional callbacks for SSE connection lifecycle.
 */
export interface SseConnectionOptions {
  /**
   * Called when the server's 'connected' event is received, indicating
   * the SSE subscription is fully wired up and ready to receive events.
   *
   * Callers should wait for this callback before triggering actions that
   * produce SSE events to avoid race conditions.
   */
  onConnected?: () => void;
}

/**
 * Connection handle returned by SSE client.
 * Allows caller to close the connection when done.
 */
export interface SseConnection {
  /** Close the SSE connection. Safe to call multiple times. */
  close(): void;
}

/**
 * Client interface for SSE (Server-Sent Events) communication.
 *
 * This is the push-based counterpart to ThorgServerClient (request/response).
 * Use ThorgServerClient for querying data, use ThorgSSEClient for receiving
 * real-time updates from the server.
 */
export interface ThorgSSEClient {
  /** The base URL this client connects to. */
  readonly baseUrl: ServerBaseUrl;

  /**
   * Connect to an SSE stream at the specified path.
   *
   * @param streamPath - The SSE endpoint path (e.g., SSE_STREAM_PATHS.MAIN_WEBVIEW)
   * @param handlers - Event handlers for each SSE event type
   * @param options - Optional connection lifecycle callbacks
   * @returns Connection handle for closing the connection
   */
  connectToStream(streamPath: string, handlers: SseEventHandlers, options?: SseConnectionOptions): SseConnection;

  /**
   * Connect to the main webview SSE stream.
   * Convenience method that calls connectToStream with the main webview path.
   *
   * @param handlers - Event handlers for each SSE event type
   * @param options - Optional connection lifecycle callbacks
   * @returns Connection handle for closing the connection
   */
  connectToMainWebviewStream(handlers: SseEventHandlers, options?: SseConnectionOptions): SseConnection;

  /**
   * Connect to the extension host SSE stream.
   * Used for receiving server-initiated events in the VSCode extension host.
   *
   * @param handlers - Event handlers for each SSE event type
   * @param options - Optional connection lifecycle callbacks
   * @returns Connection handle for closing the connection
   */
  connectToExtHostStream(handlers: SseEventHandlers, options?: SseConnectionOptions): SseConnection;
}

// Re-export Kotlin types for consumers
export type { NoteInFocusSseEvent, MarkdownContentChangedSseEvent };
