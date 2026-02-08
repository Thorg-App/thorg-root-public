import { RegisterVaultApiRequest, RegisterVaultApiReply } from './data';
import { DeregisterVaultApiRequest, DeregisterVaultApiReply } from './data';
import { VaultApiReply } from './data';

/**
 * Client interface for vault management operations.
 *
 * Access via {@link ThorgServerClient.vaultClient}.
 */
export interface VaultThorgServerClient {
  /**
   * Register a directory as a vault.
   *
   * If root.md does not exist, it will be created with a generated id.
   *
   * @param request - Request containing the path to the directory to register
   * @returns Registration result with vault details
   */
  registerVault(request: RegisterVaultApiRequest): Promise<RegisterVaultApiReply>;

  /**
   * De-register a vault from the workspace.
   *
   * Removes the vault from the workspace configuration without deleting any files on disk.
   *
   * @param request - Request containing the path to the vault to de-register
   * @returns De-registration result with vault details (null if vault was not registered)
   */
  deregisterVault(request: DeregisterVaultApiRequest): Promise<DeregisterVaultApiReply>;

  /**
   * Returns directories eligible for vault registration.
   *
   * Scans the workspace for folders containing a valid root.md that are not yet registered as vaults.
   *
   * @returns List of directories that can be registered as vaults
   */
  getVaultListForRegistration(): Promise<VaultApiReply[]>;

  /**
   * Returns vaults ordered by likelihood for de-registration.
   *
   * Vaults that are least recently used appear first (most likely candidates for de-registration),
   * while vaults most recently used appear last.
   *
   * @returns List of vaults ordered by de-registration likelihood (least recently used first)
   */
  getVaultListForDeregistration(): Promise<VaultApiReply[]>;
}
