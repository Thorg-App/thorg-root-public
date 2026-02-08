import { DocVal } from './DocVal';

/**
 * Utilities for working with DocVal pattern in JSON structures.
 *
 * The DocVal pattern allows JSON files to be self-documenting by pairing
 * each value with a corresponding `_doc` field.
 */
export class DocValUtil {
  /**
   * Extracts a DocVal from a JSON object.
   *
   * Looks for a field and its corresponding `_doc` field in the object.
   *
   * @param obj - The object containing the field and its doc
   * @param fieldName - The name of the field (without `_doc` suffix)
   * @returns DocVal with the value and documentation
   * @throws Error if either the field or its `_doc` are missing
   *
   * @example
   * ```typescript
   * const obj = { vaults: {...}, vaults_doc: "Description" };
   * const docVal = DocValUtil.extract(obj, 'vaults');
   * // Returns: { val: {...}, doc: "Description" }
   * ```
   */
  static extract<T>(obj: Record<string, unknown>, fieldName: string): DocVal<T> {
    const docFieldName = `${fieldName}_doc`;

    if (!(fieldName in obj)) {
      throw new Error(`Missing required field [${fieldName}] in JSON object.`);
    }

    if (!(docFieldName in obj)) {
      throw new Error(`Missing required documentation field [${docFieldName}] in JSON object.`);
    }

    const val = obj[fieldName] as T;
    const doc = obj[docFieldName];

    if (typeof doc !== 'string') {
      throw new Error(
        `Documentation field [${docFieldName}] must be a string, but got [${typeof doc}].`
      );
    }

    return { val, doc };
  }

  /**
   * Converts a DocVal into a plain object with field and `_doc` field.
   *
   * @param fieldName - The name of the field (without `_doc` suffix)
   * @param docVal - The DocVal to convert
   * @returns Object with both the value field and its `_doc` field
   *
   * @example
   * ```typescript
   * const docVal = { val: {...}, doc: "Description" };
   * const obj = DocValUtil.toObject('vaults', docVal);
   * // Returns: { vaults: {...}, vaults_doc: "Description" }
   * ```
   */
  static toObject<T>(fieldName: string, docVal: DocVal<T>): Record<string, unknown> {
    return {
      [fieldName]: docVal.val,
      [`${fieldName}_doc`]: docVal.doc,
    };
  }

  /**
   * Creates a DocVal from a value and documentation string.
   *
   * @param val - The value
   * @param doc - The documentation
   * @returns DocVal wrapping the value and documentation
   *
   * @example
   * ```typescript
   * const docVal = DocValUtil.create({}, "Description");
   * // Returns: { val: {}, doc: "Description" }
   * ```
   */
  static create<T>(val: T, doc: string): DocVal<T> {
    return { val, doc };
  }
}
