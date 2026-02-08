import { ThorgServerClient } from '../ThorgServerClient';

export interface ThorgClientProvider {
  /** Get the server client. */
  getClient(): Promise<ThorgServerClient>;

  getClientOrThrow(): ThorgServerClient;

  isClientReady(): boolean;

  /** For now supports only a single call to set client,
   * subsequent calls will throw error. */
  setServerClient(thorgServerClient: ThorgServerClient): void;
}
