import { describe, it, expect } from 'vitest';
import { ClientLogOrigin, LogEntry, LogLevel } from '@thorg/core-shared';
import {
  LogMessage,
  isExtensionToWebviewMessage,
  isWebviewToExtensionMessage,
  type UnsubscribeFunction,
} from './types';

const createTestLogEntry = (): LogEntry => ({
  sequenceNum: 1,
  origin: ClientLogOrigin.WEBVIEW_MAIN,
  timestamp: '2024-01-01T00:00:00.000Z',
  logLevel: LogLevel.INFO,
  clazz: 'TestClass',
  message: 'Test message',
  values: [],
});

describe('Message Types', () => {
  describe('Type Guards', () => {
    it('should correctly identify webview to extension messages', () => {
      const logMessage: LogMessage = {
        type: 'log',
        logEntry: createTestLogEntry(),
      };

      expect(isWebviewToExtensionMessage(logMessage)).toBe(true);
      expect(isExtensionToWebviewMessage(logMessage)).toBe(false);
    });

    it('isExtensionToWebviewMessage always returns false (direction intentionally disabled)', () => {
      const logMessage: LogMessage = {
        type: 'log',
        logEntry: createTestLogEntry(),
      };

      // ExtensionToWebviewMessage is `never`, so isExtensionToWebviewMessage always returns false
      expect(isExtensionToWebviewMessage(logMessage)).toBe(false);
    });
  });

  describe('Message Creation', () => {
    it('should create valid LogMessage with LogEntry', () => {
      const logEntry = createTestLogEntry();
      const message: LogMessage = {
        type: 'log',
        logEntry,
      };

      expect(message.type).toBe('log');
      expect(message.logEntry).toBe(logEntry);
      expect(message.logEntry.clazz).toBe('TestClass');
      expect(message.logEntry.message).toBe('Test message');
    });
  });

  describe('UnsubscribeFunction', () => {
    it('should create valid unsubscribe function', () => {
      let isSubscribed = true;
      const unsubscribe: UnsubscribeFunction = () => {
        isSubscribed = false;
      };

      expect(isSubscribed).toBe(true);
      unsubscribe();
      expect(isSubscribed).toBe(false);
    });
  });
});
