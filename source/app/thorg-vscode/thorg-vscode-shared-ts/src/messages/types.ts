import { LogEntry } from '@thorg/core-shared';
import { MessageType } from './MessageType';

/**
 * Base message interface for all messages between VSCode extension and webviews.
 * Uses discriminated union pattern for type safety.
 */
export interface BaseMessage {
  type: MessageType;
  timestamp?: number;
  correlationId?: string;
}

/**
 * Messages sent from VSCode extension to webview.
 * Intentionally `never` - Extension-to-Webview messaging is disabled.
 * Focus information flows via SSE (Server-Sent Events) instead.
 */
export type ExtensionToWebviewMessage = never;

/**
 * Messages sent from webview to VSCode extension
 */
export type WebviewToExtensionMessage = LogMessage;

/**
 * Union of all message types
 */
export type ThorgMessage = WebviewToExtensionMessage;

// Webview -> Extension Messages

/**
 * Message carrying a full LogEntry from webview to extension.
 * The LogEntry contains all metadata (origin, sequence number, timestamp, class name).
 */
export interface LogMessage extends BaseMessage {
  type: 'log';
  logEntry: LogEntry;
}

// Utility types

/**
 * Function interface for unsubscribing from message listeners.
 * Makes the return type of listener registration methods explicit.
 */
export interface UnsubscribeFunction {
  (): void;
}

// Simplified type guards using string literal types

/**
 * Type guard for Extension-to-Webview messages.
 * Always returns false since ExtensionToWebviewMessage is `never`.
 * Kept to document that Extension-to-Webview direction is intentionally disabled.
 */
export function isExtensionToWebviewMessage(_message: ThorgMessage): _message is ExtensionToWebviewMessage {
  return false;
}

export function isWebviewToExtensionMessage(message: ThorgMessage): message is WebviewToExtensionMessage {
  return message.type === 'log';
}
