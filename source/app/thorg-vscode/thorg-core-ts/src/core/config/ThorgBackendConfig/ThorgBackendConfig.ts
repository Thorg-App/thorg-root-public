import { LogLevel } from '@thorg/core-shared';

/**
 * Advanced configuration options for Thorg backend.
 *
 * These settings are for advanced use cases and fine-tuning server behavior.
 */
export interface AdvancedConfig {
  /**
   * Minimum log level for server output.
   *
   * Logs at this level and above will be included in server output.
   * Lower levels will be filtered out.
   */
  readonly logLevel: LogLevel;
}

/**
 * [ThorgBackendConfig](thorg://notes/u45s77uohtumkv35k7wry1j)
 *
 * TypeScript mirror of the Kotlin ThorgConfig for JSON serialization.
 * This mirrors the structure from thorgServer/ThorgBackendConfig.kt
 *
 * @AnchorPoint("anchor_point.xall2vjXMhXOOnombuDdLoHD")
 */
export interface ThorgBackendConfig {
  readonly startup: StartupConfig;
  readonly visit: VisitConfig;
  readonly devOptions?: DevOptionsConfig;
  readonly advancedConfig: AdvancedConfig;
}

export interface StartupConfig {
  /** Path to the Thorg workspace directory.
   *
   * This path is obtained from the workspace gate check.
   */
  readonly workspacePath: string;

  /** Thorg username for this user. */
  readonly thorgUsername: string;

  /** Machine name that is unique under your chosen username. */
  readonly machineName: string;
}

export interface VisitConfig {
  /** Min Visitation Time: FOCUS event only gets recorded if you spent X amount of time within that note. */
  readonly minVisitationTimeMillis: number;
  /** Time (in milliseconds) of inactivity after which a focused note will be automatically unfocused. */
  readonly autoUnfocusTtlMillis: number;
}

export interface DevOptionsConfig {
  /** Extra output options. Primary use case is during development when running server in terminal to see certain messages in console. */
  readonly extraOutOptions?: ExtraOutOptions;
}

/**
 * Mirror of ExtraOutOptions enum from Kotlin server.
 * For now, we only support NONE as per instructions to not populate optional fields.
 */
export enum ExtraOutOptions {
  NONE = 'NONE',
}
