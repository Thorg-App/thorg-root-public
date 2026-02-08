import { ThorgMessage } from './types';

/**
 * Basic validation for ThorgMessage structure.
 * For internal TypeScript code, compile-time types provide the main safety.
 */
export function isValidThorgMessage(message: unknown): message is ThorgMessage {
  if (!message || typeof message !== 'object') {
    return false;
  }

  const msg = message as Record<string, unknown>;

  // Must have a type field that is a string
  if (typeof msg.type !== 'string') {
    return false;
  }

  // For internal code, TypeScript ensures type correctness at compile time
  // Only 'log' messages are valid (Extension-to-Webview messaging is disabled)
  return msg.type === 'log';
}

/**
 * Parses a message from a raw object.
 * Since we're using compile-time types, this mainly serves as a runtime gateway.
 */
export function parseMessage(rawMessage: unknown): ThorgMessage | null {
  if (!isValidThorgMessage(rawMessage)) {
    return null;
  }

  return rawMessage;
}

// Constants for correlation ID generation
const CORRELATION_ID_LENGTH = 9;
const CORRELATION_ID_RADIX = 36;

/**
 * Creates a correlation ID for request/response patterns
 * Format: timestamp-randomString
 */
export function generateCorrelationId(): string {
  return `${Date.now()}-${Math.random().toString(CORRELATION_ID_RADIX).substr(2, CORRELATION_ID_LENGTH)}`;
}

/**
 * Adds timestamp and optional correlation ID to a message
 */
export function enrichMessage<T extends ThorgMessage>(message: T, correlationId?: string): T {
  return {
    ...message,
    timestamp: Date.now(),
    ...(correlationId && { correlationId }),
  };
}
