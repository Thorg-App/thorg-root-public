/**
 * Hook for managing VSCode API instance with singleton pattern.
 *
 * This hook ensures the VSCode API is only acquired once per webview instance,
 * which is required because acquireVsCodeApi() can only be called once.
 * React StrictMode in development can cause useEffect to run twice, which
 * would otherwise cause "An instance of the VS Code API has already been acquired" error.
 */

// VSCode API type definition
interface VSCodeApi {
  postMessage(message: any): void;
  setState(state: any): void;
  getState(): any;
}

// Singleton instance to ensure VSCode API is only acquired once
let vscodeApiInstance: VSCodeApi | null = null;

/**
 * Custom hook that provides access to the VSCode API instance.
 * Uses singleton pattern to avoid multiple acquisition attempts.
 *
 * @returns VSCodeApi instance or null if not available
 */
export const useVSCodeApi = (): VSCodeApi | null => {
  if (vscodeApiInstance === null) {
    // Optional chaining (?.) returns undefined if acquireVsCodeApi doesn't exist
    // || null normalizes undefined to null for consistent typing throughout the codebase
    // This handles cases where VSCode API is unavailable (development, testing, edge cases)
    vscodeApiInstance = (window as any).acquireVsCodeApi?.() || null;
  }
  return vscodeApiInstance;
};
