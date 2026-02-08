/**
 * Interface for handling closeable resources that require cleanup.
 *
 * TypeScript equivalent of Kotlin's AsgardCloseable interface.
 * This interface should be implemented by classes that manage resources
 * that need explicit cleanup when no longer needed.
 */
export interface Disposable {
  /**
   * Cleanup/disposal command. Meant to clean up any resources upon disposal.
   * Can be synchronous or asynchronous depending on the cleanup requirements.
   */
  dispose(): void | Promise<void>;
}
