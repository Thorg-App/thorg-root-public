import { describe, it, expect, beforeEach, afterEach, vi } from 'vitest';
import { throttleDiscarding } from './throttleDiscarding';
import { ThrottleDiscardingOptions } from './data/ThrottleDiscardingOptions';

describe('throttleDiscarding', () => {
  beforeEach(() => {
    vi.useFakeTimers();
  });

  afterEach(() => {
    vi.useRealTimers();
  });

  describe('Basic Throttling Behavior', () => {
    it('should execute function immediately on first call', () => {
      // GIVEN a throttled function with 1000ms interval
      const mockFn = vi.fn((x: number) => x * 2);
      const options: ThrottleDiscardingOptions = { intervalMs: 1000 };
      const throttled = throttleDiscarding(mockFn, options);

      // WHEN calling the function for the first time
      const result = throttled(5);

      // THEN it should execute and return the result
      expect(result.executed).toBe(true);
      expect(result.value).toBe(10);
      expect(mockFn).toHaveBeenCalledTimes(1);
      expect(mockFn).toHaveBeenCalledWith(5);
    });

    it('should discard calls within the throttle interval', () => {
      // GIVEN a throttled function with 1000ms interval
      const mockFn = vi.fn((x: number) => x * 2);
      const options: ThrottleDiscardingOptions = { intervalMs: 1000 };
      const throttled = throttleDiscarding(mockFn, options);

      // WHEN calling the function multiple times within the interval
      const result1 = throttled(5);
      const result2 = throttled(10);
      const result3 = throttled(15);

      // THEN only the first call should execute
      expect(result1.executed).toBe(true);
      expect(result1.value).toBe(10);
      expect(result2.executed).toBe(false);
      expect(result2.value).toBeUndefined();
      expect(result3.executed).toBe(false);
      expect(result3.value).toBeUndefined();
      expect(mockFn).toHaveBeenCalledTimes(1);
    });

    it('should allow execution after throttle interval has passed', () => {
      // GIVEN a throttled function with 1000ms interval
      const mockFn = vi.fn((x: number) => x * 2);
      const options: ThrottleDiscardingOptions = { intervalMs: 1000 };
      const throttled = throttleDiscarding(mockFn, options);

      // WHEN calling function, advancing time, then calling again
      const result1 = throttled(5);

      vi.advanceTimersByTime(1000);

      const result2 = throttled(10);

      // THEN both calls should execute
      expect(result1.executed).toBe(true);
      expect(result1.value).toBe(10);
      expect(result2.executed).toBe(true);
      expect(result2.value).toBe(20);
      expect(mockFn).toHaveBeenCalledTimes(2);
    });

    it('should discard calls just before interval completion', () => {
      // GIVEN a throttled function with 1000ms interval
      const mockFn = vi.fn((x: number) => x * 2);
      const options: ThrottleDiscardingOptions = { intervalMs: 1000 };
      const throttled = throttleDiscarding(mockFn, options);

      // WHEN calling function, advancing time by 999ms, then calling again
      const result1 = throttled(5);

      vi.advanceTimersByTime(999);

      const result2 = throttled(10);

      // THEN first call executes, second is discarded
      expect(result1.executed).toBe(true);
      expect(result1.value).toBe(10);
      expect(result2.executed).toBe(false);
      expect(result2.value).toBeUndefined();
      expect(mockFn).toHaveBeenCalledTimes(1);
    });
  });

  describe('Function Behavior Preservation', () => {
    it('should preserve function arguments correctly', () => {
      // GIVEN a throttled function that takes multiple arguments
      const mockFn = vi.fn((a: number, b: string, c: boolean) => `${a}-${b}-${c}`);
      const options: ThrottleDiscardingOptions = { intervalMs: 1000 };
      const throttled = throttleDiscarding(mockFn, options);

      // WHEN calling with multiple arguments
      const result = throttled(42, 'test', true);

      // THEN arguments should be passed correctly
      expect(result.executed).toBe(true);
      expect(result.value).toBe('42-test-true');
      expect(mockFn).toHaveBeenCalledWith(42, 'test', true);
    });

    it('should preserve this context when called as method', () => {
      // GIVEN an object with a throttled method
      const obj = {
        multiplier: 3,
        multiply(x: number) {
          return x * this.multiplier;
        },
      };

      const options: ThrottleDiscardingOptions = { intervalMs: 1000 };
      const throttledMethod = throttleDiscarding(obj.multiply, options);

      // WHEN calling the throttled method with proper context
      const result = throttledMethod.call(obj, 5);

      // THEN this context should be preserved
      expect(result.executed).toBe(true);
      expect(result.value).toBe(15);
    });

    it('should handle functions with no return value', () => {
      // GIVEN a throttled function that returns void
      const mockFn = vi.fn((value: string) => {
        console.log(value);
      });
      const options: ThrottleDiscardingOptions = { intervalMs: 1000 };
      const throttled = throttleDiscarding(mockFn, options);

      // WHEN calling the function
      const result = throttled('test');

      // THEN it should execute and return undefined
      expect(result.executed).toBe(true);
      expect(result.value).toBeUndefined();
      expect(mockFn).toHaveBeenCalledWith('test');
    });

    it('should handle functions that throw errors', () => {
      // GIVEN a throttled function that throws an error
      const mockFn = vi.fn(() => {
        throw new Error('Test error');
      });
      const options: ThrottleDiscardingOptions = { intervalMs: 1000 };
      const throttled = throttleDiscarding(mockFn, options);

      // WHEN calling the function
      // THEN it should throw the error
      expect(() => throttled()).toThrow('Test error');
      expect(mockFn).toHaveBeenCalledTimes(1);
    });
  });

  describe('Edge Cases and Timing', () => {
    it('should handle zero interval correctly', () => {
      // GIVEN a throttled function with 0ms interval
      const mockFn = vi.fn((x: number) => x);
      const options: ThrottleDiscardingOptions = { intervalMs: 0 };
      const throttled = throttleDiscarding(mockFn, options);

      // WHEN calling the function multiple times
      const result1 = throttled(1);
      const result2 = throttled(2);
      const result3 = throttled(3);

      // THEN all calls should execute (no throttling with 0 interval)
      expect(result1.executed).toBe(true);
      expect(result2.executed).toBe(true);
      expect(result3.executed).toBe(true);
      expect(mockFn).toHaveBeenCalledTimes(3);
    });

    it('should handle very large intervals', () => {
      // GIVEN a throttled function with very large interval
      const mockFn = vi.fn((x: number) => x);
      const options: ThrottleDiscardingOptions = { intervalMs: 999999999 };
      const throttled = throttleDiscarding(mockFn, options);

      // WHEN calling the function multiple times
      const result1 = throttled(1);
      const result2 = throttled(2);

      // THEN only first call should execute
      expect(result1.executed).toBe(true);
      expect(result2.executed).toBe(false);
      expect(mockFn).toHaveBeenCalledTimes(1);
    });

    it('should handle rapid successive calls correctly', () => {
      // GIVEN a throttled function with 100ms interval
      const mockFn = vi.fn((x: number) => x);
      const options: ThrottleDiscardingOptions = { intervalMs: 100 };
      const throttled = throttleDiscarding(mockFn, options);

      // WHEN making rapid successive calls
      const results = [];
      for (let i = 0; i < 10; i++) {
        results.push(throttled(i));
        vi.advanceTimersByTime(10); // 10ms between calls
      }

      // THEN only the first call should execute
      expect(results[0].executed).toBe(true);
      for (let i = 1; i < 10; i++) {
        expect(results[i].executed).toBe(false);
      }
      expect(mockFn).toHaveBeenCalledTimes(1);
    });

    it('should reset throttling after sufficient time has passed', () => {
      // GIVEN a throttled function with 100ms interval
      const mockFn = vi.fn((x: number) => x * 2);
      const options: ThrottleDiscardingOptions = { intervalMs: 100 };
      const throttled = throttleDiscarding(mockFn, options);

      // WHEN calling, waiting, and calling again multiple times
      const result1 = throttled(1);

      vi.advanceTimersByTime(100);
      const result2 = throttled(2);

      vi.advanceTimersByTime(100);
      const result3 = throttled(3);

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
    it('should maintain separate throttling state for different instances', () => {
      // GIVEN two separate throttled instances of the same function
      const mockFn = vi.fn((x: number) => x);
      const options: ThrottleDiscardingOptions = { intervalMs: 1000 };
      const throttled1 = throttleDiscarding(mockFn, options);
      const throttled2 = throttleDiscarding(mockFn, options);

      // WHEN calling both instances
      const result1 = throttled1(1);
      const result2 = throttled2(2);

      // THEN both should execute independently
      expect(result1.executed).toBe(true);
      expect(result1.value).toBe(1);
      expect(result2.executed).toBe(true);
      expect(result2.value).toBe(2);
      expect(mockFn).toHaveBeenCalledTimes(2);
    });

    it('should handle different intervals for different instances', () => {
      // GIVEN two throttled instances with different intervals
      const mockFn = vi.fn((x: number) => x);
      const throttled1 = throttleDiscarding(mockFn, { intervalMs: 100 });
      const throttled2 = throttleDiscarding(mockFn, { intervalMs: 200 });

      // WHEN calling both, advancing time, and calling again
      throttled1(1);
      throttled2(1);

      vi.advanceTimersByTime(150);

      const result1 = throttled1(2);
      const result2 = throttled2(2);

      // THEN first instance should allow execution, second should not
      expect(result1.executed).toBe(true);
      expect(result2.executed).toBe(false);
    });
  });

  describe('Type Safety and Return Types', () => {
    it('should preserve return type for number functions', () => {
      // GIVEN a throttled function returning a number
      const numberFn = (x: number) => x * 2;
      const throttled = throttleDiscarding(numberFn, { intervalMs: 1000 });

      // WHEN calling the function
      const result = throttled(5);

      // THEN the result type should be preserved
      expect(result.executed).toBe(true);
      if (result.executed) {
        expect(typeof result.value).toBe('number');
        expect(result.value).toBe(10);
      }
    });

    it('should preserve return type for string functions', () => {
      // GIVEN a throttled function returning a string
      const stringFn = (x: string) => `Hello, ${x}!`;
      const throttled = throttleDiscarding(stringFn, { intervalMs: 1000 });

      // WHEN calling the function
      const result = throttled('World');

      // THEN the result type should be preserved
      expect(result.executed).toBe(true);
      if (result.executed) {
        expect(typeof result.value).toBe('string');
        expect(result.value).toBe('Hello, World!');
      }
    });

    it('should preserve return type for object functions', () => {
      // GIVEN a throttled function returning an object
      const objectFn = (name: string, age: number) => ({ name, age, isValid: true });
      const throttled = throttleDiscarding(objectFn, { intervalMs: 1000 });

      // WHEN calling the function
      const result = throttled('John', 30);

      // THEN the result type should be preserved
      expect(result.executed).toBe(true);
      if (result.executed) {
        expect(typeof result.value).toBe('object');
        expect(result.value).toEqual({ name: 'John', age: 30, isValid: true });
      }
    });
  });
});
