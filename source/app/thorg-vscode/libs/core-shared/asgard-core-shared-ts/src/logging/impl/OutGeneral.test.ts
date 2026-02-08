import { describe, it, expect, vi, beforeEach } from 'vitest';
import { OutGeneral } from './OutGeneral';
import { LogSink } from '../LogSink';
import { LogLevelProvider } from '../LogLevelProvider';
import { LogEntryFactory, Val, LogEntry } from '../data';
import { LogLevel } from '../data/LogLevel';
import { ValType } from '../data/ValType';

describe('OutGeneral', () => {
  let mockLogSink: LogSink;
  let mockLogLevelProvider: LogLevelProvider;
  let mockLogEntryFactory: LogEntryFactory;
  let outGeneral: OutGeneral;

  const TEST_CLASS_NAME = 'TestClass';
  const TEST_MESSAGE = 'Test message';

  beforeEach(() => {
    mockLogSink = {
      logImpl: vi.fn().mockResolvedValue(undefined),
    };

    mockLogLevelProvider = {
      shouldWeLog: vi.fn().mockReturnValue(true),
    };

    // Create a real LogEntryFactory for proper log entry creation
    mockLogEntryFactory = new LogEntryFactory('test-origin');

    outGeneral = new OutGeneral(
      TEST_CLASS_NAME,
      mockLogSink,
      mockLogLevelProvider,
      mockLogEntryFactory
    );
  });

  describe('GIVEN log level filtering', () => {
    describe('WHEN log level is allowed', () => {
      it('THEN delegates to LogSink', async () => {
        // GIVEN
        vi.mocked(mockLogLevelProvider.shouldWeLog).mockReturnValue(true);

        // WHEN
        await outGeneral.log(LogLevel.INFO, TEST_MESSAGE);

        // THEN
        expect(mockLogSink.logImpl).toHaveBeenCalledTimes(1);
      });

      it('THEN passes correct class name to log level provider', async () => {
        // GIVEN
        vi.mocked(mockLogLevelProvider.shouldWeLog).mockReturnValue(true);

        // WHEN
        await outGeneral.log(LogLevel.DEBUG, TEST_MESSAGE);

        // THEN
        expect(mockLogLevelProvider.shouldWeLog).toHaveBeenCalledWith(
          LogLevel.DEBUG,
          TEST_CLASS_NAME
        );
      });
    });

    describe('WHEN log level is not allowed', () => {
      it('THEN does not delegate to LogSink', async () => {
        // GIVEN
        vi.mocked(mockLogLevelProvider.shouldWeLog).mockReturnValue(false);

        // WHEN
        await outGeneral.log(LogLevel.DEBUG, TEST_MESSAGE);

        // THEN
        expect(mockLogSink.logImpl).not.toHaveBeenCalled();
      });
    });
  });

  describe('GIVEN log entry creation', () => {
    it('THEN creates log entry with correct parameters', async () => {
      // GIVEN
      const testValues = [new Val('test-value', ValType.NOTE)];

      // WHEN
      await outGeneral.log(LogLevel.INFO, TEST_MESSAGE, ...testValues);

      // THEN
      expect(mockLogSink.logImpl).toHaveBeenCalledTimes(1);
      const logEntry = vi.mocked(mockLogSink.logImpl).mock.calls[0][0] as LogEntry;
      expect(logEntry.logLevel).toBe(LogLevel.INFO);
      expect(logEntry.clazz).toBe(TEST_CLASS_NAME);
      expect(logEntry.message).toBe(TEST_MESSAGE);
      expect(logEntry.origin).toBe('test-origin');
      expect(logEntry.values).toHaveLength(1);
    });

    it('THEN increments sequence number for each log entry', async () => {
      // GIVEN & WHEN
      await outGeneral.log(LogLevel.INFO, 'First message');
      await outGeneral.log(LogLevel.INFO, 'Second message');

      // THEN
      const firstEntry = vi.mocked(mockLogSink.logImpl).mock.calls[0][0] as LogEntry;
      const secondEntry = vi.mocked(mockLogSink.logImpl).mock.calls[1][0] as LogEntry;
      expect(secondEntry.sequenceNum).toBe(firstEntry.sequenceNum + 1);
    });
  });

  describe('GIVEN log sink failure', () => {
    it('THEN catches error and logs to console', async () => {
      // GIVEN
      const consoleErrorSpy = vi.spyOn(console, 'error').mockImplementation(() => {});
      const sinkError = new Error('Sink failure');
      vi.mocked(mockLogSink.logImpl).mockRejectedValue(sinkError);

      // WHEN
      await outGeneral.log(LogLevel.ERROR, TEST_MESSAGE);

      // THEN
      expect(consoleErrorSpy).toHaveBeenCalledWith(
        'LogSink failed to process log entry:',
        sinkError
      );
      consoleErrorSpy.mockRestore();
    });

    it('THEN does not throw error to caller', async () => {
      // GIVEN
      vi.spyOn(console, 'error').mockImplementation(() => {});
      vi.mocked(mockLogSink.logImpl).mockRejectedValue(new Error('Sink failure'));

      // WHEN & THEN
      await expect(outGeneral.log(LogLevel.ERROR, TEST_MESSAGE)).resolves.toBeUndefined();
    });
  });

  describe('GIVEN log level convenience methods', () => {
    it('THEN error() routes to ERROR level', async () => {
      // WHEN
      await outGeneral.error(TEST_MESSAGE);

      // THEN
      expect(mockLogLevelProvider.shouldWeLog).toHaveBeenCalledWith(LogLevel.ERROR, TEST_CLASS_NAME);
    });

    it('THEN warn() routes to WARN level', async () => {
      // WHEN
      await outGeneral.warn(TEST_MESSAGE);

      // THEN
      expect(mockLogLevelProvider.shouldWeLog).toHaveBeenCalledWith(LogLevel.WARN, TEST_CLASS_NAME);
    });

    it('THEN dataError() routes to DATA_ERROR level', async () => {
      // WHEN
      await outGeneral.dataError(TEST_MESSAGE);

      // THEN
      expect(mockLogLevelProvider.shouldWeLog).toHaveBeenCalledWith(
        LogLevel.DATA_ERROR,
        TEST_CLASS_NAME
      );
    });

    it('THEN infoHighlight() routes to INFO_HIGHLIGHT level', async () => {
      // WHEN
      await outGeneral.infoHighlight(TEST_MESSAGE);

      // THEN
      expect(mockLogLevelProvider.shouldWeLog).toHaveBeenCalledWith(
        LogLevel.INFO_HIGHLIGHT,
        TEST_CLASS_NAME
      );
    });

    it('THEN info() routes to INFO level', async () => {
      // WHEN
      await outGeneral.info(TEST_MESSAGE);

      // THEN
      expect(mockLogLevelProvider.shouldWeLog).toHaveBeenCalledWith(LogLevel.INFO, TEST_CLASS_NAME);
    });

    it('THEN debug() routes to DEBUG level', async () => {
      // WHEN
      await outGeneral.debug(TEST_MESSAGE);

      // THEN
      expect(mockLogLevelProvider.shouldWeLog).toHaveBeenCalledWith(LogLevel.DEBUG, TEST_CLASS_NAME);
    });
  });

  describe('GIVEN NoWaiting convenience methods', () => {
    it('THEN errorNoWaiting() delegates to error()', () => {
      // WHEN
      outGeneral.errorNoWaiting(TEST_MESSAGE);

      // THEN - should call shouldWeLog (via error -> log)
      expect(mockLogLevelProvider.shouldWeLog).toHaveBeenCalledWith(LogLevel.ERROR, TEST_CLASS_NAME);
    });

    it('THEN warnNoWaiting() delegates to warn()', () => {
      // WHEN
      outGeneral.warnNoWaiting(TEST_MESSAGE);

      // THEN
      expect(mockLogLevelProvider.shouldWeLog).toHaveBeenCalledWith(LogLevel.WARN, TEST_CLASS_NAME);
    });

    it('THEN infoNoWaiting() delegates to info()', () => {
      // WHEN
      outGeneral.infoNoWaiting(TEST_MESSAGE);

      // THEN
      expect(mockLogLevelProvider.shouldWeLog).toHaveBeenCalledWith(LogLevel.INFO, TEST_CLASS_NAME);
    });

    it('THEN debugNoWaiting() delegates to debug()', () => {
      // WHEN
      outGeneral.debugNoWaiting(TEST_MESSAGE);

      // THEN
      expect(mockLogLevelProvider.shouldWeLog).toHaveBeenCalledWith(LogLevel.DEBUG, TEST_CLASS_NAME);
    });

    it('THEN dataErrorNoWaiting() delegates to dataError()', () => {
      // WHEN
      outGeneral.dataErrorNoWaiting(TEST_MESSAGE);

      // THEN
      expect(mockLogLevelProvider.shouldWeLog).toHaveBeenCalledWith(
        LogLevel.DATA_ERROR,
        TEST_CLASS_NAME
      );
    });

    it('THEN infoHighlightNoWaiting() delegates to infoHighlight()', () => {
      // WHEN
      outGeneral.infoHighlightNoWaiting(TEST_MESSAGE);

      // THEN
      expect(mockLogLevelProvider.shouldWeLog).toHaveBeenCalledWith(
        LogLevel.INFO_HIGHLIGHT,
        TEST_CLASS_NAME
      );
    });
  });
});
