import { WebviewToExtensionMessage, UnsubscribeFunction, ThorgMessage } from '../messages';
import { Disposable } from '@thorg/core-shared';

/**
 * Interface for handling messages on the extension side.
 * Provides type-safe messaging for receiving messages from webviews.
 *
 * NOTE: Extension-to-Webview messaging is intentionally disabled.
 * Focus information flows via SSE (Server-Sent Events) instead.
 *
 * **Resource Management:**
 * This handler manages message listeners and VSCode webview message subscriptions.
 * Call `dispose()` to:
 * - Clear all registered message listeners
 * - Clean up internal state to prevent memory leaks
 * - Ensure proper cleanup when the extension or webview is disposed
 */
export interface ExtensionMessageHandler extends Disposable {
  /**
   * Subscribe to messages from webview
   * @param type The message type to listen for
   * @param listener The callback function to handle messages
   * @returns An unsubscribe function to stop listening
   */
  on<T extends WebviewToExtensionMessage['type']>(
    type: T,
    listener: MessageListener<Extract<WebviewToExtensionMessage, { type: T }>>
  ): UnsubscribeFunction;
}

// Types

export type MessageListener<T extends ThorgMessage> = (message: T) => void;

// VSCode Webview interface (minimal definition to avoid dependency)
export interface WebviewInterface {
  postMessage(message: unknown): void;
  onDidReceiveMessage(listener: (message: unknown) => void): { dispose(): void };
}
