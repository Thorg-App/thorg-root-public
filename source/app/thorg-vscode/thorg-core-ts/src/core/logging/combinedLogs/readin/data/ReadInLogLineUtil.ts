import { DocNoteIdV2, Out, SpecialValType, Val, ValType } from '@thorg/core-shared';
import { ReadInLogLine } from './ReadInLogLine';
import { isValidReadInVal, ReadInVal } from './ReadInVal';
import { ReadInHighLevelExceptionInfo } from "./ReadInHighLevelExceptionInfo";

/**
 * Utility class for working with ReadInVal objects in log lines.
 *
 * Provides methods to recursively collect all ReadInVal objects
 * from log lines, including those nested within value objects.
 */
export class ReadInLogLineUtil {
  /**
   * Collects all ReadInVal objects recursively from a log line.
   *
   * Traverses the values array and any nested values arrays found
   * within value objects. Returns a flat list in depth-first, pre-order
   * traversal (parent before children).
   *
   * Example:
   * ```
   * Log line with values: [
   *   { value: { values: [v1, v2] }, type: "THROWABLE" }
   * ]
   * Returns: [THROWABLE, v1, v2] (3 items)
   * ```
   *
   * Invalid values in nested arrays are skipped with warning logs.
   *
   * @param logLine - Log line to extract values from
   * @param out - Out instance for logging warnings about invalid values
   * @returns Flat array of all ReadInVal objects found (empty if no values)
   */
  static collectAllValues(logLine: ReadInLogLine, out: Out): ReadInVal[] {
    // Handle undefined values gracefully
    if (logLine.values === undefined) {
      return [];
    }

    // Start recursive collection
    return this.collectRecursive(logLine.values, out);
  }

  /**
   * Collects all DocNoteIdV2 objects from a log line.
   *
   * Searches through all values (including nested) for CLIENT_DOC_NOTE_ID and SERVER_DOC_NOTE_ID types.
   * Deduplicates based on noteId to prevent duplicate links in error reports.
   *
   * Example:
   * ```
   * Log line with values: [
   *   { value: { noteId: 'abc', conciseTitle: 'Doc 1' }, type: 'CLIENT_DOC_NOTE_ID' },
   *   { value: 'some text', type: 'NOTE' },
   *   { value: { values: [
   *       { value: { noteId: 'xyz', conciseTitle: 'Doc 2' }, type: 'SERVER_DOC_NOTE_ID' }
   *     ] }, type: 'THROWABLE' }
   * ]
   * Returns: [{ noteId: 'abc', conciseTitle: 'Doc 1' }, { noteId: 'xyz', conciseTitle: 'Doc 2' }]
   * ```
   *
   * Invalid DocNoteIdV2 structures are skipped with warning logs.
   *
   * @param logLine - Log line to extract doc note IDs from
   * @param out - Out instance for logging warnings about invalid structures
   * @returns Deduplicated array of DocNoteIdV2 objects (empty if none found)
   */
  static collectDocNoteIds(logLine: ReadInLogLine, out: Out): ReadonlyArray<DocNoteIdV2> {
    // Collect all values recursively
    const allValues = this.collectAllValues(logLine, out);

    // Map to store deduplicated doc note IDs (key: noteId)
    const docNoteMap = new Map<string, DocNoteIdV2>();

    // Filter to CLIENT_DOC_NOTE_ID and SERVER_DOC_NOTE_ID types and extract DocNoteIdV2 objects
    //
    // @AnchorPoint("anchor_point.9tpnmJ2DAUaMOAJqCM6lGoz0.E")
    for (const val of allValues) {
      if (this.isDocNoteType(val)) {
        // Validate structure
        if (!this.isValidDocNoteIdV2(val.value)) {
          out.warnNoWaiting(
            `Skipping invalid DocNoteIdV2 structure in ${val.type}`,
            new Val(val.value, ValType.OBJ_USER_SPECIFIC, 'invalid-doc-note-id')
          );
          continue;
        }

        // Type guard of isValidDocNoteIdV2 ensures this is DocNoteIdV2
        const docNoteId: DocNoteIdV2 = val.value;

        // Deduplicate: only add if not already present
        if (!docNoteMap.has(docNoteId.noteId)) {
          docNoteMap.set(docNoteId.noteId, docNoteId);
        }
      }
    }

    // Return as readonly array
    return Array.from(docNoteMap.values());
  }

