import { beforeEach, describe, it } from 'vitest';
import { Directory, LogFileBaseName, WinstonDailyRotatingFileSinkFactory } from '@thorg/core';
import path from 'path';
import { ClientLogOrigin, ConsoleLogSink, LogEntryFactory, LogLevel } from '@thorg/core-shared';
import fs from 'fs/promises';

describe('PreInitOutFactory integration test', () => {
  const testLogDir = new Directory(path.join(process.cwd(), '.tmp', 'pre-init-out-factory-test'));

  beforeEach(async () => {
    // Clean up test directory before each test
    await fs.rm(testLogDir.path.path, { recursive: true, force: true });
    await testLogDir.mkdirs();
  });

  it('should create logs when using WinstonDailyRotatingFileSink', async () => {
    // GIVEN: A Winston sink similar to what PreInitOutFactory creates
    const winstonSink = await WinstonDailyRotatingFileSinkFactory.create(
      testLogDir,
      'vsc_client_pre_init' as LogFileBaseName,
      new ConsoleLogSink(),
      new LogEntryFactory(ClientLogOrigin.TESTS)
    );

    // WHEN: We log a message directly to the sink (similar to extension.ts:59-60)
    await winstonSink.logImpl({
      sequenceNum: 1,
      timestamp: new Date().toISOString(),
      logLevel: LogLevel.INFO,
      clazz: 'ThorgExtensionActivation',
      message: 'Starting thorg.',
      values: [],
      origin: ClientLogOrigin.MAIN_VSC,
    });

    // Wait for logs to flush
    await new Promise((resolve) => setTimeout(resolve, 300));

    // Dispose sink to ensure flush
    await winstonSink.dispose();

    // THEN: Log files should exist
    const files = await fs.readdir(testLogDir.path.path);
    console.log('Log files created:', files);
    console.log('Test log directory:', testLogDir.path.path);

    // Verify at least one log file was created
    const logFiles = files.filter((f) => f.includes('vsc_client_pre_init') && f.endsWith('.log'));
    console.log('Filtered log files:', logFiles);

    if (logFiles.length === 0) {
      throw new Error(`No log files found in ${testLogDir.path.path}. Files found: ${files.join(', ')}`);
    }

    // Read and display the log content
    const logFilePath = path.join(testLogDir.path.path, logFiles[0]);
    const logContent = await fs.readFile(logFilePath, 'utf-8');
    console.log('Log content:', logContent);
  });
});
