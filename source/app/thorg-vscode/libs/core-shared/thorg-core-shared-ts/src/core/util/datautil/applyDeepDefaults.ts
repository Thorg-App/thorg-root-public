/**
 * Creates a new object by deeply merging an input object with a defaults object.
 *
 * - Properties in the `input` object take precedence over `defaults`.
 * - If a property is an object in both `defaults` and `input`, they are merged recursively.
 * - If a property exists in `defaults` but not in `input` (or is `undefined` in `input`),
 *   the value from `defaults` is used (deep-copied if it's an object).
 * - Properties existing only in `input` are preserved.
 * - Arrays are treated as values; an array in `input` will replace an array in `defaults`, not merge.
 * - The function does not modify the original `defaults` or `input` objects.
 *
 * @template T The expected type of the defaults object and the returned object.
 * @param {T} defaults The object containing default values.
 * @param {Partial<T>} [input] The input object, which may partially override defaults.
 * @returns {T} A new object representing the merged result.
 *
 * @VibedIn(Gemeni2.5)
 */

import { deepClone } from './deepClone';

export function applyDeepDefaults<T extends object>(defaults: T, input?: Partial<T>): T {
  // Case 1: No input provided, or input is null/undefined.
  // Return a deep copy of defaults.
  if (!input) {
    return deepClone(defaults);
  }

  // Case 2: Input is provided.
  // Start with a deep copy of input to prevent shared references
  const output = {} as T;

  // First, copy all input properties with deep copying
  for (const key in input) {
    if (Object.prototype.hasOwnProperty.call(input, key)) {
      const k = key as keyof T;
      const inputValue = input[k];

      // Deep clone the input value to prevent shared references
      output[k] = deepClone(inputValue) as T[keyof T];
    }
  }

  // Iterate over keys in defaults to ensure all default fields are considered
  // and to handle deep merging or applying defaults for missing keys.
  for (const key in defaults) {
    if (Object.prototype.hasOwnProperty.call(defaults, key)) {
      const k = key as keyof T;
      const defaultValue = defaults[k];
      const inputValue = input[k]; // Original input value (not from output)

      if (typeof defaultValue === 'object' && defaultValue !== null && !Array.isArray(defaultValue)) {
        // Default value is a plain object.
        if (typeof inputValue === 'object' && inputValue !== null && !Array.isArray(inputValue)) {
          // Input value is also a plain object: recurse to merge.
          output[k] = applyDeepDefaults(defaultValue as any, inputValue as any) as T[keyof T];
        } else if (inputValue === undefined) {
          // Input does not have this key, or it was explicitly undefined.
          // Use a deep copy of the default object.
          output[k] = deepClone(defaultValue) as T[keyof T];
        }
        // If inputValue is present but not a plain object (e.g., null, primitive, array),
        // it means input is overriding the default object. The deep cloned value from input
        // is already set and is kept.
      } else {
        // Default value is a primitive, array, or null.
        if (inputValue === undefined) {
          // Input does not have this key, or it was explicitly undefined.
          // Use a deep copy of the default value.
          output[k] = deepClone(defaultValue) as T[keyof T];
        }
        // If inputValue is present (and not undefined), it means input is overriding
        // the default value. The deep cloned value from input is already set and is kept.
      }
    }
  }
  return output;
}
