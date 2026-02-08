import * as vscode from 'vscode';
import { Disposable, LogEntry, LogSink } from '@thorg/core-shared';

/**
 * [Logging with Output Channel](thorg://notes/bq68yycbjsaryfp4iaa3t45)
 *
 * LogSink implementation that writes to a Visual Studio Code Output Channel.
 *
 * @AnchorPoint("anchor_point.XLdfS5f47bsX6ygkPo3ruYj3")
 */
export class OutputChannelLogSink implements LogSink, Disposable {
  private readonly outputChannel: vscode.OutputChannel;

  /**
   * Constructs an OutputChannelLogSink instance.
   * @param outputChannel The VSCode OutputChannel to log to.
   */
  constructor(outputChannel: vscode.OutputChannel) {
    this.outputChannel = outputChannel;
  }

  /**
   * Implements the core logging logic for VSCode Output Channel.
   * Formats the LogEntry and appends it as a new line to the OutputChannel.
   *
   * @param logEntry The log entry to write.
   */
  async logImpl(logEntry: LogEntry): Promise<void> {
    this.outputChannel.appendLine(JSON.stringify(logEntry));
  }

  dispose(): void | Promise<void> {
    this.outputChannel.dispose();
  }
}
