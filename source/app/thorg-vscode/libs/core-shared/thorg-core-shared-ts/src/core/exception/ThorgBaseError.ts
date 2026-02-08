import { Val } from '../logging';
// noinspection ES6PreferShortImport
import { UserMessage } from '../userIO/outputToUser/data';

/**
 * Options for constructing a ThorgBaseError.
 * • No Node.js core deps – uses internal preview() for value summaries.
 */
export interface ThorgErrorOptions {
  /** The primary error message. This is required. This should NOT contain values.
   *  Values should go into the 'values' field. */
  message: string;
  /** The underlying error that caused this error. */
  cause?: Error; // Still typed as Error for TypeScript, but runtime checks handle `unknown`
  /** Structured values associated with this error. */
  values?: readonly Val[];

  userMessage?: UserMessage;
}

const VALUE_PREVIEW_LENGTH_IN_SUMMARY = 5000;
const MAX_VALUES_IN_SUMMARY = 10;
const CAUSE_MESSAGE_PREVIEW_LENGTH = 70;

/**
 * Produces a short, JSON–safe preview of a value.
 *
 * • Strings: returned as-is (truncated to `maxLen` with "…").
 * • Primitives (number, boolean, bigint, symbol, undefined, null):
 *   converted with String() and truncated.
 * • Plain objects / arrays: shallow-stringified via JSON.stringify(val).
 * • Anything that throws on JSON.stringify (functions, Date with circular refs, etc.):
 *   returns "[Unserializable]".
 *
 * ⚠️ Limitations
 *   – No deep inspection; nested objects collapse into one-line JSON.
 *   – Circular references are **not** followed (falls back to "[Unserializable]").
 *   – Getter side-effects are ignored: we never invoke `toString()` or custom
 *     inspection hooks.
 *   – Non-enumerable & symbol keys are ignored (same as JSON.stringify).
 */
function preview(val: unknown, maxLen: number): string {
  try {
    const raw =
      typeof val === 'string' ? val : typeof val === 'object' && val !== null ? JSON.stringify(val) : String(val);

    return raw.length > maxLen ? raw.slice(0, maxLen - 1) + '…' : raw;
  } catch {
    return '[Unserializable]';
  }
}

/**
 * @LLMAssisted (Gemeni2.5 + o3)
 * */
export class ThorgBaseError extends Error {
  /**
   * Structured values associated with this error.
   * These are intended for logging and programmatic error handling.
   */
  public readonly values: readonly Val[];
  public readonly userMessage?: UserMessage;
  /**
   * The error message without embedded values.
   * Used for structured logging (toJSON) to provide clean message.
   * Error.message still contains embedded values for debugging.
   */
  public readonly valuelessMessage: string;

  /**
   * Creates an instance of ThorgBaseError.
   * @param opts Options for configuring the error.
   */
  constructor(opts: ThorgErrorOptions) {
    let effectiveMessage: string;
    let effectiveCause: Error | undefined = undefined;
    let effectiveValues: readonly Val[] = Object.freeze([]);

    if (!opts || typeof opts.message !== 'string' || opts.message.trim() === '') {
      effectiveMessage = 'ThorgBaseError: Invalid construction (opts.message must be a non-empty string)';
      // Do not blindly pass opts.cause if opts itself is invalid, as cause might also be problematic.
      // The primary issue is the invalid construction of ThorgBaseError itself.
      // If opts.cause was an Error, it would be lost here, but the priority is a stable ThorgBaseError.
    } else {
      effectiveMessage = opts.message;
      effectiveCause = opts.cause; // Will be passed to super()
      effectiveValues = opts.values ? Object.freeze([...opts.values]) : Object.freeze([]);
    }

    // Only pass a cause option if effectiveCause is defined to avoid creating
    // an undefined cause property.
    const errorOptions = effectiveCause !== undefined ? { cause: effectiveCause } : {};

    // TODO: this isn't ideal that we push values into the message, but this far I am working
    // on something else and I just want to be able to see context when things fail. Hence,
    // to not rabit hole away on exceptions for now just putting the some of the error values
    // into the exception message.
    const messageForSuper = MessageFormatterHelper.formatSummary(effectiveMessage, effectiveValues);

    super(messageForSuper, errorOptions);
    this.valuelessMessage = effectiveMessage; // Store clean message without embedded values
    this.values = effectiveValues;
    this.userMessage = opts.userMessage;
    this.name = new.target.name; // Correctly sets name for subclasses

    // Standard practice for custom errors to ensure correct prototype chain.
    // @deprecated for ESM/ES2022: Drop once all targets are ES2022+ (Node 18+),
    // as modern class syntax handles this correctly.
    Object.setPrototypeOf(this, new.target.prototype);

    // Trims the constructor frame from the stack trace in V8 environments (e.g., Node.js, Chrome)
    // new.target ensures this works correctly for subclasses as well.
    Error.captureStackTrace?.(this, new.target);
  }

