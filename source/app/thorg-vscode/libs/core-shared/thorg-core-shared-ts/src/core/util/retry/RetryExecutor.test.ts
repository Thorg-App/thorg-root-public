import { describe, it, expect, vi, beforeEach } from 'vitest';
import { RetryExecutor } from './RetryExecutor';
import { RetryConfig } from './RetryConfig';
import { Out, OutFactory } from '../../logging/Out';

describe('RetryExecutor', () => {
  let mockOut: Out;
  let mockOutFactory: OutFactory;

  beforeEach(() => {
    mockOut = {
      debugNoWaiting: vi.fn(),
      infoNoWaiting: vi.fn(),
      infoHighlightNoWaiting: vi.fn(),
      errorNoWaiting: vi.fn(),
      warnNoWaiting: vi.fn(),
      dataErrorNoWaiting: vi.fn(),
    } as Out;

    mockOutFactory = {
      getOutForClass: vi.fn().mockReturnValue(mockOut),
    } as OutFactory;
  });

  const createConfig = (overrides: Partial<RetryConfig> = {}): RetryConfig => ({
    maxAttempts: 3,
    initialDelayMs: 10, // Small delay for tests using real timers
    operationName: 'testOperation',
    ...overrides,
  });

  describe('GIVEN an operation that succeeds on first attempt', () => {
    it('THEN returns the result without retrying', async () => {
      // GIVEN
      const executor = new RetryExecutor(mockOutFactory);
      const expectedResult = 'success';
      const operation = vi.fn().mockResolvedValue(expectedResult);
      const config = createConfig();

      // WHEN
      const result = await executor.execute(operation, config);

      // THEN
      expect(result).toBe(expectedResult);
      expect(operation).toHaveBeenCalledTimes(1);
    });
  });

  describe('GIVEN an operation that fails once then succeeds', () => {
    it('THEN retries and returns the successful result', async () => {
      // GIVEN
      const executor = new RetryExecutor(mockOutFactory);
      const expectedResult = 'success after retry';
      const operation = vi
        .fn()
        .mockRejectedValueOnce(new Error('transient failure'))
        .mockResolvedValueOnce(expectedResult);
      const config = createConfig();

      // WHEN
      const result = await executor.execute(operation, config);

      // THEN
      expect(result).toBe(expectedResult);
      expect(operation).toHaveBeenCalledTimes(2);
    });
  });

  describe('GIVEN an operation that fails twice then succeeds', () => {
    it('THEN retries twice and returns the successful result', async () => {
      // GIVEN
      const executor = new RetryExecutor(mockOutFactory);
      const expectedResult = 'success after two retries';
      const operation = vi
        .fn()
        .mockRejectedValueOnce(new Error('failure 1'))
        .mockRejectedValueOnce(new Error('failure 2'))
        .mockResolvedValueOnce(expectedResult);
      const config = createConfig({ maxAttempts: 3 });

      // WHEN
      const result = await executor.execute(operation, config);

      // THEN
      expect(result).toBe(expectedResult);
      expect(operation).toHaveBeenCalledTimes(3);
    });
  });

  describe('GIVEN an operation that always fails', () => {
    it('THEN throws after exhausting all attempts', async () => {
      // GIVEN
      const executor = new RetryExecutor(mockOutFactory);
      const operation = vi.fn().mockImplementation(async () => {
        throw new Error('persistent failure');
      });
      const config = createConfig({ maxAttempts: 3 });

      // WHEN / THEN
      await expect(executor.execute(operation, config)).rejects.toThrow('persistent failure');
      expect(operation).toHaveBeenCalledTimes(3);
    });
  });

  describe('GIVEN an operation that fails with non-Error', () => {
    it('THEN wraps the error as Error and throws after exhausting attempts', async () => {
      // GIVEN
      const executor = new RetryExecutor(mockOutFactory);
      const operation = vi.fn().mockImplementation(async () => {
        throw 'string error';
      });
      const config = createConfig({ maxAttempts: 2 });

      // WHEN / THEN
      await expect(executor.execute(operation, config)).rejects.toThrow('string error');
      expect(operation).toHaveBeenCalledTimes(2);
    });
  });

  describe('GIVEN exponential backoff configuration', () => {
    it('THEN delays double with each retry attempt', async () => {
      // GIVEN - use fake timers for this specific test
      vi.useFakeTimers();
      const executor = new RetryExecutor(mockOutFactory);
      const operation = vi
        .fn()
        .mockRejectedValueOnce(new Error('fail 1'))
        .mockRejectedValueOnce(new Error('fail 2'))
        .mockResolvedValueOnce('success');
      const config = createConfig({ maxAttempts: 3, initialDelayMs: 1000 });

      // WHEN
      const resultPromise = executor.execute(operation, config);

      // First call happens immediately
      await vi.advanceTimersByTimeAsync(0);
      expect(operation).toHaveBeenCalledTimes(1);

      // After 1000ms (initial delay), second attempt
      await vi.advanceTimersByTimeAsync(1000);
      expect(operation).toHaveBeenCalledTimes(2);

      // After 2000ms more (doubled delay), third attempt
      await vi.advanceTimersByTimeAsync(2000);
      expect(operation).toHaveBeenCalledTimes(3);

      // THEN
      const result = await resultPromise;
      expect(result).toBe('success');

      vi.useRealTimers();
    });
  });

  describe('GIVEN maxAttempts of 1', () => {
    it('THEN does not retry on failure', async () => {
      // GIVEN
      const executor = new RetryExecutor(mockOutFactory);
      const operation = vi.fn().mockImplementation(async () => {
        throw new Error('immediate failure');
      });
      const config = createConfig({ maxAttempts: 1 });

      // WHEN / THEN
      await expect(executor.execute(operation, config)).rejects.toThrow('immediate failure');
      expect(operation).toHaveBeenCalledTimes(1);
    });
  });
});
