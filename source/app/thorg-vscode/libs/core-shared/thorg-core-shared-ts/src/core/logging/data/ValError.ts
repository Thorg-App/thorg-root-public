import { Val, ValType, ValSerialized } from '@asgard/core-shared';

/**
 * Represents a caught error value for logging.
 * Handles serialization of Error objects, which don't serialize well by default.
 */
export class ValError extends Val {
  private error: any; // Keep the original error reference if needed

  constructor(error: any, description?: string) {
    // Pass the original error to the base class for consistency,
    // but serialization will be handled by the overridden toJson method.
    super(error, ValType.ERROR, description);

    this.error = error;
  }

  override toUserString(): string {
    // TODO: make this more user-friendly. Especially if we have values that can be
    // used as doc ids.
    return JSON.stringify(this.toJson());
  }

  /**
   * Overrides the base toJson method to properly serialize error objects.
   * Extracts relevant properties like name, message, and stack.
   * Handles non-Error types that might have been thrown.
   *
   *   @LLMAssisted({
   *     modelsUsed: [LLMModel.Gemini_2_5],
   *     additionalInfo: "Generated initial structure"
   *   })
   */
  override toJson(): ValSerialized {
    let serializableValue: any;
    const originalError = this.error; // Use the stored error

    if (originalError instanceof Error) {
      // Check if Error has toJSON method (like ThorgBaseError)
      if (typeof (originalError as any).toJSON === 'function') {
        // Use the error's own toJSON for structured serialization
        serializableValue = (originalError as any).toJSON();
      } else {
        // Extract key properties from Error objects
        serializableValue = {
          name: originalError.name,
          message: originalError.message,
          stack: originalError.stack?.replace(/\n/g, '\\n') ?? undefined, // Escape newlines for valid JSON
          // You could potentially add other custom error properties here if needed
        };
      }
    } else if (originalError === null || originalError === undefined) {
      // Handle null/undefined explicitly
      serializableValue = String(originalError); // Results in "null" or "undefined"
    } else if (typeof originalError === 'object') {
      // For other objects thrown, provide a basic string representation
      // Avoid complex serialization that might fail or be too verbose
      try {
        serializableValue = `Non-Error object thrown: ${JSON.stringify(originalError)}`;
      } catch (e) {
        serializableValue = `Non-Error object thrown: [Unserializable] ${String(originalError)}`;
      }
    } else {
      // For primitives (string, number, boolean) that might be thrown
      serializableValue = originalError;
    }

    // Construct the final object, mirroring the base class structure
    // but using the `serializableValue` we just created.
    // This avoids the double JSON.stringify issue for the error details.
    //
    // TODO: come back and DRY up this so that the toJson() can be in one place at Val level.
    // Right now just trying to solve a different issue, and not seeing the error in logs
    // so just want to get error seeing in a simple way.
    return {
      value: serializableValue, // Use the prepared serializable representation
      type: this.valType.name,
      user_specificity: this.valType.userSpecificity,
      description: this.description, // Note: These are undefined unless set elsewhere
      name: this.name, // Note: These are undefined unless set elsewhere
    };
  }
}
