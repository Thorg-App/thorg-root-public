import { isNotPresent } from './isNotPresent';
import { jsonStringifySafe } from '../json';

/** Non-recursively checks that all keys have presence in an object. */
export function verifyAllKeysHavePresentValuesInObject<T extends Record<string, any>>(obj: T): void {
  const keysWithNonPresentValues = Object.entries(obj)
    .filter(([_, value]) => isNotPresent(value))
    .map(([key]) => key);

  if (keysWithNonPresentValues.length > 0) {
    // Only stringify when we're throwing an error
    const objectStr = jsonStringifySafe(obj);

    throw new Error(`Keys with non-present values: ${keysWithNonPresentValues.join(', ')}. Object: ${objectStr}`);
  }
}
