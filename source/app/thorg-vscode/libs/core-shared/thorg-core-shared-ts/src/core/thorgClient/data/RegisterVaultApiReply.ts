/**
 * API response for vault registration.
 */
export interface RegisterVaultApiReply {
  /** Absolute path to the registered vault */
  vaultPath: string;

  /** Name of the registered vault */
  vaultName: string;

  /** True if root.md was created during registration, false if it already existed */
  rootMdCreated: boolean;
}
