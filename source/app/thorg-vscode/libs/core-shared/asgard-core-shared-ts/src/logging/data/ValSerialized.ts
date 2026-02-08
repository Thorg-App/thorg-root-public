/**
 * Serialized representation of a Val object for logging.
 * Used in LogEntry.values to ensure Winston properly serializes values as JSON objects.
 *
 * Note: Fields marked optional may still be present in the serialized object
 * with undefined values. The optionality indicates semantic meaning rather than
 * guaranteed absence from the serialized structure.
 */
export interface ValSerialized {
  /** The actual value being logged (any JSON-serializable type) */
  value: any;

  /**
   * Flag indicating if the value is undefined.
   * Only present when value is undefined (to make it explicit in logs).
   */
  isUndefined?: boolean;

  /** ValType name (e.g., "NOTE", "COUNT", "ERROR") */
  type: string;

  /** User specificity classification for the value */
  user_specificity: string;

  /** Optional human-readable description of the value */
  description?: string;

  /** Optional structured name for the value (e.g., for metrics) */
  name?: string;
}
