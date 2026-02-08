import { VisualPreferencesConfigData } from './VisualPreferencesConfigData';

export interface VisualPreferencesConfigDataReader {
  readUnchecked(): Promise<VisualPreferencesConfigData>;
}
