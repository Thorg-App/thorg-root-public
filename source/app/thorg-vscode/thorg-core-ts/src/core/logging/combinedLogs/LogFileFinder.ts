import { IDirectory } from '../../file/directory/Directory';
import { AbsoluteFilePath } from '../../file/path/AbsoluteFilePath';
import { Out, OutFactory, Val, ValType } from '@thorg/core-shared';
import { DateRangeUTC } from './data/DateRangeUTC';
import { DateCalculator } from './util/DateCalculator';
import { DateString } from './util/DateString';
import { promises as fs } from 'fs';
import { ValError } from '@thorg/core-shared';

/**
 * Finds log files matching a date range across configured directories.
 *
 * Scans directories for files matching log pattern:
 * `<anyBasename>.<YYYY_MM_DD>.log[.rotationSuffix]`
 *
 * Example matches for date range 2025-11-14 to 2025-11-15:
 * - vsc_client.2025_11_14.log
 * - vsc_client.2025_11_14.log.1
 * - server_logs.2025_11_14.log.2
 * - vsc_client_pre_init.2025_11_15.log
 *
 * Does NOT filter by basename - collects ALL log files in the directories.
 * Does NOT read file contents - only examines filenames.
 */
export class LogFileFinder {
  private readonly out: Out;

  constructor(
    private readonly logDirectories: ReadonlyArray<IDirectory>,
    outFactory: OutFactory
  ) {
    this.out = outFactory.getOutForClass('LogFileFinder');
  }

  /**
   * Finds all log files that could contain entries within the date range.
   *
   * Strategy:
   * 1. Calculate date strings in range (e.g., ["2025_11_14", "2025_11_15"])
   * 2. For each directory, scan for files matching pattern *.YYYY_MM_DD.log[.N]
   * 3. Return all matching file paths
   *
   * @param dateRange - UTC date range (inclusive on both ends)
   * @returns Array of file paths matching the pattern, in discovery order
   */
  async findLogFiles(dateRange: DateRangeUTC): Promise<ReadonlyArray<AbsoluteFilePath>> {
    this.out.infoNoWaiting('Finding log files',
      dateRange.startMillis.toVal('start-millis'),
      dateRange.endMillis.toVal('end-millis')
    );

    const dateStrings = this.calculateDateStringsInRange(dateRange);
    const allMatchingFiles: AbsoluteFilePath[] = [];

    for (const directory of this.logDirectories) {
      const filesInDir = await this.scanDirectoryForLogFiles(directory, dateStrings);
      allMatchingFiles.push(...filesInDir);
    }

    this.out.infoNoWaiting('Found log files', new Val(allMatchingFiles.length, ValType.COUNT, 'file-count'));

    return Object.freeze(allMatchingFiles);
  }

  /**
   * Calculates all date strings (YYYY_MM_DD) that fall within the date range.
   *
   * @param dateRange - UTC date range
   * @returns Array of DateString objects
   */
  private calculateDateStringsInRange(dateRange: DateRangeUTC): ReadonlyArray<DateString> {
    return DateCalculator.calculateDateStringsInRange(dateRange);
  }

  /**
   * Scans a single directory for log files matching the date patterns.
   *
   * @param directory - Directory to scan
   * @param dateStrings - Array of DateString objects to match
   * @returns Array of matching file paths from this directory
   */
  private async scanDirectoryForLogFiles(directory: IDirectory, dateStrings: ReadonlyArray<DateString>): Promise<AbsoluteFilePath[]> {
    const matchingFiles: AbsoluteFilePath[] = [];

    try {
      // Read directory contents
      const entries = await fs.readdir(directory.path.path, { withFileTypes: true });

      for (const entry of entries) {
        if (!entry.isFile()) {
          continue; // Skip directories
        }

        // Check if filename matches pattern for any date in range
        if (this.matchesLogFilePattern(entry.name, dateStrings)) {
          const filePath = directory.resolve(entry.name);
          matchingFiles.push(filePath);
        }
      }
    } catch (error) {
      // Log error but don't throw - allow partial success
      this.out.errorNoWaiting('Failed to scan directory', directory.toVal('log-directory'), new ValError(error, 'scan-error'));
    }

    return matchingFiles;
  }

  /**
   * Checks if a filename matches the log file pattern for any of the given dates.
   *
   * Pattern: `<anyBasename>.<YYYY_MM_DD>.log[.N]`
   * Examples:
   * - vsc_client.2025_11_14.log
   * - vsc_client.2025_11_14.log.1
   * - server_logs.2025_11_14.log
   * - vsc_client_pre_init.2025_11_15.log.2
   *
   * @param filename - Filename to check
   * @param dateStrings - Array of DateString objects to match against
   * @returns true if filename matches pattern
   */
  private matchesLogFilePattern(filename: string, dateStrings: ReadonlyArray<DateString>): boolean {
    for (const dateString of dateStrings) {
      // Match: <anyBasename>.dateString.log OR <anyBasename>.dateString.log.N
      // Pattern breakdown:
      // ^       - Start of string
      // .+      - One or more characters (the basename - can be anything)
      // \.      - Literal dot
      // ${dateString.formattedString} - The date string (YYYY_MM_DD)
      // \.log   - Literal .log extension
      // (\.\d+)? - Optional rotation suffix (.1, .2, etc.)
      // $       - End of string
      const pattern = new RegExp(`^.+\\.${dateString.formattedString}\\.log(\\.\\d+)?$`);

      if (pattern.test(filename)) {
        return true;
      }
    }

    return false;
  }
}
