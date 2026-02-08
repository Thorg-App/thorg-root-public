import * as vscode from 'vscode';
import { ConfigurationSectionKey, KeyInConfigurationSection } from '@thorg/core-shared';
import { ConfigDefaultValue, PrePropertyConfig } from '@thorg/core';

/**
 * Configuration field definition that maps a data property to VSCode configuration.
 */
export interface ConfigurationField<TData, K extends keyof TData> {
  /** The key in VSCode configuration section (e.g., "serverPort") */
  readonly configKey: KeyInConfigurationSection;

  /** The default value to use when configuration is not set */
  readonly defaultValue: ConfigDefaultValue;
}

export namespace ConfigurationField {
  export function from<TData, K extends keyof TData>(
    prePropertyConfig: PrePropertyConfig
  ): ConfigurationField<TData, K> {
    return {
      configKey: prePropertyConfig.UnresolvedKey,
      defaultValue: prePropertyConfig.Config.default,
    };
  }
}

/**
 * Complete mapping definition for a data type's VSCode configuration.
 * Maps each property of TData to its corresponding VSCode configuration field.
 */
export type ConfigurationMapping<TData> = {
  readonly [K in keyof TData]: ConfigurationField<TData, K>;
};

export interface ConfigurationReader<TData> {
  readUnchecked(): Promise<TData>;
}

/**
 * Interface that configuration store implementations must satisfy.
 */
export interface ConfigurationStore<TData> extends ConfigurationReader<TData> {
  writeUnchecked(data: TData): Promise<void>;
}

/**
 * Abstract class that simplifies access to VSCode configuration values.
 * This class allows only reading functionality, and that is typically all we
 * need as writing will be performed by user modifying values inside VSCode
 * user interface.
 *
 * At this time the only time we need writing from code is when we require
 * certain values on startup (and cannot start with some defaults). For such case
 * we have {@link VSCodeConfigurationStoreBase}. However, look at
 * [Vsc Will Auto Fill the Default on Read](thorg://notes/o3okobrqmpztd0k6bphjbx6)
 * prior to using config writer from code, as it is generally should be avoided.
 *
 * For usage see {@link StartupSetupConfigWithDefaultsReaderVSC} */
export abstract class VSCodeConfigurationReaderBase<TData> implements ConfigurationReader<TData> {
  /**
   * Get the VSCode configuration section key for this store.
   */
  protected abstract getConfigurationSectionKey(): ConfigurationSectionKey;

  /**
   * Get the mapping between data fields and VSCode configuration keys.
   */
  protected abstract getConfigurationMapping(): ConfigurationMapping<TData>;

  /**
   * Get the VSCode configuration target for write operations.
   */
  protected abstract getConfigurationTarget(): vscode.ConfigurationTarget;

  /**
   * Read configuration data from VSCode settings.
   * Reads each field from VSCode config and falls back to defaults if not set.
   */
  async readUnchecked(): Promise<TData> {
    const config = vscode.workspace.getConfiguration(this.getConfigurationSectionKey());
    const mapping = this.getConfigurationMapping();
    const result = {} as TData;

    // Simple loop to read each field
    for (const fieldKey in mapping) {
      const field = mapping[fieldKey as keyof TData];

      // Get value from config or use default
      const value = config.get(field.configKey);
      if (value !== undefined) {
        result[fieldKey as keyof TData] = value as TData[keyof TData];
      } else {
        // This is not expected to actually happen as VSC config reader will auto provide default
        // value without us having to fill in the default.
        // [Vsc Will Auto Fill the Default on Read](thorg://notes/o3okobrqmpztd0k6bphjbx6)
        result[fieldKey as keyof TData] = field.defaultValue as TData[keyof TData];
      }
    }

    return result;
  }
}

/**
 * For usage documentation look at {@link VSCodeConfigurationReaderBase}.
 *
 * WARNING: Look at {@link writeUnchecked} prior to using this as base class.
 */
export abstract class VSCodeConfigurationStoreBase<TData>
  extends VSCodeConfigurationReaderBase<TData>
  implements ConfigurationStore<TData>
{
  /**
   * Write configuration data to VSCode settings.
   * Updates each field in VSCode configuration sequentially.
   *
   * WARNING: This will write all VALUES into configuration, so if you had
   * default values that you have READ in they will be written into CONFIG
   * as user values, therefore it will look like it's a user written value
   * from then on. See more at [Vsc Will Auto Fill the Default on Read](thorg://notes/o3okobrqmpztd0k6bphjbx6)
   */
  async writeUnchecked(data: TData): Promise<void> {
    const config = vscode.workspace.getConfiguration(this.getConfigurationSectionKey());
    const mapping = this.getConfigurationMapping();
    const target = this.getConfigurationTarget();

    // Simple loop to write each field (sequential instead of parallel)
    for (const fieldKey in mapping) {
      const field = mapping[fieldKey as keyof TData];
      const value = data[fieldKey as keyof TData];

      // Write to config one by one
      await config.update(field.configKey, value, target);
    }
  }
}
