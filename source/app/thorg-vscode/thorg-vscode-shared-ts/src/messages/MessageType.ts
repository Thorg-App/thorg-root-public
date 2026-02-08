/**
 * Message types using string literal unions for compile-time type safety.
 *
 * This approach provides:
 * ✅ Full compile-time type safety - TypeScript catches typos and invalid values
 * ✅ IDE autocompletion - Suggests valid message types
 * ✅ Zero runtime overhead - Types are erased during compilation
 * ✅ Simple, idiomatic TypeScript - No objects or runtime validation needed
 */

// Extension to Webview message types
// Intentionally `never` - Extension-to-Webview messaging is disabled.
// Focus information flows via SSE (Server-Sent Events) instead.
export type ExtensionToWebviewMessageType = never;

// Webview to Extension message types
export type WebviewToExtensionMessageType = 'log';

// Combined message type union
export type MessageType = WebviewToExtensionMessageType;
