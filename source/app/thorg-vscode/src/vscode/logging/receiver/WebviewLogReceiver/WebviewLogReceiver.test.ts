import { describe, it, expect, vi, beforeEach } from 'vitest';
import { LogEntry, ClientLogOrigin, LogLevel, LogSink } from '@thorg/core-shared';
import { ExtensionMessageHandler, LogMessage, UnsubscribeFunction } from '@thorg/vscode-shared';
import { WebviewLogReceiver } from './WebviewLogReceiver';

describe('WebviewLogReceiver', () => {
  const createTestLogEntry = (): LogEntry => ({
    sequenceNum: 1,
    origin: ClientLogOrigin.WEBVIEW_MAIN,
    timestamp: '2024-01-01T00:00:00.000Z',
    logLevel: LogLevel.INFO,
    clazz: 'TestClass',
    message: 'Test message from webview',
    values: [],
  });

  const createTestLogMessage = (): LogMessage => ({
    type: 'log',
    logEntry: createTestLogEntry(),
    timestamp: Date.now(),
  });

  describe('GIVEN a mock ExtensionMessageHandler and LogSink', () => {
    let mockMessageHandler: ExtensionMessageHandler;
    let mockLogSink: LogSink;
    let mockUnsubscribe: ReturnType<typeof vi.fn>;
    let capturedLogListener: ((message: LogMessage) => void) | null;

    beforeEach(() => {
      capturedLogListener = null;
      mockUnsubscribe = vi.fn();

      mockMessageHandler = {
        on: vi.fn((type: string, listener: (message: LogMessage) => void): UnsubscribeFunction => {
          if (type === 'log') {
            capturedLogListener = listener;
          }
          return mockUnsubscribe;
        }),
        dispose: vi.fn(),
      };

      mockLogSink = {
        logImpl: vi.fn().mockResolvedValue(undefined),
      };
    });

    describe('WHEN constructed', () => {
      it('THEN registers a listener for log messages', () => {
        new WebviewLogReceiver(mockMessageHandler, mockLogSink);

        expect(mockMessageHandler.on).toHaveBeenCalledTimes(1);
        expect(mockMessageHandler.on).toHaveBeenCalledWith('log', expect.any(Function));
      });
    });

    describe('AND a WebviewLogReceiver is constructed', () => {
      let receiver: WebviewLogReceiver;

      beforeEach(() => {
        receiver = new WebviewLogReceiver(mockMessageHandler, mockLogSink);
      });

      describe('WHEN a LogMessage is received', () => {
        it('THEN forwards the logEntry to the LogSink', () => {
          const logMessage = createTestLogMessage();

          capturedLogListener?.(logMessage);

          expect(mockLogSink.logImpl).toHaveBeenCalledTimes(1);
          expect(mockLogSink.logImpl).toHaveBeenCalledWith(logMessage.logEntry);
        });
      });

      describe('WHEN dispose is called', () => {
        it('THEN unsubscribes from the message handler', () => {
          receiver.dispose();

          expect(mockUnsubscribe).toHaveBeenCalledTimes(1);
        });
      });
    });
  });
});
