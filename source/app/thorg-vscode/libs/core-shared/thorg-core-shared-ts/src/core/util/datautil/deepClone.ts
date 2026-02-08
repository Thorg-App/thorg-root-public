/**
 * Deep clones any value, handling objects, arrays, and primitives recursively.
 */
export function deepClone<T>(value: T): T {
  if (value === null || typeof value !== 'object') {
    // Primitives and null are returned as-is
    return value;
  }

  if (Array.isArray(value)) {
    // Deep clone each element in the array
    return value.map((item) => deepClone(item)) as T;
  }

  // Handle plain objects by recursively cloning each property
  const cloned = {} as T;
  for (const key in value) {
    if (Object.prototype.hasOwnProperty.call(value, key)) {
      cloned[key] = deepClone(value[key]);
    }
  }
  return cloned;
}
