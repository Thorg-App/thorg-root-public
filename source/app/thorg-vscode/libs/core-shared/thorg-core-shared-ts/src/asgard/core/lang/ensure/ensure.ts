/**
 * Makes sure the value is defined.
 * Makes sure the value is NOT undefined or null.
 *
 * ### Why need this?
 * - [Exclamation Does Not Assert Nullability](http://www.glassthought.com/notes/y46nb5lda1htpf7rs2tej34)
 * */
export function ensure<T>(value: T | null | undefined, name?: string): T {
  if (value === undefined) {
    throw new Error(`${name ?? 'Value'} is required but was undefined`);
  }

  if (value === null) {
    throw new Error(`${name ?? 'Value'} is required but was null`);
  }

  return value;
}
