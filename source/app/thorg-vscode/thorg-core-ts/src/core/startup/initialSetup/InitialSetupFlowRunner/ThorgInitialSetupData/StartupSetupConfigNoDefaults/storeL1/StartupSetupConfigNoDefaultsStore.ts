import {
  StartupSetupConfigNoDefaults,
  StartupSetupConfigWithDefaults,
} from '../data/StartupSetupConfigNoDefaults';

/**
 * Store for reading and writing StartupSetupConfigNoDefaults from back storage.
 *
 */
export interface StartupSetupConfigNoDefaultsStore {
  /**
   * Read all global startup setup data from VSCode settings,
   * without performing any validation.
   */
  readUnchecked(): Promise<StartupSetupConfigNoDefaults>;

  /**
   * Write all global startup setup data to VSCode settings,
   * without performing any validation.
   */
  writeUnchecked(data: StartupSetupConfigNoDefaults): Promise<void>;
}

export interface StartupSetupConfigWithDefaultsReader {
  readUnchecked(): Promise<StartupSetupConfigWithDefaults>;
}
