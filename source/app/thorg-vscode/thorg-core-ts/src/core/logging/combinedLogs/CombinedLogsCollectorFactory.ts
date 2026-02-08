import { IDirectory } from '../../file/directory/Directory';
import { OutFactory } from '@thorg/core-shared';
import { CombinedLogsCollectorImpl } from './CombinedLogsCollectorImpl';
import { LogFileFinder } from './LogFileFinder';
import { LogFileProcessor } from './LogFileProcessor';
import { InMemoryLogsCollector } from './InMemoryLogsCollector';
import { LogLineParser } from './readin/LogLineParser';
import { HomeThorgLogsDirectory } from '../../file/directory/surface/PreInitLogDirectory/HomeThorgLogsDirectory';
import { WorkspaceLogsDirectory } from '../../file/directory/surface/WorkspaceLogsDirectory/WorkspaceLogsDirectory';
import { CombinedLogsCollector } from "./CombinedLogsCollector";
import {
  LogFlushDelayConfig,
  PRODUCTION_LOG_FLUSH_DELAY_CONFIG,
  TEST_LOG_FLUSH_DELAY_CONFIG,
} from './data/LogFlushDelayConfig';

/**
 * Factory for creating CombinedLogsCollectorImpl instances.
 *
 * Handles dependency construction and wiring for the combined logs collection feature.
 */
export class CombinedLogsCollectorFactory {
  /**
   * Creates a fully configured CombinedLogsCollectorImpl for standard Thorg log locations.
   *
   * Scans:
   * - Pre-init logs: $HOME/.thorg/not-under-scm/logs
   * - Workspace logs: $WORKSPACE/.thorg/tmp/logs
   *
   * @param homeThorgLogsDir Pre-init log directory
   * @param workspaceLogsDir Workspace log directory
   * @param outFactory Factory for creating Out instances for structured logging
   * @returns Configured CombinedLogsCollectorImpl ready for use
   */
  static create(
    homeThorgLogsDir: HomeThorgLogsDirectory,
    workspaceLogsDir: WorkspaceLogsDirectory,
    outFactory: OutFactory
  ): CombinedLogsCollector {
    return CombinedLogsCollectorFactory.createInternal(
      [homeThorgLogsDir, workspaceLogsDir],
      outFactory,
      PRODUCTION_LOG_FLUSH_DELAY_CONFIG
    );
  }

  /**
   * Creates a fully configured CombinedLogsCollectorImpl with custom log directories.
   *
   * Useful for testing or non-standard log locations.
   *
   * @param logDirectories Directories to scan for log files
   * @param outFactory Factory for creating Out instances for structured logging
   * @param logFlushDelayConfig Configuration for log flush delays (defaults to TEST_LOG_FLUSH_DELAY_CONFIG for fast tests)
   * @returns Configured CombinedLogsCollectorImpl ready for use
   */
  static createInternal(
    logDirectories: ReadonlyArray<IDirectory>,
    outFactory: OutFactory,
    logFlushDelayConfig: LogFlushDelayConfig = TEST_LOG_FLUSH_DELAY_CONFIG
  ): CombinedLogsCollector {
    const finder = new LogFileFinder(logDirectories, outFactory);
    const processor = new LogFileProcessor(outFactory);
    const logLineParser = new LogLineParser(outFactory);
    const inMemoryCollector = new InMemoryLogsCollector(finder, logLineParser, outFactory);

    return new CombinedLogsCollectorImpl(finder, processor, inMemoryCollector, logFlushDelayConfig, outFactory);
  }
}
