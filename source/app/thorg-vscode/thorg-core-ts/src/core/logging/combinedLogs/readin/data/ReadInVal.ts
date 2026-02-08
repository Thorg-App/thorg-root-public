/**
 * Deserialized representation of a Val from log files.
 *
 * Values vary between client and server logs:
 * - Client/pre-init logs: Include user_specificity field
 * - Server logs: No user_specificity field
 *
 * All format-specific fields are optional to support both formats.
 */
export interface ReadInVal {
  /** The actual value (can be any JSON-serializable type) */
  readonly value: unknown;

  /** ValType name (e.g., "NOTE", "COUNT", "FILE_PATH") */
  readonly type: string;

  /** Optional human-readable description */
  readonly description?: string;

  /** Optional structured name for metrics */
  readonly name?: string;

  /** User specificity classification (client/pre-init logs only) */
  readonly user_specificity?: string;

  /** Flag indicating if value is undefined (when value field is undefined) */
  readonly isUndefined?: boolean;
}

/**
 * Validates that an object matches the ReadInVal structure.
 * Returns true if object has required fields with correct types.
 */
export function isValidReadInVal(obj: unknown): obj is ReadInVal {
  if (typeof obj !== 'object' || obj === null) {
    return false;
  }

  const candidate = obj as Record<string, unknown>;

  // value field is required (even if the value itself is undefined)
  // Note: We use 'value' in candidate instead of candidate.value !== undefined
  // because we need to distinguish between:
  //   - { value: undefined } - VALID (property exists with undefined value)
  //   - { } - INVALID (property doesn't exist at all)
  // The 'in' operator checks for property existence, not the property's value.
  if (!('value' in candidate)) {
    return false;
  }

  // type is required and must be string
  if (typeof candidate.type !== 'string') {
    return false;
  }

  // description is optional but must be string if present
  if (candidate.description !== undefined && typeof candidate.description !== 'string') {
    return false;
  }

  // name is optional but must be string if present
  if (candidate.name !== undefined && typeof candidate.name !== 'string') {
    return false;
  }

  // user_specificity is optional but must be string if present
  if (candidate.user_specificity !== undefined && typeof candidate.user_specificity !== 'string') {
    return false;
  }

  // isUndefined is optional but must be boolean if present
  if (candidate.isUndefined !== undefined && typeof candidate.isUndefined !== 'boolean') {
    return false;
  }

  return true;
}
