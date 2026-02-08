import { CombinedLogsFileResult, DateRangeUTC } from "./data";
import { IDirectory } from "../../file";
import { CollectInMemoryResult } from "./readin/data/CollectInMemoryResult";
import { ReadInLogLine } from "./readin/data/ReadInLogLine";

export interface CombinedLogsCollector {
  /**
   * Collects and combines logs from the specified date range into a file.
   *
   * @param dateRange UTC timestamp range (inclusive) for log collection
   * @param outputDirectory Directory where combined log file will be written
   * @returns CombinedLogsFileResult with output file path and processing metadata
   * @throws CombinedLogsError if date range is invalid or output directory cannot be created
   */
  collect(
    dateRange: DateRangeUTC,
    outputDirectory: IDirectory
  ): Promise<CombinedLogsFileResult>;

  /**
   * Collects logs into memory for programmatic access.
   *
   * ⚠️ MEMORY WARNING: All matching logs are loaded into memory.
   * Best for recent/focused date ranges (hours to days).
   * Large date ranges (weeks/months) may consume significant memory.
   *
   * @param dateRange UTC timestamp range (inclusive) for log collection
   * @param predicate Filter function to select specific log lines (applied after date range filtering)
   * @returns CollectInMemoryResult with parsed log lines and errors
   * @throws CombinedLogsError if date range is invalid
   */
  collectInMemory(
    dateRange: DateRangeUTC,
    predicate: (line: ReadInLogLine) => boolean
  ): Promise<CollectInMemoryResult>;
}