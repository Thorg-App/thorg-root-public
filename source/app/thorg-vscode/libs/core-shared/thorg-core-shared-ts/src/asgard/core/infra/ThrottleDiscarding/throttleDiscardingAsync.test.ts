import { describe, it, expect, beforeEach, afterEach, vi } from 'vitest';
import { throttleDiscardingAsync } from './throttleDiscardingAsync';
import { ThrottleDiscardingOptions } from './data/ThrottleDiscardingOptions';

describe('throttleDiscardingAsync', () => {
  beforeEach(() => {
    vi.useFakeTimers();
  });

  afterEach(() => {
    vi.useRealTimers();
  });

  describe('Basic Throttling Behavior', () => {
    it('should execute async function immediately on first call', async () => {
      // GIVEN a throttled async function with 1000ms interval
      const mockFn = vi.fn(async (x: number) => x * 2);
      const options: ThrottleDiscardingOptions = { intervalMs: 1000 };
      const throttled = throttleDiscardingAsync(mockFn, options);

      // WHEN calling the function for the first time
      const result = await throttled(5);

      // THEN it should execute and return the result
      expect(result.executed).toBe(true);
      expect(result.value).toBe(10);
      expect(mockFn).toHaveBeenCalledTimes(1);
      expect(mockFn).toHaveBeenCalledWith(5);
    });

    it('should discard calls within the throttle interval', async () => {
      // GIVEN a throttled async function with 1000ms interval
      const mockFn = vi.fn(async (x: number) => x * 2);
      const options: ThrottleDiscardingOptions = { intervalMs: 1000 };
      const throttled = throttleDiscardingAsync(mockFn, options);

      // WHEN calling the function multiple times within the interval
      const result1Promise = throttled(5);
      const result2Promise = throttled(10);
      const result3Promise = throttled(15);

      const [result1, result2, result3] = await Promise.all([result1Promise, result2Promise, result3Promise]);

      // THEN only the first call should execute
      expect(result1.executed).toBe(true);
      expect(result1.value).toBe(10);
      expect(result2.executed).toBe(false);
      expect(result2.value).toBeUndefined();
      expect(result3.executed).toBe(false);
      expect(result3.value).toBeUndefined();
      expect(mockFn).toHaveBeenCalledTimes(1);
    });

    it('should allow execution after throttle interval has passed', async () => {
      // GIVEN a throttled async function with 1000ms interval
      const mockFn = vi.fn(async (x: number) => x * 2);
      const options: ThrottleDiscardingOptions = { intervalMs: 1000 };
      const throttled = throttleDiscardingAsync(mockFn, options);

      // WHEN calling function, advancing time, then calling again
      const result1 = await throttled(5);

      vi.advanceTimersByTime(1000);

      const result2 = await throttled(10);

      // THEN both calls should execute
      expect(result1.executed).toBe(true);
      expect(result1.value).toBe(10);
      expect(result2.executed).toBe(true);
      expect(result2.value).toBe(20);
      expect(mockFn).toHaveBeenCalledTimes(2);
    });

    it('should discard calls just before interval completion', async () => {
      // GIVEN a throttled async function with 1000ms interval
      const mockFn = vi.fn(async (x: number) => x * 2);
      const options: ThrottleDiscardingOptions = { intervalMs: 1000 };
      const throttled = throttleDiscardingAsync(mockFn, options);

      // WHEN calling function, advancing time by 999ms, then calling again
      const result1 = await throttled(5);

      vi.advanceTimersByTime(999);

      const result2 = await throttled(10);

      // THEN first call executes, second is discarded
      expect(result1.executed).toBe(true);
      expect(result1.value).toBe(10);
      expect(result2.executed).toBe(false);
      expect(result2.value).toBeUndefined();
      expect(mockFn).toHaveBeenCalledTimes(1);
    });
  });

  describe('Async Function Behavior Preservation', () => {
    it('should preserve async function arguments correctly', async () => {
      // GIVEN a throttled async function that takes multiple arguments
      const mockFn = vi.fn(async (a: number, b: string, c: boolean) => `${a}-${b}-${c}`);
      const options: ThrottleDiscardingOptions = { intervalMs: 1000 };
      const throttled = throttleDiscardingAsync(mockFn, options);

      // WHEN calling with multiple arguments
      const result = await throttled(42, 'test', true);

      // THEN arguments should be passed correctly
      expect(result.executed).toBe(true);
      expect(result.value).toBe('42-test-true');
      expect(mockFn).toHaveBeenCalledWith(42, 'test', true);
    });

    it('should preserve this context when called as method', async () => {
      // GIVEN an object with a throttled async method
      const obj = {
        multiplier: 3,
        async multiply(x: number) {
          return x * this.multiplier;
        },
      };

      const options: ThrottleDiscardingOptions = { intervalMs: 1000 };
      const throttledMethod = throttleDiscardingAsync(obj.multiply, options);

      // WHEN calling the throttled method with proper context
      const result = await throttledMethod.call(obj, 5);

      // THEN this context should be preserved
      expect(result.executed).toBe(true);
      expect(result.value).toBe(15);
    });

    it('should handle async functions with no return value', async () => {
      // GIVEN a throttled async function that returns void
      const mockFn = vi.fn(async (value: string) => {
        console.log(value);
      });
      const options: ThrottleDiscardingOptions = { intervalMs: 1000 };
      const throttled = throttleDiscardingAsync(mockFn, options);

      // WHEN calling the function
      const result = await throttled('test');

      // THEN it should execute and return undefined
      expect(result.executed).toBe(true);
      expect(result.value).toBeUndefined();
      expect(mockFn).toHaveBeenCalledWith('test');
    });

    it('should handle async functions that throw errors', async () => {
      // GIVEN a throttled async function that throws an error
      const mockFn = vi.fn(async () => {
        throw new Error('Test async error');
      });
      const options: ThrottleDiscardingOptions = { intervalMs: 1000 };
      const throttled = throttleDiscardingAsync(mockFn, options);

      // WHEN calling the function
      // THEN it should reject with the error
      await expect(throttled()).rejects.toThrow('Test async error');
      expect(mockFn).toHaveBeenCalledTimes(1);
    });

    it('should handle async functions that reject', async () => {
      // GIVEN a throttled async function that rejects
      const mockFn = vi.fn(async () => {
        return Promise.reject(new Error('Async rejection'));
      });
      const options: ThrottleDiscardingOptions = { intervalMs: 1000 };
      const throttled = throttleDiscardingAsync(mockFn, options);

      // WHEN calling the function
      // THEN it should reject with the error
      await expect(throttled()).rejects.toThrow('Async rejection');
      expect(mockFn).toHaveBeenCalledTimes(1);
    });
  });

  describe('Async Timing and Concurrency', () => {
    it('should handle slow async functions correctly', async () => {
      // GIVEN a slow async function with throttling
      const mockFn = vi.fn(async (x: number) => {
        await new Promise((resolve) => setTimeout(resolve, 500));
        return x * 2;
      });
      const options: ThrottleDiscardingOptions = { intervalMs: 1000 };
      const throttled = throttleDiscardingAsync(mockFn, options);

      // WHEN calling the function multiple times quickly
      const result1Promise = throttled(5);
      const result2Promise = throttled(10);

      // Advance time to allow promises to resolve
      vi.advanceTimersByTime(500);

      const [result1, result2] = await Promise.all([result1Promise, result2Promise]);

      // THEN only the first call should execute
      expect(result1.executed).toBe(true);
      expect(result1.value).toBe(10);
      expect(result2.executed).toBe(false);
      expect(result2.value).toBeUndefined();
      expect(mockFn).toHaveBeenCalledTimes(1);
    });

    it('should throttle based on call time, not completion time', async () => {
      // GIVEN a slow async function that takes longer than throttle interval
      const mockFn = vi.fn(async (x: number) => {
        await new Promise((resolve) => setTimeout(resolve, 2000));
        return x * 2;
      });
      const options: ThrottleDiscardingOptions = { intervalMs: 1000 };
      const throttled = throttleDiscardingAsync(mockFn, options);

      // WHEN calling function, waiting 1.5 seconds, then calling again
      const result1Promise = throttled(5);

      vi.advanceTimersByTime(1500);

      const result2Promise = throttled(10);

      // Advance time to allow promises to resolve
      vi.advanceTimersByTime(2000);

      const [result1, result2] = await Promise.all([result1Promise, result2Promise]);

      // THEN both calls should execute (throttling based on call time)
      expect(result1.executed).toBe(true);
      expect(result1.value).toBe(10);
      expect(result2.executed).toBe(true);
      expect(result2.value).toBe(20);
      expect(mockFn).toHaveBeenCalledTimes(2);
    });

    it('should handle concurrent calls with proper promise resolution', async () => {
      // GIVEN a throttled async function
      const mockFn = vi.fn(async (x: number) => {
        await new Promise((resolve) => setTimeout(resolve, 100));
        return x * 2;
      });
      const options: ThrottleDiscardingOptions = { intervalMs: 1000 };
      const throttled = throttleDiscardingAsync(mockFn, options);

      // WHEN making multiple concurrent calls
      const promises = [throttled(1), throttled(2), throttled(3), throttled(4), throttled(5)];

      vi.advanceTimersByTime(100);

      const results = await Promise.all(promises);

      // THEN only the first call should execute, all promises should resolve
      expect(results[0].executed).toBe(true);
      expect(results[0].value).toBe(2);
      for (let i = 1; i < results.length; i++) {
        expect(results[i].executed).toBe(false);
        expect(results[i].value).toBeUndefined();
      }
      expect(mockFn).toHaveBeenCalledTimes(1);
    });
  });

  describe('Edge Cases and Timing', () => {
    it('should handle zero interval correctly', async () => {
      // GIVEN a throttled async function with 0ms interval
      const mockFn = vi.fn(async (x: number) => x);
      const options: ThrottleDiscardingOptions = { intervalMs: 0 };
      const throttled = throttleDiscardingAsync(mockFn, options);

      // WHEN calling the function multiple times
      const results = await Promise.all([throttled(1), throttled(2), throttled(3)]);

      // THEN all calls should execute (no throttling with 0 interval)
      expect(results[0].executed).toBe(true);
      expect(results[1].executed).toBe(true);
      expect(results[2].executed).toBe(true);
      expect(mockFn).toHaveBeenCalledTimes(3);
    });

    it('should handle very large intervals', async () => {
      // GIVEN a throttled async function with very large interval
      const mockFn = vi.fn(async (x: number) => x);
      const options: ThrottleDiscardingOptions = { intervalMs: 999999999 };
      const throttled = throttleDiscardingAsync(mockFn, options);

      // WHEN calling the function multiple times
      const [result1, result2] = await Promise.all([throttled(1), throttled(2)]);

      // THEN only first call should execute
      expect(result1.executed).toBe(true);
      expect(result2.executed).toBe(false);
      expect(mockFn).toHaveBeenCalledTimes(1);
    });

    it('should reset throttling after sufficient time has passed', async () => {
      // GIVEN a throttled async function with 100ms interval
      const mockFn = vi.fn(async (x: number) => x * 2);
      const options: ThrottleDiscardingOptions = { intervalMs: 100 };
      const throttled = throttleDiscardingAsync(mockFn, options);

      // WHEN calling, waiting, and calling again multiple times
      const result1 = await throttled(1);

      vi.advanceTimersByTime(100);
      const result2 = await throttled(2);

      vi.advanceTimersByTime(100);
      const result3 = await throttled(3);

      // THEN each call after the interval should execute
      expect(result1.executed).toBe(true);
      expect(result1.value).toBe(2);
      expect(result2.executed).toBe(true);
      expect(result2.value).toBe(4);
      expect(result3.executed).toBe(true);
      expect(result3.value).toBe(6);
      expect(mockFn).toHaveBeenCalledTimes(3);
    });
  });

  describe('Multiple Instance Independence', () => {
    it('should maintain separate throttling state for different instances', async () => {
      // GIVEN two separate throttled instances of the same async function
      const mockFn = vi.fn(async (x: number) => x);
      const options: ThrottleDiscardingOptions = { intervalMs: 1000 };
      const throttled1 = throttleDiscardingAsync(mockFn, options);
      const throttled2 = throttleDiscardingAsync(mockFn, options);

      // WHEN calling both instances
      const [result1, result2] = await Promise.all([throttled1(1), throttled2(2)]);

      // THEN both should execute independently
      expect(result1.executed).toBe(true);
      expect(result1.value).toBe(1);
      expect(result2.executed).toBe(true);
      expect(result2.value).toBe(2);
      expect(mockFn).toHaveBeenCalledTimes(2);
    });

    it('should handle different intervals for different instances', async () => {
      // GIVEN two throttled instances with different intervals
      const mockFn = vi.fn(async (x: number) => x);
      const throttled1 = throttleDiscardingAsync(mockFn, { intervalMs: 100 });
      const throttled2 = throttleDiscardingAsync(mockFn, { intervalMs: 200 });

      // WHEN calling both, advancing time, and calling again
      await throttled1(1);
      await throttled2(1);

      vi.advanceTimersByTime(150);

      const [result1, result2] = await Promise.all([throttled1(2), throttled2(2)]);

      // THEN first instance should allow execution, second should not
      expect(result1.executed).toBe(true);
      expect(result2.executed).toBe(false);
    });
  });

  describe('Type Safety and Return Types', () => {
    it('should preserve return type for async number functions', async () => {
      // GIVEN a throttled async function returning a number
      const numberFn = async (x: number) => x * 2;
      const throttled = throttleDiscardingAsync(numberFn, { intervalMs: 1000 });

      // WHEN calling the function
      const result = await throttled(5);

      // THEN the result type should be preserved
      expect(result.executed).toBe(true);
      if (result.executed) {
        expect(typeof result.value).toBe('number');
        expect(result.value).toBe(10);
      }
    });

    it('should preserve return type for async string functions', async () => {
      // GIVEN a throttled async function returning a string
      const stringFn = async (x: string) => `Hello, ${x}!`;
      const throttled = throttleDiscardingAsync(stringFn, { intervalMs: 1000 });

      // WHEN calling the function
      const result = await throttled('World');

      // THEN the result type should be preserved
      expect(result.executed).toBe(true);
      if (result.executed) {
        expect(typeof result.value).toBe('string');
        expect(result.value).toBe('Hello, World!');
      }
    });

    it('should preserve return type for async object functions', async () => {
      // GIVEN a throttled async function returning an object
      const objectFn = async (name: string, age: number) => ({ name, age, isValid: true });
      const throttled = throttleDiscardingAsync(objectFn, { intervalMs: 1000 });

      // WHEN calling the function
      const result = await throttled('John', 30);

      // THEN the result type should be preserved
      expect(result.executed).toBe(true);
      if (result.executed) {
        expect(typeof result.value).toBe('object');
        expect(result.value).toEqual({ name: 'John', age: 30, isValid: true });
      }
    });

    it('should handle async functions returning promises', async () => {
      // GIVEN a throttled async function that returns a resolved promise
      const promiseFn = async (x: number) => Promise.resolve(x * 3);
      const throttled = throttleDiscardingAsync(promiseFn, { intervalMs: 1000 });

      // WHEN calling the function
      const result = await throttled(4);

      // THEN the promise should be resolved and result preserved
      expect(result.executed).toBe(true);
      if (result.executed) {
        expect(result.value).toBe(12);
      }
    });
  });

  describe('Real-world Scenarios', () => {
    it('should handle API call throttling scenario', async () => {
      // GIVEN a simulated API call function
      const apiCall = vi.fn(async (userId: string) => {
        return { user: userId, data: 'some data' };
      });
      const throttledApiCall = throttleDiscardingAsync(apiCall, { intervalMs: 1000 });

      // WHEN making rapid API calls
      const results = await Promise.all([
        throttledApiCall('user1'),
        throttledApiCall('user2'),
        throttledApiCall('user3'),
      ]);

      // THEN only the first call should execute
      expect(results[0].executed).toBe(true);
      expect(results[0].value).toEqual({ user: 'user1', data: 'some data' });
      expect(results[1].executed).toBe(false);
      expect(results[2].executed).toBe(false);
      expect(apiCall).toHaveBeenCalledTimes(1);
    });

    it('should handle search input debouncing scenario', async () => {
      // GIVEN a simulated search function
      const searchFn = vi.fn(async (query: string) => {
        return { results: [`Result for ${query}`] };
      });
      const throttledSearch = throttleDiscardingAsync(searchFn, { intervalMs: 300 });

      // WHEN simulating rapid typing
      const searchPromises = [throttledSearch('a'), throttledSearch('ab'), throttledSearch('abc')];

      const results = await Promise.all(searchPromises);

      // Advance time and make another search
      vi.advanceTimersByTime(300);
      const finalResult = await throttledSearch('final');

      // THEN only first and final searches should execute
      expect(results[0].executed).toBe(true);
      expect(results[1].executed).toBe(false);
      expect(results[2].executed).toBe(false);
      expect(finalResult.executed).toBe(true);
      expect(searchFn).toHaveBeenCalledTimes(2);
    });
  });
});
