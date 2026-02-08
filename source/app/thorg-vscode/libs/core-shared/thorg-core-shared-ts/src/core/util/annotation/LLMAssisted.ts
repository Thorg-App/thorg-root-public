// Define the TypeScript enum mirroring the Kotlin one
// Using string values for enum members often provides better readability for debugging/logging.
import { LLMModel } from '../enum/LLMModel';

// Define the structure for the metadata, now using the LLMModel enum
export interface LLMAssistedOptions {
  modelsUsed?: LLMModel[]; // Use an array of LLMModel enum members
  additionalInfo?: string;
}

/**
 * Decorator factory to mark methods or classes where LLMs were heavily used.
 * Mimics the Kotlin LLMAssisted annotation's purpose.
 *
 * @param options Metadata about the LLM assistance.
 */
export function LLMAssisted(options: LLMAssistedOptions = {}): MethodDecorator & ClassDecorator {
  // The returned function is the actual decorator implementation
  // It receives different arguments depending on what it decorates (method, class, etc.)
  return function (
    target: any, // The class constructor (for class decorator) or prototype (for method decorator)
    propertyKey?: string | symbol, // The name of the method (for method decorator)
    descriptor?: PropertyDescriptor // The property descriptor for the method (for method decorator)
  ): void {
    // Purely Metadata (like Kotlin's SOURCE retention):
    //
    // Often, decorators used purely for metadata might not have runtime logic inside.
    // Their presence is checked by build tools, linters, or documentation generators.
    // The metadata (options) is associated conceptually.
  };
}
