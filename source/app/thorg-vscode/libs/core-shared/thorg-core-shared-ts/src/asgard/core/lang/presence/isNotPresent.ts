/**
 * ### Applies to all
 * undefined||null -> true (NOT present)
 *
 * ### String
 * empty string ("") -> true (NOT present)
 *
 * ### Number
 * 0 -> false (IS present)
 * */
export function isNotPresent(value: string | number | null | undefined): boolean {
  if (value === null || value === undefined) {
    return true;
  }

  if (typeof value === 'string') {
    return value === '';
  }

  // It's a number, and it's not null/undefined, so it's present
  return false;
}
