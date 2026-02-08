import { WebviewToExtensionMessage } from '../../messages';
import { enrichMessage } from '../../messages/validators';
import { Out, OutFactory } from '@thorg/core-shared';
import { WebviewMessageHandler, WebviewApi } from '../WebviewMessageHandler';

/**
 * Implementation of webview-side message handler for webviews.
 * Provides type-safe messaging for sending messages to the VSCode extension.
 *
 * NOTE: Extension-to-Webview messaging (on) is intentionally disabled.
 * Focus information flows via SSE (Server-Sent Events) instead.
 *
 * This class should be instantiated in the webview context where
 * acquireVsCodeApi() is available.
 */
export class WebviewMessageHandlerImpl implements WebviewMessageHandler {
  private vscode: WebviewApi<unknown> | null = null;
  private isInitialized = false;
  private out: Out;

  constructor(outFactory: OutFactory) {
    this.out = outFactory.getOutForClass('WebviewMessageHandlerImpl');
  }

  /**
   * Initialize the message handler with VSCode API
   * @param vscodeApi The VSCode API instance from acquireVsCodeApi()
   */
  initialize(vscodeApi: WebviewApi<unknown>): void {
    if (this.isInitialized) {
      this.out.warnNoWaiting('WebviewMessageHandlerImpl already initialized');
      return;
    }

    this.vscode = vscodeApi;
    this.isInitialized = true;
  }

  /**
   * Send a message to the extension
   */
  send<T extends WebviewToExtensionMessage>(message: T): void {
    if (!this.vscode) {
      throw new Error('WebviewMessageHandlerImpl not initialized. Call initialize() first.');
    }

    const enrichedMessage = enrichMessage(message);
    this.vscode.postMessage(enrichedMessage);
  }

  /**
   * Clean up resources
   */
  dispose(): void {
    this.vscode = null;
    this.isInitialized = false;
  }
}

/**
 * Factory function to create WebviewMessageHandler with OutFactory and parameter validation.
 */
export function createWebviewMessageHandler(outFactory: OutFactory): WebviewMessageHandler {
  if (!outFactory) {
    throw new Error('outFactory parameter is required');
  }
  return new WebviewMessageHandlerImpl(outFactory);
}