  static collectExceptionInfo(logLine: ReadInLogLine, out: Out): ReadonlyArray<ReadInHighLevelExceptionInfo> {
    // Collect all values recursively
    const allValues = this.collectAllValues(logLine, out);

    // Array to store exception info
    const exceptionInfos: ReadInHighLevelExceptionInfo[] = [];

    // Filter to ERROR_TS and THROWABLE_KT types and extract ReadInHighLevelExceptionInfo
    for (const val of allValues) {
      if (this.isExceptionType(val)) {
        const info = this.extractExceptionInfoRecursive(val, out);
        if (info !== null) {
          exceptionInfos.push(info);
        } else {
          out.warnNoWaiting(
            `Skipping invalid exception structure in ${val.type} - missing required fields`,
            new Val(val.value, ValType.OBJ_USER_SPECIFIC, 'invalid-exception-info')
          );
        }
      }
    }

    // Return as readonly array
    return exceptionInfos;
  }

  /**
   * Extracts the simple class name from a fully qualified class name.
   *
   * Example: "io.micronaut.context.exceptions.BeanInstantiationException" -> "BeanInstantiationException"
   *
   * @param fullClassName - The fully qualified class name
   * @returns Simple class name (last segment after final dot), or the input if no dot found
   */
  private static extractSimpleClassName(fullClassName: string): string {
    const lastDotIndex = fullClassName.lastIndexOf('.');
    return lastDotIndex >= 0 ? fullClassName.substring(lastDotIndex + 1) : fullClassName;
  }

  /**
   * Extracts complete exception information from ERROR_TS or THROWABLE_KT value.
   * Recursively extracts cause chain from nested `cause` objects.
   *
   * @param val - ReadInVal of type ERROR_TS or THROWABLE_KT
   * @param out - Out instance for logging warnings
   * @param depth - Current recursion depth (for cycle prevention)
   * @returns ReadInHighLevelExceptionInfo or null if structure is invalid
   */
  private static extractExceptionInfoRecursive(
    val: ReadInVal,
    out: Out,
    depth: number = 0
  ): ReadInHighLevelExceptionInfo | null {
    const MAX_CAUSE_DEPTH = 20;  // Match server-side limit

    if (depth > MAX_CAUSE_DEPTH) {
      out.warnNoWaiting(
        `Exception cause chain exceeded max depth of ${MAX_CAUSE_DEPTH}, truncating`,
        new Val({ depth }, ValType.OBJ_USER_SPECIFIC, 'exception-cause-chain-depth')
      );
      return null;
    }

    // Check if value is an object
    if (typeof val.value !== 'object' || val.value === null) {
      return null;
    }

    const valueObj = val.value as Record<string, unknown>;

    // Extract required message field
    if (!('message' in valueObj) || typeof valueObj.message !== 'string') {
      return null;
    }

    // Extract class name (default to empty if not present)
    const fullClassName = typeof valueObj.class === 'string' ? valueObj.class : '';
    const simpleClassName = this.extractSimpleClassName(fullClassName);

    // Extract values array (for documentation extraction)
    const extractedValues: ReadInVal[] = [];
    if (Array.isArray(valueObj.values)) {
      for (const v of valueObj.values) {
        if (isValidReadInVal(v)) {
          extractedValues.push(v);
        }
      }
    }

    // Recursively extract cause if present
    let cause: ReadInHighLevelExceptionInfo | undefined;
    if (valueObj.cause && typeof valueObj.cause === 'object') {
      // Create a synthetic ReadInVal for the cause
      const causeVal: ReadInVal = {
        value: valueObj.cause,
        type: val.type  // Preserve the exception type
      };
      const extractedCause = this.extractExceptionInfoRecursive(causeVal, out, depth + 1);
      if (extractedCause !== null) {
        cause = extractedCause;
      }
    }

    return {
      simpleClassName,
      message: valueObj.message,
      values: extractedValues,
      cause
    };
  }

