import { LogFileBaseName, WinstonDailyRotatingFileSink, WinstonDailyRotatingFileSinkFactory } from '@thorg/core';
import {
  Out,
  OutFactory,
  LogEntryFactory,
  LogLevelProvider,
  OutGeneral,
  AggregateSink,
  LogSink,
  NoThrowLogSinkDecorator,
} from '@thorg/core-shared';
import { OutputChannelLogSink } from '../../sink/OutputChannelLogSink';
import { WorkspaceLogsDirectory } from '@thorg/core';

export class MainOutFactory implements OutFactory {
  private constructor(
    private readonly winstonDailyRotatingFileSink: WinstonDailyRotatingFileSink,
    private readonly outputChannelLogSink: OutputChannelLogSink,
    private readonly logLevelProvider: LogLevelProvider,
    private readonly logEntryFactory: LogEntryFactory
  ) {}
  static async create(
    outputChannelLogSink: OutputChannelLogSink,
    workspaceLogsDirectory: WorkspaceLogsDirectory,
    logLevelProvider: LogLevelProvider,
    logEntryFactory: LogEntryFactory
  ): Promise<MainOutFactory> {
    const winstonDailyRotatingFileSink = await WinstonDailyRotatingFileSinkFactory.create(
      workspaceLogsDirectory,
      'vsc_client' as LogFileBaseName,
      outputChannelLogSink,
      logEntryFactory
    );

    return new MainOutFactory(winstonDailyRotatingFileSink, outputChannelLogSink, logLevelProvider, logEntryFactory);
  }

  public getOutForClass(className: string): Out {
    const sinks: LogSink[] = [this.outputChannelLogSink, this.winstonDailyRotatingFileSink];

    const aggregateSink = new AggregateSink(sinks);
    return new OutGeneral(className, aggregateSink, this.logLevelProvider, this.logEntryFactory);
  }

  /**
   * Returns an aggregate LogSink wrapping all configured sinks.
   * Used for forwarding webview logs to the extension's logging infrastructure.
   *
   * Each sink is wrapped in NoThrowLogSinkDecorator to ensure sink failures
   * don't propagate to callers.
   */
  public getLogSink(): LogSink {
    return new AggregateSink([
      NoThrowLogSinkDecorator.wrap(this.outputChannelLogSink),
      NoThrowLogSinkDecorator.wrap(this.winstonDailyRotatingFileSink),
    ]);
  }
}
