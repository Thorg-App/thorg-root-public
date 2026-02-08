import { describe, it, expect } from 'vitest';
import { lazy } from './lazy';

describe('lazy', () => {
  it('should return the computed value', () => {
    const getValue = lazy(() => 42);

    expect(getValue()).toBe(42);
  });

  it('should call initializer only once', () => {
    let callCount = 0;
    const getValue = lazy(() => {
      callCount++;
      return 'computed value';
    });

    getValue();
    getValue();
    getValue();

    expect(callCount).toBe(1);
  });

  it('should work with different return types', () => {
    const getString = lazy(() => 'hello world');
    const getNumber = lazy(() => 123);
    const getBoolean = lazy(() => true);
    const getArray = lazy(() => [1, 2, 3]);

    expect(getString()).toBe('hello world');
    expect(getNumber()).toBe(123);
    expect(getBoolean()).toBe(true);
    expect(getArray()).toEqual([1, 2, 3]);
  });

  it('should work with complex objects', () => {
    const getObject = lazy(() => ({
      name: 'test',
      value: 42,
      nested: { foo: 'bar' },
    }));

    const result1 = getObject();
    const result2 = getObject();

    expect(result1).toEqual({
      name: 'test',
      value: 42,
      nested: { foo: 'bar' },
    });
    expect(result1).toBe(result2); // Same reference
  });

  it('should handle exceptions in initializer', () => {
    const getError = lazy(() => {
      throw new Error('Initialization failed');
    });

    expect(() => getError()).toThrow('Initialization failed');
    expect(() => getError()).toThrow('Initialization failed'); // Should throw again
  });

  it('should preserve exception behavior on subsequent calls', () => {
    let callCount = 0;
    const getError = lazy(() => {
      callCount++;
      throw new Error(`Call ${callCount}`);
    });

    expect(() => getError()).toThrow('Call 1');
    expect(() => getError()).toThrow('Call 2'); // Should call initializer again due to exception
    expect(callCount).toBe(2);
  });
});
