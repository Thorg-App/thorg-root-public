import { ThorgBackendConfig } from '../ThorgBackendConfig';

export interface ThorgConfigProvider {
  getThorgBackendConfigNow(): ThorgBackendConfig;
}
