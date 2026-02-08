/**
 * Represents a value with an associated documentation field.
 *
 * This pattern is used in JSON configuration files where a value field
 * is accompanied by a corresponding `_doc` field that describes it.
 *
 * @example
 * ```json
 * {
 *   "myField": "actual value",
 *   "myField_doc": "Description of myField"
 * }
 * ```
 *
 * @template T - The type of the value
 */
export interface DocVal<T> {
  /**
   * The actual value.
   */
  readonly val: T;

  /**
   * Documentation describing the value.
   */
  readonly doc: string;
}
