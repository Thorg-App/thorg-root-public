import { LogEntry, LogSink } from '@thorg/core-shared';
import { LogMessage } from '../messages/types';
import { enrichMessage } from '../messages/validators';
import { WebviewApi } from '../messaging/WebviewMessageHandler';

/**
 * LogSink that sends log entries to the VSCode extension via the webview API.
 * This allows webview logs to be routed to the extension's output channel and log files.
 *
 * **Important:** This class directly uses `WebviewApi<unknown>` instead of `WebviewMessageHandler`
 * to avoid a circular dependency (WebviewMessageHandler requires OutFactory for its constructor).
 */
export class WebviewLogSink implements LogSink {
  constructor(private readonly vscodeApi: WebviewApi<unknown>) {}

  async logImpl(logEntry: LogEntry): Promise<void> {
    try {
      const logMessage: LogMessage = {
        type: 'log',
        logEntry,
      };
      this.vscodeApi.postMessage(enrichMessage(logMessage));
    } catch (error: unknown) {
      // Fallback to console.error if postMessage fails.
      // This is a defensive measure - postMessage should not throw in normal conditions.
      console.error('[WebviewLogSink] Failed to send log message to extension:', error);
    }
  }
}
