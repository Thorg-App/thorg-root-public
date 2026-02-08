import { describe, it, expect } from 'vitest';
import { processSettleResponse, processSettleError } from './processSettleResponse';

describe('processSettleResponse', () => {
  describe('GIVEN server returns settled=true', () => {
    it('THEN returns SETTLED outcome', () => {
      // WHEN
      const result = processSettleResponse({ settled: true }, 'Indexing notes');

      // THEN
      expect(result.result.outcome).toBe('SETTLED');
    });

    it('THEN does not include failureMessage', () => {
      // WHEN
      const result = processSettleResponse({ settled: true }, 'Indexing notes');

      // THEN
      expect(result.result.failureMessage).toBeUndefined();
    });

    it('THEN does not require user notification', () => {
      // WHEN
      const result = processSettleResponse({ settled: true }, 'Indexing notes');

      // THEN
      expect(result.notifyUserMessage).toBeUndefined();
    });
  });

  describe('GIVEN server returns settled=false', () => {
    it('THEN returns TIMED_OUT outcome', () => {
      // WHEN
      const result = processSettleResponse({ settled: false }, 'Registering vault');

      // THEN
      expect(result.result.outcome).toBe('TIMED_OUT');
    });

    it('THEN includes operation context in failureMessage', () => {
      // WHEN
      const result = processSettleResponse({ settled: false }, 'Registering vault');

      // THEN
      expect(result.result.failureMessage).toBe('Registering vault - timed out waiting for completion');
    });

    it('THEN requires user notification with same message', () => {
      // WHEN
      const result = processSettleResponse({ settled: false }, 'Registering vault');

      // THEN
      expect(result.notifyUserMessage).toBe('Registering vault - timed out waiting for completion');
    });
  });
});

describe('processSettleError', () => {
  describe('GIVEN an error occurs', () => {
    it('THEN returns ERROR outcome', () => {
      // WHEN
      const result = processSettleError(new Error('Connection failed'), 'Syncing vault');

      // THEN
      expect(result.result.outcome).toBe('ERROR');
    });

    it('THEN includes operation context in failureMessage', () => {
      // WHEN
      const result = processSettleError(new Error('Connection failed'), 'Syncing vault');

      // THEN
      expect(result.result.failureMessage).toBe('Syncing vault - error waiting for completion');
    });

    it('THEN requires user notification with same message', () => {
      // WHEN
      const result = processSettleError(new Error('Connection failed'), 'Syncing vault');

      // THEN
      expect(result.notifyUserMessage).toBe('Syncing vault - error waiting for completion');
    });
  });
});
