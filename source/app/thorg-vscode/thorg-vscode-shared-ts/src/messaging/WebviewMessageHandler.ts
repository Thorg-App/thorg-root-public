import { WebviewToExtensionMessage } from '../messages';
import { Disposable } from '@thorg/core-shared';

/**
 * Interface for handling messages on the webview side.
 * Provides type-safe messaging for sending messages to the VSCode extension.
 *
 * NOTE: Extension-to-Webview messaging is intentionally disabled.
 * Focus information flows via SSE (Server-Sent Events) instead.
 *
 * **Resource Management:**
 * This handler manages DOM event subscriptions.
 * Call `dispose()` to:
 * - Remove DOM event listeners (window 'message' events)
 * - Clean up VSCode API references
 * - Prevent memory leaks when webview is destroyed or navigated away
 */
export interface WebviewMessageHandler extends Disposable {
  /**
   * Initialize the message handler with VSCode API
   * @param vscodeApi The VSCode API instance from acquireVsCodeApi()
   */
  initialize(vscodeApi: WebviewApi<unknown>): void;

  /**
   * Send a message to the extension
   */
  send<T extends WebviewToExtensionMessage>(message: T): void;
}

// Re-export shared types
export type { MessageListener } from './ExtensionMessageHandler';

// VSCode Webview API type (minimal definition to avoid dependency)
export interface WebviewApi<T> {
  postMessage(message: unknown): void;
  getState(): T | undefined;
  setState(state: T): void;
}
