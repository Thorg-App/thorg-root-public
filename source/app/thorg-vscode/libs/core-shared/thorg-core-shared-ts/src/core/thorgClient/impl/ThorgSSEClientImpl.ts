import { ThorgSSEClient, SseEventHandlers, SseConnection, SseConnectionOptions } from '../ThorgSSEClient';
import { createSseConnection } from '../sse/sseEventWiring';
import { ServerBaseUrl } from '../../util';
import { OutFactory } from '../../logging';

/** SSE endpoint paths. */
export const SSE_STREAM_PATHS = {
  MAIN_WEBVIEW: '/vsc/sse/per-view/thorg-main-webview',
  EXT_HOST: '/vsc/sse/per-view/thorg-ext-host',
} as const;

export type SseStreamPath = (typeof SSE_STREAM_PATHS)[keyof typeof SSE_STREAM_PATHS];

/**
 * Implementation of ThorgSSEClient using browser EventSource.
 */
export class ThorgSSEClientImpl implements ThorgSSEClient {
  readonly baseUrl: ServerBaseUrl;
  private readonly outFactory: OutFactory;

  constructor(baseUrl: ServerBaseUrl, outFactory: OutFactory) {
    this.baseUrl = baseUrl;
    this.outFactory = outFactory;
  }

  /**
   * Connect to an SSE stream at the specified path.
   *
   * @param streamPath - The SSE endpoint path (e.g., SSE_STREAM_PATHS.MAIN_WEBVIEW)
   * @param handlers - Event handlers for each SSE event type
   * @param options - Optional connection lifecycle callbacks
   * @returns Connection handle for closing the connection
   */
  connectToStream(streamPath: string, handlers: SseEventHandlers, options?: SseConnectionOptions): SseConnection {
    return createSseConnection(this.baseUrl, streamPath, handlers, this.outFactory, options);
  }

  connectToMainWebviewStream(handlers: SseEventHandlers, options?: SseConnectionOptions): SseConnection {
    return this.connectToStream(SSE_STREAM_PATHS.MAIN_WEBVIEW, handlers, options);
  }

  connectToExtHostStream(handlers: SseEventHandlers, options?: SseConnectionOptions): SseConnection {
    return this.connectToStream(SSE_STREAM_PATHS.EXT_HOST, handlers, options);
  }
}