  /**
   * Recursively collects ReadInVal objects from an array, including nested values.
   *
   * For each value:
   * 1. Validates it's a valid ReadInVal (skips invalid with warning)
   * 2. Adds to result (parent)
   * 3. Checks for nested values array
   * 4. If found, recursively collects from nested array
   *
   * @param values - Array of ReadInVal objects to process
   * @param out - Out instance for logging warnings
   * @returns Flat array of all valid ReadInVal objects in depth-first order
   */
  private static collectRecursive(values: ReadonlyArray<ReadInVal>, out: Out): ReadInVal[] {
    const result: ReadInVal[] = [];

    for (const val of values) {
      // Validate before processing
      if (!isValidReadInVal(val)) {
        out.warnNoWaiting(
          'Skipping invalid nested ReadInVal object',
          new Val(val, ValType.OBJ_USER_SPECIFIC, 'invalid-value')
        );
        continue;
      }

      // Add current value (parent)
      result.push(val);

      // Check for nested values
      const nestedValues = this.extractNestedValues(val);
      if (nestedValues !== null) {
        // Recurse into nested values
        const nestedResults = this.collectRecursive(nestedValues, out);
        result.push(...nestedResults);
      }
    }

    return result;
  }

  /**
   * Extracts nested values array from a ReadInVal's value object.
   *
   * Safely checks if the value is an object with a values array property.
   * Returns null if:
   * - value is not an object (primitive, null)
   * - value object doesn't have a 'values' property
   * - values property is not an array
   *
   * Note: Type assertion to ReadInVal[] is safe here because each item
   * will be validated with isValidReadInVal() in collectRecursive().
   *
   * @param val - ReadInVal to extract nested values from
   * @returns Array of nested ReadInVal objects, or null if none found
   */
  private static extractNestedValues(val: ReadInVal): ReadInVal[] | null {
    // Type guard: check if value is object
    if (typeof val.value !== 'object' || val.value === null) {
      return null;
    }

    // Cast to record for property access
    const valueObj = val.value as Record<string, unknown>;

    // Check if values property exists
    if (!('values' in valueObj)) {
      return null;
    }

    // Check if values is an array
    if (!Array.isArray(valueObj.values)) {
      return null;
    }

    // Type assertion: assume array contains ReadInVal objects
    // Validation happens in collectRecursive with isValidReadInVal()
    return valueObj.values as ReadInVal[];
  }

  /**
   * Validates that a value conforms to DocNoteIdV2 structure.
   *
   * @param value - Value to validate
   * @returns true if value has required DocNoteIdV2 properties with correct types
   */
  private static isValidDocNoteIdV2(value: unknown): value is DocNoteIdV2 {
    if (typeof value !== 'object' || value === null) {
      return false;
    }

    const candidate = value as Record<string, unknown>;

    // Both conciseTitle and noteId must be strings
    return (
      typeof candidate.conciseTitle === 'string' &&
      typeof candidate.noteId === 'string'
    );
  }

  private static isDocNoteType(val: ReadInVal) {
    return val.type === SpecialValType.Client.DOC_NOTE_ID
      || val.type === SpecialValType.Server.DOC_NOTE_ID;
  }

  private static isExceptionType(val: ReadInVal): boolean {
    return val.type === SpecialValType.Client.ERROR_TS
      || val.type === SpecialValType.Server.THROWABLE_KT;
  }
}