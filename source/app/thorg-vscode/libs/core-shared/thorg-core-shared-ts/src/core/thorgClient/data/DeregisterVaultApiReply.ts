/**
 * API response for vault de-registration.
 */
export interface DeregisterVaultApiReply {
  /** Absolute path to the de-registered vault, or null if no vault was registered at that path */
  vaultPath: string | null;

  /** Name of the de-registered vault, or null if no vault was registered at that path */
  vaultName: string | null;
}
