import {
  SseEventHandlers,
  SseConnection,
  SseEventTypeValues,
  SseConnectionOptions,
  NoteInFocusSseEvent,
  SseIntegTestEvent,
  MarkdownContentChangedSseEvent,
} from '../ThorgSSEClient';
import { ServerBaseUrl } from '../../util';
import { Val, ValType, ValError, OutFactory, Out } from '../../logging';

/**
 * Event payload type for SSE error events.
 * Mirrors the shape from Kotlin's SseErrorEvent but defined here to avoid Kotlin import.
 */
interface SseErrorEvent {
  readonly eventId: string;
  readonly timestampEventCreatedMillis: number;
  readonly eventType: string;
  readonly errorCode: string;
  readonly errorMessage: string;
}

const MAX_PAYLOAD_LOG_LENGTH = 200;

/**
 * Truncates large payloads for debug logging to prevent console flooding.
 *
 * @param data - The raw event data to potentially truncate
 * @returns Truncated string with length indicator if truncated
 */
function truncateForLog(data: string): string {
  if (data.length <= MAX_PAYLOAD_LOG_LENGTH) {
    return data;
  }
  return `${data.slice(0, MAX_PAYLOAD_LOG_LENGTH)}... [truncated, total ${data.length} chars]`;
}

type LogLevel = 'debug' | 'info' | 'warn';

/**
 * Configuration for registering a typed SSE event listener.
 */
interface SseEventRegistration<TEvent> {
  /** The SSE event type name to listen for */
  readonly eventType: string;
  /** Human-readable description for log messages */
  readonly eventDescription: string;
  /** Log level for the "received" message */
  readonly logLevel: LogLevel;
  /** Handler to invoke with the parsed event (optional - some events just log) */
  readonly onEvent?: (event: TEvent) => void;
  /**
   * Custom log values function. By default, logs eventType and truncated data.
   * Override to log parsed event or other custom values.
   */
  readonly getLogValues?: (msg: MessageEvent, parsedEvent: TEvent) => Val[];
}

/**
 * Registers an SSE event listener with standardized logging and error handling.
 *
 * This DRYs up the common pattern: addEventListener -> log -> parse -> invoke handler -> catch.
 */
function registerSseEvent<TEvent>(
  eventSource: EventSource,
  out: Out,
  config: SseEventRegistration<TEvent>
): void {
  eventSource.addEventListener(config.eventType, (msg: MessageEvent) => {
    try {
      const event = JSON.parse(msg.data) as TEvent;

      const logValues = config.getLogValues
        ? config.getLogValues(msg, event)
        : [
            new Val(config.eventType, ValType.SSE_EVENT_TYPE),
            new Val(truncateForLog(msg.data), ValType.SSE_EVENT_DATA),
          ];

      logByLevel(out, config.logLevel, config.eventDescription, logValues);
      config.onEvent?.(event);
    } catch (parseError) {
      out.errorNoWaiting(`Failed to parse ${config.eventType} event`, new ValError(parseError));
    }
  });
}

function logByLevel(out: Out, level: LogLevel, message: string, values: Val[]): void {
  switch (level) {
    case 'debug':
      out.debugNoWaiting(message, ...values);
      break;
    case 'info':
      out.infoNoWaiting(message, ...values);
      break;
    case 'warn':
      out.warnNoWaiting(message, ...values);
      break;
  }
}

/**
 * Creates an SSE connection with type-safe event dispatch.
 *
 * IMPORTANT: The server sends **named events** using the SSE `event:` field.
 * Named events require `addEventListener(eventName, ...)` - they do NOT
 * fire the generic `onmessage` handler. This is a key SSE protocol detail.
 *
 * @param baseUrl - Server base URL
 * @param streamPath - Relative path to the SSE endpoint
 * @param handlers - Event handlers for each event type
 * @param outFactory - Factory for creating logger instance
 * @param options - Optional connection lifecycle callbacks
 * @returns Connection handle for closing
 */
