import { Out, OutFactory } from './Out';
import { LogSink } from './LogSink';
import { LogLevelProvider } from './LogLevelProvider';
import { OutGeneral } from './impl/OutGeneral';
import { LogEntryFactory } from './data/LogEntryFactory';
import { ConsoleLogSink } from './ConsoleLogSink';

export class ConsoleOutFactory implements OutFactory {
  private readonly logSink: LogSink;
  private readonly logLevelProvider: LogLevelProvider;
  private readonly logEntryFactory: LogEntryFactory;

  constructor(logLevelProvider: LogLevelProvider, logEntryFactory: LogEntryFactory) {
    this.logSink = new ConsoleLogSink();
    this.logLevelProvider = logLevelProvider;
    this.logEntryFactory = logEntryFactory;
  }

  getOutForClass(className: string): Out {
    return new OutGeneral(className, this.logSink, this.logLevelProvider, this.logEntryFactory);
  }
}
