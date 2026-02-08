import {
  AggregateSink,
  LogEntryFactory,
  LogLevelProvider,
  LogSink,
  Out,
  OutFactory,
  OutGeneral,
  Disposable,
} from '@thorg/core-shared';
import { OutputChannelLogSink } from '../../sink/OutputChannelLogSink';
import { WinstonDailyRotatingFileSinkFactory, HomeThorgLogsDirectory } from '@thorg/core';
import { LogFileBaseName } from '@thorg/core';
import { WinstonDailyRotatingFileSink } from '@thorg/core';

/** Use {@link create} method to create this. */
export class PreInitOutFactory implements OutFactory, Disposable {
  private constructor(
    private readonly winstonDailyRotatingFileSink: WinstonDailyRotatingFileSink,
    private readonly outputChannelLogSink: OutputChannelLogSink,
    private readonly logLevelProvider: LogLevelProvider,
    private readonly logEntryFactory: LogEntryFactory
  ) {}

  static async create(
    preInitLogDirectory: HomeThorgLogsDirectory,
    outputChannelLogSink: OutputChannelLogSink,
    logLevelProvider: LogLevelProvider,
    logEntryFactory: LogEntryFactory
  ) {
    const winstonDailyRotatingFileSink = await WinstonDailyRotatingFileSinkFactory.create(
      preInitLogDirectory,
      'vsc_client_pre_init' as LogFileBaseName,
      outputChannelLogSink,
      logEntryFactory
    );

    return new PreInitOutFactory(
      winstonDailyRotatingFileSink,
      outputChannelLogSink,
      logLevelProvider,
      logEntryFactory
    );
  }

  public getOutForClass(className: string): Out {
    const sinks: LogSink[] = [this.outputChannelLogSink, this.winstonDailyRotatingFileSink];

    const aggregateSink = new AggregateSink(sinks);
    return new OutGeneral(className, aggregateSink, this.logLevelProvider, this.logEntryFactory);
  }

  async dispose(): Promise<void> {
    await this.winstonDailyRotatingFileSink.dispose();
  }
}
