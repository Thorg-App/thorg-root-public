import { WebviewToExtensionMessage, UnsubscribeFunction, WebviewToExtensionMessageType, isWebviewToExtensionMessage } from '../../messages';
import { parseMessage } from '../../messages/validators';
import { Out, OutFactory, ValError } from '@thorg/core-shared';
import { ExtensionMessageHandler, MessageListener, WebviewInterface } from '../ExtensionMessageHandler';

/**
 * Implementation of extension-side message handler for VSCode extension.
 * Handles incoming messages from webviews.
 *
 * NOTE: Extension-to-Webview messaging (send) is intentionally disabled.
 * Focus information flows via SSE (Server-Sent Events) instead.
 */
export class ExtensionMessageHandlerImpl implements ExtensionMessageHandler {
  /**
   * Map of message type -> set of listeners for that type.
   * Key: WebviewToExtensionMessageType (e.g., 'log')
   * Value: Set of listeners that handle messages of that type
   */
  private listeners: Map<WebviewToExtensionMessageType, Set<MessageListener<any>>> = new Map();
  private out: Out;
  /**
   * VSCode webview message subscription that needs to be disposed
   */
  private messageSubscription: { dispose(): void } | null = null;

  constructor(
    webview: WebviewInterface,
    outFactory: OutFactory
  ) {
    this.out = outFactory.getOutForClass('ExtensionMessageHandlerImpl');
    // Set up message listener from webview and store subscription for cleanup
    this.messageSubscription = webview.onDidReceiveMessage(this.handleMessage.bind(this));
  }

  /**
   * Subscribe to messages from webview
   * @param type The message type to listen for
   * @param listener The callback function to handle messages
   * @returns An unsubscribe function to stop listening
   */
  on<T extends WebviewToExtensionMessage['type']>(
    type: T,
    listener: MessageListener<Extract<WebviewToExtensionMessage, { type: T }>>
  ): UnsubscribeFunction {
    if (!this.listeners.has(type)) {
      this.listeners.set(type, new Set());
    }

    this.listeners.get(type)!.add(listener);

    // Return unsubscribe function
    return () => {
      const listeners = this.listeners.get(type);
      if (listeners) {
        listeners.delete(listener);
        if (listeners.size === 0) {
          this.listeners.delete(type);
        }
      }
    };
  }

  /**
   * Handle incoming messages from webview
   */
  private handleMessage(message: unknown): void {
    const parsedMessage = parseMessage(message);
    if (!parsedMessage) {
      return;
    }

    // Notify listeners (only handle messages from webview to extension)
    if (isWebviewToExtensionMessage(parsedMessage)) {
      const listeners = this.listeners.get(parsedMessage.type);
      if (listeners) {
        listeners.forEach((listener) => {
          try {
            // Type is now properly validated, safe to pass without 'as any'
            listener(parsedMessage);
          } catch (error) {
            this.out.errorNoWaiting(`Error in message listener for ${parsedMessage.type}`, new ValError(error));
          }
        });
      }
    }
    // Note: With ExtensionToWebviewMessage being `never`, we don't warn about
    // non-webview-to-extension messages since that direction is intentionally disabled.
  }

  /**
   * Clean up resources
   */
  dispose(): void {
    // Dispose of VSCode webview message subscription
    this.messageSubscription?.dispose();
    this.messageSubscription = null;
    this.listeners.clear();
  }
}

/**
 * Factory function to create ExtensionMessageHandler with parameter validation.
 */
export function createExtensionMessageHandler(webview: WebviewInterface, outFactory: OutFactory): ExtensionMessageHandler {
  if (!webview) {
    throw new Error('webview parameter is required');
  }
  if (!outFactory) {
    throw new Error('outFactory parameter is required');
  }

  return new ExtensionMessageHandlerImpl(webview, outFactory);
}