  /**
   * Creates a ThorgBaseError with a message and structured values.
   * @param message The primary error message.
   * @param values A list of structured Val objects.
   */
  public static create(message: string, ...values: Val[]): ThorgBaseError {
    return new ThorgBaseError({ message, values });
  }

  /**
   * Creates a ThorgBaseError that wraps an existing error (cause),
   * with a specific message for this new error, and optionally with additional structured values.
   * @param cause The underlying error.
   * @param message The message for this new ThorgBaseError.
   * @param values Additional structured Val objects.
   */
  public static wrap(cause: Error, message: string, ...values: Val[]): ThorgBaseError {
    return new ThorgBaseError({ cause, message, values });
  }

  private static describeCause(cause: unknown): { kind: string; message: string; stack?: string } {
    if (cause instanceof Error) {
      return {
        kind: cause.constructor?.name ?? cause.name ?? 'Error', // Prefer constructor.name, fallback to name
        message: cause.message,
        stack: cause.stack?.replace(/\n/g, '\\n') ?? undefined, // Escape newlines for valid JSON
      };
    }
    // For non-Error causes, provide type and a short inspected message
    return {
      kind: `Non-Error (${typeof cause})`,
      message: preview(cause, CAUSE_MESSAGE_PREVIEW_LENGTH),
    };
  }

  public override toString(): string {
    let out = `${this.name}: ${this.message}`;
    if (this.cause) {
      const c = ThorgBaseError.describeCause(this.cause);
      out += `\n  Caused by: ${c.kind}: ${c.message}`;
    }
    return out;
  }

  /**
   * Returns a JSON-serializable representation of the error.
   * Useful for structured logging.
   */
  public toJSON(): object {
    const causeJSON = this.cause ? ThorgBaseError.describeCause(this.cause) : undefined;

    // Use Val.toJson() for consistent serialization (returns ValSerialized objects)
    const serializedValues = this.values.map((v) => v.toJson());

    return {
      name: this.name,
      message: this.valuelessMessage, // Clean message without embedded values
      values: serializedValues,       // Full Val objects, not previews
      cause: causeJSON,
      stack: this.stack?.replace(/\n/g, '\\n') ?? undefined, // Escape newlines in stack
    };
  }
}

export class MessageFormatterHelper {
  static formatSummary(message: string, values: readonly Val[]) {
    let summary = message; // The pristine message from constructor
    if (values.length > 0) {
      const valueSummaries: string[] = [];
      const limit = Math.min(values.length, MAX_VALUES_IN_SUMMARY);

      for (let i = 0; i < limit; i++) {
        const v = values[i];
        const namePrefix = v.name ? `${v.name}=` : '';
        const valStr = preview(v.value, VALUE_PREVIEW_LENGTH_IN_SUMMARY);
        valueSummaries.push(`${namePrefix}${valStr}`);
      }

      if (values.length > MAX_VALUES_IN_SUMMARY) {
        valueSummaries.push(`...and ${values.length - MAX_VALUES_IN_SUMMARY} more`);
      }
      summary += ` (Details: ${valueSummaries.join(', ')})`;
    }
    return summary;
  }
}
