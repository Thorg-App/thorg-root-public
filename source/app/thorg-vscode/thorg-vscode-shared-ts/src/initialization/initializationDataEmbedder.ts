import { WebviewInitData } from './types';

/**
 * Utility functions for embedding initialization data into webview HTML.
 * Used by the VSCode extension to prepare initialization data for webviews.
 */

/**
 * Generate HTML script element containing initialization data as JSON.
 * The data is embedded as JSON in a script element with a specific ID that
 * the webview can use to extract the data safely.
 *
 * @param data The initialization data to embed
 * @returns HTML string containing the script element with embedded data
 */
export function createInitializationDataScript(data: WebviewInitData): string {
  // Escape the JSON to prevent XSS and ensure proper HTML embedding
  const jsonData = JSON.stringify(data);
  const escapedJsonData = jsonData.replace(/</g, '\\u003c').replace(/>/g, '\\u003e').replace(/&/g, '\\u0026');

  return `<script type="application/json" id="thorg-init-data">${escapedJsonData}</script>`;
}

/**
 * Create initialization data with common base properties.
 * Ensures all initialization data has the required timestamp and version.
 *
 * @param specificData The specific data for this webview type
 * @param version Optional version string, defaults to '1.0.0'
 * @returns Complete initialization data with base properties
 */
export function createInitializationData<T extends Record<string, unknown>>(
  specificData: T,
  version: string = '1.0.0'
): WebviewInitData & T {
  return {
    timestamp: Date.now(),
    version,
    ...specificData,
  };
}
