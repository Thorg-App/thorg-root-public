import { WebviewInitData, InitializationDataExtractionResult } from './types';

/**
 * Utility class for safely extracting initialization data from webview HTML.
 * Handles parsing, validation, and error recovery.
 */
export class WebviewInitializationDataExtractor {
  /** ID of the script element containing initialization data */
  private static readonly INIT_DATA_ELEMENT_ID = 'thorg-init-data';

  /**
   * Extract and parse initialization data from the current webview document.
   *
   * @returns Extraction result with success status, data, and potential error message
   */
  static extract<T extends WebviewInitData>(): InitializationDataExtractionResult<T> {
    try {
      const element = document.getElementById(this.INIT_DATA_ELEMENT_ID);

      if (!element) {
        return {
          success: false,
          error: `Initialization data element with id '${this.INIT_DATA_ELEMENT_ID}' not found`,
        };
      }

      const textContent = element.textContent;
      if (!textContent || textContent.trim() === '') {
        return {
          success: false,
          error: 'Initialization data element is empty',
        };
      }

      const parsedData = JSON.parse(textContent) as T;

      // Basic validation - ensure it has the required base properties
      if (!this.isValidInitializationData(parsedData)) {
        return {
          success: false,
          error: 'Invalid initialization data format - missing required properties',
        };
      }

      return {
        success: true,
        data: parsedData,
      };
    } catch (error) {
      return {
        success: false,
        error: `Failed to parse initialization data: ${error instanceof Error ? error.message : String(error)}`,
      };
    }
  }

  /**
   * Extract initialization data and throw an error if extraction fails.
   * Use this when initialization data is required and failure should be explicit.
   *
   * @throws Error if extraction fails with detailed error message
   * @returns The extracted initialization data
   */
  static extractOrThrow<T extends WebviewInitData>(): T {
    const result = this.extract<T>();
    if (!result.success || !result.data) {
      throw new Error(`Failed to extract required initialization data: ${result.error || 'Unknown error'}`);
    }
    return result.data;
  }

  /**
   * Extract initialization data with a fallback value if extraction fails.
   *
   * @param fallback The fallback value to use if extraction fails
   * @returns The extracted data or the fallback value
   */
  static extractWithFallback<T extends WebviewInitData>(fallback: T): T {
    const result = this.extract<T>();
    return result.success && result.data ? result.data : fallback;
  }

  /**
   * Check if the current webview has initialization data available.
   *
   * @returns true if initialization data is available, false otherwise
   */
  static hasInitializationData(): boolean {
    const element = document.getElementById(this.INIT_DATA_ELEMENT_ID);
    return element !== null && (element.textContent?.trim() || '') !== '';
  }

  /**
   * Basic validation to ensure the data has required WebviewInitializationData properties.
   */
  private static isValidInitializationData(data: unknown): data is WebviewInitData {
    return (
      typeof data === 'object' &&
      data !== null &&
      'timestamp' in data &&
      'version' in data &&
      typeof (data as any).timestamp === 'number' &&
      typeof (data as any).version === 'string'
    );
  }
}
