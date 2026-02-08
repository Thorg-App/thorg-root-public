import { AdvancedConfigData } from './AdvancedConfigData';

/**
 * Interface for reading advanced configuration data.
 */
export interface AdvancedConfigDataReader {
  /**
   * Read advanced configuration data.
   *
   * Returns default values if configuration is not set.
   */
  readUnchecked(): Promise<AdvancedConfigData>;
}
