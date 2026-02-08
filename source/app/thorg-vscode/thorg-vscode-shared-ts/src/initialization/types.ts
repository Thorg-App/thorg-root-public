import { ServerBaseUrl } from '@thorg/core-shared';

/**
 * Base interface for all webview initialization data.
 * All initialization data types should extend this interface.
 */
export interface WebviewInitData {
  /** Timestamp when the initialization data was created */
  readonly timestamp: number;
  /** Version of the initialization data format */
  readonly version: string;
}

/**
 * Base interface for Thorg server-aware webview initialization data.
 * Extends WebviewInitData with server connection information.
 */
export interface ThorgServerAwareInitData extends WebviewInitData {
  readonly serverBaseUrl: ServerBaseUrl;
}

/**
 * Initialization data specific to Thorg tab webviews.
 * Contains tab-specific configuration and state.
 */
export interface ThorgTabInitData extends ThorgServerAwareInitData {
  /** ID of the note to focus on initialization */
  readonly noteId?: string;
}

/**
 * Initialization data specific to Thorg panel webviews.
 * Contains panel-specific configuration and state.
 */
export interface ThorgPanelInitData extends ThorgServerAwareInitData {
  /** Panel-specific configuration options */
  readonly panelConfig?: Record<string, unknown>;
}

/**
 * Union type of all possible initialization data types.
 * Use this for type-safe handling of any initialization data.
 */
export type AnyWebviewInitializationData = ThorgTabInitData | ThorgPanelInitData;

/**
 * Result of attempting to extract initialization data from a webview.
 */
export interface InitializationDataExtractionResult<T extends WebviewInitData> {
  /** Whether extraction was successful */
  readonly success: boolean;
  /** The extracted data if successful, undefined if failed */
  readonly data?: T;
  /** Error message if extraction failed */
  readonly error?: string;
}
