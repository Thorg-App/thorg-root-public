import { describe, it, expect, vi, beforeEach } from 'vitest';
import { LogEntry, ClientLogOrigin, LogLevel } from '@thorg/core-shared';
import { WebviewLogSink } from './WebviewLogSink';
import { WebviewApi } from '../messaging/WebviewMessageHandler';

describe('WebviewLogSink', () => {
  const createMockVscodeApi = (): WebviewApi<unknown> => ({
    postMessage: vi.fn(),
    getState: vi.fn(),
    setState: vi.fn(),
  });

  const createTestLogEntry = (): LogEntry => ({
    sequenceNum: 1,
    origin: ClientLogOrigin.WEBVIEW_MAIN,
    timestamp: '2024-01-01T00:00:00.000Z',
    logLevel: LogLevel.INFO,
    clazz: 'TestClass',
    message: 'Test message',
    values: [],
  });

  describe('GIVEN a WebviewLogSink with a mock vscodeApi', () => {
    let mockVscodeApi: WebviewApi<unknown>;
    let sink: WebviewLogSink;

    beforeEach(() => {
      mockVscodeApi = createMockVscodeApi();
      sink = new WebviewLogSink(mockVscodeApi);
    });

    describe('WHEN logImpl is called with a LogEntry', () => {
      it('THEN postMessage is called with a LogMessage containing the LogEntry', async () => {
        const logEntry = createTestLogEntry();

        await sink.logImpl(logEntry);

        expect(mockVscodeApi.postMessage).toHaveBeenCalledTimes(1);
        const calledWithMessage = (mockVscodeApi.postMessage as ReturnType<typeof vi.fn>).mock
          .calls[0][0] as { type: string; logEntry: LogEntry; timestamp: number };

        expect(calledWithMessage.type).toBe('log');
        expect(calledWithMessage.logEntry).toBe(logEntry);
        expect(typeof calledWithMessage.timestamp).toBe('number');
      });
    });

    describe('WHEN postMessage throws an error', () => {
      it('THEN the error is caught and does not propagate', async () => {
        const logEntry = createTestLogEntry();
        const consoleErrorSpy = vi.spyOn(console, 'error').mockImplementation(() => {});
        (mockVscodeApi.postMessage as ReturnType<typeof vi.fn>).mockImplementation(() => {
          throw new Error('postMessage failed');
        });

        // Should not throw
        await expect(sink.logImpl(logEntry)).resolves.toBeUndefined();

        expect(consoleErrorSpy).toHaveBeenCalledWith(
          '[WebviewLogSink] Failed to send log message to extension:',
          expect.any(Error),
        );

        consoleErrorSpy.mockRestore();
      });
    });
  });
});
