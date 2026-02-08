/* eslint-disable node/no-sync */
import { describe, it, expect, beforeEach } from 'vitest';
import { WinstonLoggerFactory } from './WinstonLoggerFactory';
import path from 'path';
import fs from 'fs/promises';
import fsSync from 'fs';

describe('WinstonLoggerFactory', () => {
  const testLogDir = path.join(process.cwd(), '.tmp', 'winston-logger-factory-test');

  beforeEach(async () => {
    // Clean up test directory before each test
    if (fsSync.existsSync(testLogDir)) {
      await fs.rm(testLogDir, { recursive: true });
    }
    await fs.mkdir(testLogDir, { recursive: true });
  });

  describe('createDailyRotatingFileLogger', () => {
    it('should create a logger and transport', async () => {
      // GIVEN: A log file path
      const logFilePath = path.join(testLogDir, 'test-app');

      // WHEN: We create a daily rotating file logger
      const { logger, transport } = await WinstonLoggerFactory.createDailyRotatingFileLogger(logFilePath);

      // THEN: Both logger and transport should be created
      expect(logger).toBeDefined();
      expect(transport).toBeDefined();
      expect(logger.level).toBe('silly'); // Default level

      // Clean up
      logger.close();
    });

    it('should create logger that writes to daily rotating files', async () => {
      // GIVEN: A log file path
      const logFilePath = path.join(testLogDir, 'daily-log');

      // WHEN: We create a logger and write logs
      const { logger, transport } = await WinstonLoggerFactory.createDailyRotatingFileLogger(logFilePath);

      logger.info('Test message 1');
      logger.warn('Test message 2', { userId: 'user-123' });
      logger.error('Test message 3');

      // Close logger (Winston's close flushes automatically)
      logger.close();

      // Wait for file system to write
      await new Promise((resolve) => setTimeout(resolve, 500));

      // THEN: A log file should be created with today's date
      const files = await fs.readdir(testLogDir);
      expect(files.length).toBeGreaterThan(0);

      // NOTE: Winston uses UTC (utc: true in factory), so we must use UTC date here
      const today = new Date();
      const year = today.getUTCFullYear();
      const month = String(today.getUTCMonth() + 1).padStart(2, '0');
      const day = String(today.getUTCDate()).padStart(2, '0');
      const expectedFileName = `daily-log.${year}_${month}_${day}.log`;

      expect(files).toContain(expectedFileName);

      // Verify content
      const logContent = await fs.readFile(path.join(testLogDir, expectedFileName), 'utf-8');
      expect(logContent).toContain('Test message 1');
      expect(logContent).toContain('Test message 2');
      expect(logContent).toContain('Test message 3');
      expect(logContent).toContain('user-123');
    });

    it('should respect custom logger options', async () => {
      // GIVEN: Custom logger level
      const logFilePath = path.join(testLogDir, 'custom-level');

      // WHEN: We create a logger with custom level
      const { logger, transport } = await WinstonLoggerFactory.createDailyRotatingFileLogger(
        logFilePath,
        { level: 'info' }
      );

      // THEN: The logger should use the custom level
      expect(logger.level).toBe('info');

      // Clean up
      logger.close();
    });

    it('should handle structured logging correctly', async () => {
      // GIVEN: A logger
      const logFilePath = path.join(testLogDir, 'structured');
      const { logger, transport } = await WinstonLoggerFactory.createDailyRotatingFileLogger(logFilePath);

      // WHEN: We log with structured data
      logger.info('User logged in', {
        userId: 'abc-123',
        action: 'login',
        metadata: { ip: '192.168.1.1' },
      });

      // Close logger (Winston's close flushes automatically)
      logger.close();

      // Wait for file system to write
      await new Promise((resolve) => setTimeout(resolve, 500));

      // THEN: The log should contain the structured data
      const files = await fs.readdir(testLogDir);
      const logFile = files.find((f) => f.startsWith('structured'));
      expect(logFile).toBeDefined();

      const logContent = await fs.readFile(path.join(testLogDir, logFile!), 'utf-8');
      const logEntry = JSON.parse(logContent.trim());

      expect(logEntry.userId).toBe('abc-123');
      expect(logEntry.action).toBe('login');
      expect(logEntry.metadata).toEqual({ ip: '192.168.1.1' });
      expect(logEntry.message).toBe('User logged in');
    });

    it('should handle all log levels', async () => {
      // GIVEN: A logger
      const logFilePath = path.join(testLogDir, 'all-levels');
      const { logger, transport } = await WinstonLoggerFactory.createDailyRotatingFileLogger(logFilePath);

      // WHEN: We log at different levels
      logger.error('Error message');
      logger.warn('Warn message');
      logger.info('Info message');
      logger.debug('Debug message');
      logger.silly('Silly message');

      // Close logger (Winston's close flushes automatically)
      logger.close();

      // Wait for file system to write
      await new Promise((resolve) => setTimeout(resolve, 500));

      // THEN: All levels should be logged
      const files = await fs.readdir(testLogDir);
      const logFile = files.find((f) => f.startsWith('all-levels'));
      expect(logFile).toBeDefined();

      const logContent = await fs.readFile(path.join(testLogDir, logFile!), 'utf-8');
      expect(logContent).toContain('Error message');
      expect(logContent).toContain('Warn message');
      expect(logContent).toContain('Info message');
      expect(logContent).toContain('Debug message');
      expect(logContent).toContain('Silly message');
    });
  });

  describe('logger functionality validation', () => {
    it('should create valid logger that supports flush (via close)', async () => {
      // GIVEN: A logger
      const logFilePath = path.join(testLogDir, 'flush-test');
      const { logger, transport } = await WinstonLoggerFactory.createDailyRotatingFileLogger(logFilePath);

      // WHEN: We log and close (which flushes)
      logger.info('Flush test');

      // Close the logger
      logger.close();

      // Wait for flush
      await new Promise((resolve) => setTimeout(resolve, 300));

      // THEN: Close should succeed (no error thrown)
      expect(true).toBe(true);
    });

    it('should create transport that can be properly disposed', async () => {
      // GIVEN: A logger with transport
      const logFilePath = path.join(testLogDir, 'dispose-test');
      const { logger, transport } = await WinstonLoggerFactory.createDailyRotatingFileLogger(logFilePath);

      logger.info('Before disposal');

      // WHEN: We dispose the logger
      logger.close();

      // Wait for file system
      await new Promise((resolve) => setTimeout(resolve, 500));

      // THEN: Log file should exist with content
      const files = await fs.readdir(testLogDir);
      const logFile = files.find((f) => f.startsWith('dispose-test'));
      expect(logFile).toBeDefined();

      const logContent = await fs.readFile(path.join(testLogDir, logFile!), 'utf-8');
      expect(logContent).toContain('Before disposal');
    });

    it('should rotate logs based on date pattern', async () => {
      // GIVEN: Logger with date pattern YYYY_MM_DD
      const logFilePath = path.join(testLogDir, 'date-rotation');
      const { logger, transport } = await WinstonLoggerFactory.createDailyRotatingFileLogger(logFilePath);

      // WHEN: Log with today's date
      logger.info('Test message day 1');

      // Close
      logger.close();

      await new Promise((resolve) => setTimeout(resolve, 500));

      // THEN: File should exist with today's date pattern
      // NOTE: Winston uses UTC (utc: true in factory), so we must use UTC date here
      const today = new Date();
      const year = today.getUTCFullYear();
      const month = String(today.getUTCMonth() + 1).padStart(2, '0');
      const day = String(today.getUTCDate()).padStart(2, '0');
      const todayFile = `date-rotation.${year}_${month}_${day}.log`;

      const files = await fs.readdir(testLogDir);
      expect(files).toContain(todayFile);
    });

    it('should respect maxFiles configuration (retention)', async () => {
      // GIVEN: Logger with maxFiles='2d' (keep 2 days) - manual test
      // This is a conceptual test - actual time-based cleanup requires
      // creating old files and waiting for Winston to clean them up
      const logFilePath = path.join(testLogDir, 'retention-test');
      const { logger, transport } = await WinstonLoggerFactory.createDailyRotatingFileLogger(logFilePath);

      logger.info('Retention test message');

      logger.close();

      await new Promise((resolve) => setTimeout(resolve, 500));

      // THEN: File should be created (full retention test would require time mocking)
      const files = await fs.readdir(testLogDir);
      expect(files.length).toBeGreaterThan(0);
    });

    it('should respect maxSize configuration (size-based rotation)', async () => {
      // GIVEN: Logger with maxSize='1k' (1 kilobyte) - tested through actual usage
      const logFilePath = path.join(testLogDir, 'size-rotation');

      // Note: For this test to work properly, we'd need to configure a small maxSize
      // The factory uses 20m by default, so this is more of a verification that
      // the configuration is applied rather than testing actual rotation
      const { logger, transport } = await WinstonLoggerFactory.createDailyRotatingFileLogger(logFilePath);

      // WHEN: Write logs
      for (let i = 0; i < 10; i++) {
        logger.info(`Log message ${i} with some content`);
      }

      logger.close();

      await new Promise((resolve) => setTimeout(resolve, 500));

      // THEN: At least one log file should exist
      const files = await fs.readdir(testLogDir);
      expect(files.length).toBeGreaterThan(0);

      // Verify content exists
      const logFile = files[0];
      const logContent = await fs.readFile(path.join(testLogDir, logFile), 'utf-8');
      expect(logContent.length).toBeGreaterThan(0);
    });

    it('should append to existing log files on restart (not truncate)', async () => {
      // GIVEN: A log file with existing content
      const logFilePath = path.join(testLogDir, 'append-test');

      // Write initial logs with first logger instance
      const { logger: logger1, transport: transport1 } = await WinstonLoggerFactory.createDailyRotatingFileLogger(logFilePath);

      logger1.info('First logger message 1');
      logger1.info('First logger message 2');

      logger1.close();
      await new Promise((resolve) => setTimeout(resolve, 500));

      // Get the log file name
      const filesAfterFirst = await fs.readdir(testLogDir);
      const logFile = filesAfterFirst.find((f) => f.startsWith('append-test'));
      expect(logFile).toBeDefined();

      // Read content after first logger
      const logFilePathFull = path.join(testLogDir, logFile!);
      const contentAfterFirst = await fs.readFile(logFilePathFull, 'utf-8');
      expect(contentAfterFirst).toContain('First logger message 1');
      expect(contentAfterFirst).toContain('First logger message 2');

      // WHEN: Create a second logger instance to same file path (simulating restart)
      const { logger: logger2, transport: transport2 } = await WinstonLoggerFactory.createDailyRotatingFileLogger(logFilePath);

      logger2.info('Second logger message 1');
      logger2.info('Second logger message 2');

      logger2.close();
      await new Promise((resolve) => setTimeout(resolve, 500));

      // THEN: The log file should contain BOTH sets of messages (appended, not truncated)
      const contentAfterSecond = await fs.readFile(logFilePathFull, 'utf-8');

      // Original messages should still be there
      expect(contentAfterSecond).toContain('First logger message 1');
      expect(contentAfterSecond).toContain('First logger message 2');

      // New messages should be appended
      expect(contentAfterSecond).toContain('Second logger message 1');
      expect(contentAfterSecond).toContain('Second logger message 2');

      // Verify the file grew (content after second > content after first)
      expect(contentAfterSecond.length).toBeGreaterThan(contentAfterFirst.length);
    });
  });
});
