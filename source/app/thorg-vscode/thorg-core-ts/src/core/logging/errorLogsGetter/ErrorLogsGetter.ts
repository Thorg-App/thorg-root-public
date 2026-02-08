import { CollectInMemoryResult, CombinedLogsCollector, DateRangeUTC, ReadInLogLine } from "../combinedLogs";
import { LogLevel } from "@thorg/core-shared";

export interface ErrorLogsGetter {
  collectInMemory(
    dateRange: DateRangeUTC,
  ): Promise<CollectInMemoryResult>;
}

export class ErrorLogsGetterImpl implements ErrorLogsGetter {
  constructor(private readonly combinedLogsCollector: CombinedLogsCollector) {
  }

  collectInMemory(dateRange: DateRangeUTC): Promise<CollectInMemoryResult> {
    const errorLevel = LogLevel.ERROR.toLowerCase();

    return this.combinedLogsCollector.collectInMemory(
      dateRange,
      (line: ReadInLogLine) => line.level === errorLevel
    )
  }
}