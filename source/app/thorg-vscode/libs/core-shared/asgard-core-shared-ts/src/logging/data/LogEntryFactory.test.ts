import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest';
import { LogEntryFactory } from './LogEntryFactory';
import { LogLevel } from './LogLevel';
import { Val } from './Val';
import { ValType } from './ValType';

describe('LogEntryFactory', () => {
  const TEST_ORIGIN = 'test-origin';

  describe('GIVEN factory creation', () => {
    it('THEN stores the provided origin', () => {
      // GIVEN
      const factory = new LogEntryFactory(TEST_ORIGIN);

      // WHEN
      const entry = factory.createLogEntry({
        logLevel: LogLevel.INFO,
        className: 'TestClass',
        message: 'Test message',
        values: [],
      });

      // THEN
      expect(entry.origin).toBe(TEST_ORIGIN);
    });
  });

  describe('GIVEN log entry creation', () => {
    it('THEN maps all parameters to log entry', () => {
      // GIVEN
      const factory = new LogEntryFactory(TEST_ORIGIN);
      const testValues = [new Val('test-value', ValType.NOTE)];

      // WHEN
      const entry = factory.createLogEntry({
        logLevel: LogLevel.ERROR,
        className: 'MyClass',
        message: 'An error occurred',
        values: testValues,
      });

      // THEN
      expect(entry.logLevel).toBe(LogLevel.ERROR);
      expect(entry.clazz).toBe('MyClass');
      expect(entry.message).toBe('An error occurred');
      expect(entry.values).toHaveLength(1);
    });

    it('THEN serializes Val values to JSON', () => {
      // GIVEN
      const factory = new LogEntryFactory(TEST_ORIGIN);
      const testVal = new Val('my-value', ValType.NOTE, 'description', 'name');

      // WHEN
      const entry = factory.createLogEntry({
        logLevel: LogLevel.INFO,
        className: 'TestClass',
        message: 'Test',
        values: [testVal],
      });

      // THEN
      expect(entry.values[0]).toEqual(testVal.toJson());
    });

    it('THEN populates timestamp with ISO format', () => {
      // GIVEN
      const factory = new LogEntryFactory(TEST_ORIGIN);
      const beforeTime = new Date().toISOString();

      // WHEN
      const entry = factory.createLogEntry({
        logLevel: LogLevel.INFO,
        className: 'TestClass',
        message: 'Test',
        values: [],
      });

      const afterTime = new Date().toISOString();

      // THEN
      expect(entry.timestamp).toBeDefined();
      expect(entry.timestamp >= beforeTime).toBe(true);
      expect(entry.timestamp <= afterTime).toBe(true);
    });
  });

  describe('GIVEN sequence number', () => {
    it('THEN starts at zero', () => {
      // GIVEN
      const factory = new LogEntryFactory(TEST_ORIGIN);

      // WHEN
      const entry = factory.createLogEntry({
        logLevel: LogLevel.INFO,
        className: 'TestClass',
        message: 'First message',
        values: [],
      });

      // THEN
      expect(entry.sequenceNum).toBe(0);
    });

    it('THEN increments with each call', () => {
      // GIVEN
      const factory = new LogEntryFactory(TEST_ORIGIN);

      // WHEN
      const entry1 = factory.createLogEntry({
        logLevel: LogLevel.INFO,
        className: 'TestClass',
        message: 'First',
        values: [],
      });
      const entry2 = factory.createLogEntry({
        logLevel: LogLevel.INFO,
        className: 'TestClass',
        message: 'Second',
        values: [],
      });
      const entry3 = factory.createLogEntry({
        logLevel: LogLevel.INFO,
        className: 'TestClass',
        message: 'Third',
        values: [],
      });

      // THEN
      expect(entry1.sequenceNum).toBe(0);
      expect(entry2.sequenceNum).toBe(1);
      expect(entry3.sequenceNum).toBe(2);
    });

    it('THEN each factory instance has independent counter', () => {
      // GIVEN
      const factory1 = new LogEntryFactory('origin-1');
      const factory2 = new LogEntryFactory('origin-2');

      // WHEN
      const entry1a = factory1.createLogEntry({
        logLevel: LogLevel.INFO,
        className: 'TestClass',
        message: 'From factory 1',
        values: [],
      });
      const entry2a = factory2.createLogEntry({
        logLevel: LogLevel.INFO,
        className: 'TestClass',
        message: 'From factory 2',
        values: [],
      });
      const entry1b = factory1.createLogEntry({
        logLevel: LogLevel.INFO,
        className: 'TestClass',
        message: 'From factory 1 again',
        values: [],
      });

      // THEN
      expect(entry1a.sequenceNum).toBe(0);
      expect(entry2a.sequenceNum).toBe(0);
      expect(entry1b.sequenceNum).toBe(1);
    });
  });
});
