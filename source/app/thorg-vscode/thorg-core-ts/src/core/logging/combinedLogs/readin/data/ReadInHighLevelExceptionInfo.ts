import { ReadInVal } from "./ReadInVal";

/**
 * Represents high-level exception information extracted from THROWABLE_KT or ERROR_TS values.
 * Supports recursive cause chains.
 */
export interface ReadInHighLevelExceptionInfo {
  /**
   * Simple class name of the exception (e.g., "BeanInstantiationException").
   * Extracted from full class name by taking the last segment after the final dot.
   * Empty string if class name is missing or invalid.
   */
  readonly simpleClassName: string;

  /**
   * The exception message.
   */
  readonly message: string;

  /**
   * Documentation values associated with this exception.
   * Extracted from the `values` array in the THROWABLE_KT structure.
   */
  readonly values: ReadonlyArray<ReadInVal>;

  /**
   * The cause of this exception, if any.
   * Forms a recursive chain for nested exception causes.
   */
  readonly cause?: ReadInHighLevelExceptionInfo;
}