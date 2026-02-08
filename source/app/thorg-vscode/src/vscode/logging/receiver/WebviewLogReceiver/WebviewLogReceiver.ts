import { Disposable, LogSink } from '@thorg/core-shared';
import { ExtensionMessageHandler, LogMessage, UnsubscribeFunction } from '@thorg/vscode-shared';

/**
 * Receives log messages from the webview and forwards them to the extension's logging infrastructure.
 *
 * This bridges the webview's logging (which cannot directly access VSCode APIs) to the
 * extension's output channel and rotating log files.
 */
export class WebviewLogReceiver implements Disposable {
  private readonly unsubscribe: UnsubscribeFunction;

  constructor(
    extensionMessageHandler: ExtensionMessageHandler,
    private readonly logSink: LogSink,
  ) {
    this.unsubscribe = extensionMessageHandler.on('log', this.handleLog.bind(this));
  }

  private handleLog(message: LogMessage): void {
    // Fire-and-forget: we don't await the result.
    // The logSink is wrapped in NoThrowLogSinkDecorator so errors won't propagate.
    void this.logSink.logImpl(message.logEntry);
  }

  dispose(): void {
    this.unsubscribe();
  }
}
