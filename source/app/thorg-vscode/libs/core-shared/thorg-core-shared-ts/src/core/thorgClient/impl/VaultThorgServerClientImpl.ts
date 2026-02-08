import { RegisterVaultApiRequest, RegisterVaultApiReply } from '../data';
import { DeregisterVaultApiRequest, DeregisterVaultApiReply } from '../data';
import { VaultApiReply } from '../data';
import { VaultThorgServerClient } from '../VaultThorgServerClient';
import { ThorgServerClientL0 } from './ThorgServerClientImpl';

/** Implementation of vault management client operations. */
export class VaultThorgServerClientImpl implements VaultThorgServerClient {
  constructor(private readonly l0Client: ThorgServerClientL0) {}

  async registerVault(request: RegisterVaultApiRequest): Promise<RegisterVaultApiReply> {
    return await this.l0Client.postCallWithRequest<RegisterVaultApiReply>(
      'vault/register',
      request
    );
  }

  async deregisterVault(request: DeregisterVaultApiRequest): Promise<DeregisterVaultApiReply> {
    return await this.l0Client.postCallWithRequest<DeregisterVaultApiReply>(
      'vault/deregister',
      request
    );
  }

  async getVaultListForRegistration(): Promise<VaultApiReply[]> {
    return await this.l0Client.getCallWithRequest<VaultApiReply[]>(
      'vault/get-list-for-registration'
    );
  }

  async getVaultListForDeregistration(): Promise<VaultApiReply[]> {
    return await this.l0Client.getCallWithRequest<VaultApiReply[]>(
      'vault/get-list-for-deregistration'
    );
  }
}