export function createSseConnection(
  baseUrl: ServerBaseUrl,
  streamPath: string,
  handlers: SseEventHandlers,
  outFactory: OutFactory,
  options?: SseConnectionOptions
): SseConnection {
  const out = outFactory.getOutForClass('[sseEventWiring]');

  // Remove trailing slash from baseUrl to avoid double slashes
  const normalizedBaseUrl = baseUrl.endsWith('/') ? baseUrl.slice(0, -1) : baseUrl;
  const url = `${normalizedBaseUrl}${streamPath}`;
  out.debugNoWaiting('Creating EventSource connection', new Val(url, ValType.SSE_URL));
  const eventSource = new EventSource(url);

  // Log readyState for debugging
  out.debugNoWaiting(
    'Initial readyState (0=CONNECTING, 1=OPEN, 2=CLOSED)',
    new Val(eventSource.readyState, ValType.SSE_READY_STATE)
  );

  eventSource.onopen = () => {
    out.debugNoWaiting('EventSource connection opened', new Val(eventSource.readyState, ValType.SSE_READY_STATE));
  };

  // DEBUG: Listen to ALL messages (unnamed events) to see if anything comes through
  eventSource.onmessage = (msg: MessageEvent) => {
    out.debugNoWaiting('Received UNNAMED message (onmessage)', new Val(truncateForLog(msg.data), ValType.SSE_EVENT_DATA));
  };

  // Register typed SSE event listeners
  registerSseEvent<NoteInFocusSseEvent>(eventSource, out, {
    eventType: SseEventTypeValues.NOTE_IN_FOCUS,
    eventDescription: 'Received noteInFocus event',
    logLevel: 'debug',
    onEvent: (event) => handlers[SseEventTypeValues.NOTE_IN_FOCUS]?.(event),
  });

  registerSseEvent<SseIntegTestEvent>(eventSource, out, {
    eventType: SseEventTypeValues.SSE_INTEG_TEST_EVENT,
    eventDescription: 'Received sseIntegTestEvent event',
    logLevel: 'debug',
    onEvent: (event) => handlers[SseEventTypeValues.SSE_INTEG_TEST_EVENT]?.(event),
  });

  registerSseEvent<MarkdownContentChangedSseEvent>(eventSource, out, {
    eventType: SseEventTypeValues.MARKDOWN_CONTENT_CHANGED,
    eventDescription: 'Received markdownContentChanged event',
    logLevel: 'debug',
    onEvent: (event) => handlers[SseEventTypeValues.MARKDOWN_CONTENT_CHANGED]?.(event),
  });

  registerSseEvent<SseErrorEvent>(eventSource, out, {
    eventType: SseEventTypeValues.ERROR,
    eventDescription: 'Server error event received',
    logLevel: 'warn',
    // ERROR events log the parsed event object instead of truncated raw data
    getLogValues: (_msg, parsedEvent) => [
      new Val(SseEventTypeValues.ERROR, ValType.SSE_EVENT_TYPE),
      new Val(parsedEvent, ValType.SSE_EVENT_DATA),
    ],
    // No handler - just logs the error
  });

  registerSseEvent<unknown>(eventSource, out, {
    eventType: SseEventTypeValues.CONNECTED,
    eventDescription: 'Connection confirmed, stream subscription ready',
    logLevel: 'info',
    onEvent: () => options?.onConnected?.(),
  });

  // Handle connection-level errors (network issues, etc.)
  eventSource.onerror = (error: Event) => {
    // EventSource auto-reconnects on error.
    // Log but don't throw - connection will retry automatically.
    out.errorNoWaiting('Connection error', new Val(eventSource.readyState, ValType.SSE_READY_STATE));
  };

  return {
    close: () => {
      out.debugNoWaiting('Closing EventSource connection');
      eventSource.close();
    },
  };
}
