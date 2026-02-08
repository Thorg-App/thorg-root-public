import { describe, it, expect, vi, beforeEach } from 'vitest';
import { AggregateSink } from './AggregateSink';
import { LogSink } from './LogSink';
import { LogEntry } from './data';
import { LogLevel } from './data/LogLevel';

describe('AggregateSink', () => {
  const createMockLogEntry = (message: string = 'Test message'): LogEntry => ({
    sequenceNum: 1,
    timestamp: '2024-01-01T00:00:00.000Z',
    logLevel: LogLevel.INFO,
    clazz: 'TestClass',
    message,
    values: [],
    origin: 'test-origin',
  });

  const createMockSink = (): LogSink => ({
    logImpl: vi.fn().mockResolvedValue(undefined),
  });

  describe('GIVEN multiple sinks', () => {
    it('THEN dispatches log entry to all sinks', async () => {
      // GIVEN
      const sink1 = createMockSink();
      const sink2 = createMockSink();
      const sink3 = createMockSink();
      const aggregateSink = new AggregateSink([sink1, sink2, sink3]);
      const logEntry = createMockLogEntry();

      // WHEN
      await aggregateSink.logImpl(logEntry);

      // THEN
      expect(sink1.logImpl).toHaveBeenCalledWith(logEntry);
      expect(sink2.logImpl).toHaveBeenCalledWith(logEntry);
      expect(sink3.logImpl).toHaveBeenCalledWith(logEntry);
    });

    it('THEN dispatches to sinks in order', async () => {
      // GIVEN
      const callOrder: number[] = [];
      const sink1: LogSink = {
        logImpl: vi.fn().mockImplementation(async () => {
          callOrder.push(1);
        }),
      };
      const sink2: LogSink = {
        logImpl: vi.fn().mockImplementation(async () => {
          callOrder.push(2);
        }),
      };
      const sink3: LogSink = {
        logImpl: vi.fn().mockImplementation(async () => {
          callOrder.push(3);
        }),
      };
      const aggregateSink = new AggregateSink([sink1, sink2, sink3]);

      // WHEN
      await aggregateSink.logImpl(createMockLogEntry());

      // THEN
      expect(callOrder).toEqual([1, 2, 3]);
    });
  });

  describe('GIVEN empty sink array', () => {
    it('THEN handles empty array without error', async () => {
      // GIVEN
      const aggregateSink = new AggregateSink([]);
      const logEntry = createMockLogEntry();

      // WHEN & THEN
      await expect(aggregateSink.logImpl(logEntry)).resolves.toBeUndefined();
    });
  });

  describe('GIVEN one sink fails', () => {
    let consoleErrorSpy: ReturnType<typeof vi.spyOn>;

    beforeEach(() => {
      consoleErrorSpy = vi.spyOn(console, 'error').mockImplementation(() => {});
    });

    it('THEN continues processing remaining sinks', async () => {
      // GIVEN
      const failingSink: LogSink = {
        logImpl: vi.fn().mockRejectedValue(new Error('Sink failure')),
      };
      const successSink1 = createMockSink();
      const successSink2 = createMockSink();
      const aggregateSink = new AggregateSink([successSink1, failingSink, successSink2]);
      const logEntry = createMockLogEntry();

      // WHEN
      await aggregateSink.logImpl(logEntry);

      // THEN
      expect(successSink1.logImpl).toHaveBeenCalledWith(logEntry);
      expect(successSink2.logImpl).toHaveBeenCalledWith(logEntry);
    });

    it('THEN logs error to console', async () => {
      // GIVEN
      const sinkError = new Error('Sink failure');
      const failingSink: LogSink = {
        logImpl: vi.fn().mockRejectedValue(sinkError),
      };
      const aggregateSink = new AggregateSink([failingSink]);
      const logEntry = createMockLogEntry();

      // WHEN
      await aggregateSink.logImpl(logEntry);

      // THEN
      expect(consoleErrorSpy).toHaveBeenCalled();
      const errorMessage = consoleErrorSpy.mock.calls[0][0] as string;
      expect(errorMessage).toContain('AggregateSink');
      expect(errorMessage).toContain('Failed to write log');
    });

    it('THEN does not throw error to caller', async () => {
      // GIVEN
      const failingSink: LogSink = {
        logImpl: vi.fn().mockRejectedValue(new Error('Sink failure')),
      };
      const aggregateSink = new AggregateSink([failingSink]);

      // WHEN & THEN
      await expect(aggregateSink.logImpl(createMockLogEntry())).resolves.toBeUndefined();
    });
  });

  describe('GIVEN error isolation', () => {
    let consoleErrorSpy: ReturnType<typeof vi.spyOn>;

    beforeEach(() => {
      consoleErrorSpy = vi.spyOn(console, 'error').mockImplementation(() => {});
    });

    it('THEN multiple sink failures do not affect each other', async () => {
      // GIVEN
      const failingSink1: LogSink = {
        logImpl: vi.fn().mockRejectedValue(new Error('Failure 1')),
      };
      const failingSink2: LogSink = {
        logImpl: vi.fn().mockRejectedValue(new Error('Failure 2')),
      };
      const successSink = createMockSink();
      const aggregateSink = new AggregateSink([failingSink1, successSink, failingSink2]);
      const logEntry = createMockLogEntry();

      // WHEN
      await aggregateSink.logImpl(logEntry);

      // THEN
      expect(failingSink1.logImpl).toHaveBeenCalledWith(logEntry);
      expect(successSink.logImpl).toHaveBeenCalledWith(logEntry);
      expect(failingSink2.logImpl).toHaveBeenCalledWith(logEntry);
      expect(consoleErrorSpy).toHaveBeenCalledTimes(2);
    });
  });

  describe('GIVEN array immutability', () => {
    it('THEN external modification of original array does not affect aggregateSink', async () => {
      // GIVEN
      const sink1 = createMockSink();
      const sink2 = createMockSink();
      const sinkArray: LogSink[] = [sink1];
      const aggregateSink = new AggregateSink(sinkArray);

      // WHEN - modify original array after construction
      sinkArray.push(sink2);
      await aggregateSink.logImpl(createMockLogEntry());

      // THEN - only the original sink should be called
      expect(sink1.logImpl).toHaveBeenCalled();
      expect(sink2.logImpl).not.toHaveBeenCalled();
    });
  });
});
