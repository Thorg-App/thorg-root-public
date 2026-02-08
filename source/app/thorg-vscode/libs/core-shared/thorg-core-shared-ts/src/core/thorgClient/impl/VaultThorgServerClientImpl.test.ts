import { describe, it, expect, beforeEach, vi } from 'vitest';
import { VaultThorgServerClientImpl } from './VaultThorgServerClientImpl';
import { RegisterVaultApiRequest, RegisterVaultApiReply } from '../data';
import { DeregisterVaultApiRequest, DeregisterVaultApiReply } from '../data';
import { VaultApiReply } from '../data';
import { ThorgServerClientL0 } from './ThorgServerClientImpl';

describe('VaultThorgServerClientImpl', () => {
  let client: VaultThorgServerClientImpl;
  let mockL0Client: {
    getCallWithRequest: ReturnType<typeof vi.fn>;
    postCallWithRequest: ReturnType<typeof vi.fn>;
  };

  beforeEach(() => {
    // Create mock L0 client
    mockL0Client = {
      postCallWithRequest: vi.fn(),
      getCallWithRequest: vi.fn(),
    };

    // Create client instance
    client = new VaultThorgServerClientImpl(mockL0Client as unknown as ThorgServerClientL0);
  });

  describe('registerVault', () => {
    it('GIVEN a valid request WHEN registerVault is called THEN should call POST vault/register', async () => {
      // GIVEN
      const request: RegisterVaultApiRequest = { path: '/test/vault/path' };
      const expectedReply: RegisterVaultApiReply = {
        vaultPath: '/test/vault/path',
        vaultName: 'path',
        rootMdCreated: true,
      };
      mockL0Client.postCallWithRequest.mockResolvedValue(expectedReply);

      // WHEN
      const result = await client.registerVault(request);

      // THEN
      expect(mockL0Client.postCallWithRequest).toHaveBeenCalledWith('vault/register', request);
      expect(result).toEqual(expectedReply);
    });
  });

  describe('deregisterVault', () => {
    it('GIVEN a registered vault WHEN deregisterVault is called THEN should call POST vault/deregister and return vault info', async () => {
      // GIVEN
      const request: DeregisterVaultApiRequest = { path: '/test/vault/path' };
      const expectedReply: DeregisterVaultApiReply = {
        vaultPath: '/test/vault/path',
        vaultName: 'path',
      };
      mockL0Client.postCallWithRequest.mockResolvedValue(expectedReply);

      // WHEN
      const result = await client.deregisterVault(request);

      // THEN
      expect(mockL0Client.postCallWithRequest).toHaveBeenCalledWith('vault/deregister', request);
      expect(result).toEqual(expectedReply);
    });

    it('GIVEN a non-existent vault WHEN deregisterVault is called THEN should return null values', async () => {
      // GIVEN
      const request: DeregisterVaultApiRequest = { path: '/non/existent/path' };
      const expectedReply: DeregisterVaultApiReply = {
        vaultPath: null,
        vaultName: null,
      };
      mockL0Client.postCallWithRequest.mockResolvedValue(expectedReply);

      // WHEN
      const result = await client.deregisterVault(request);

      // THEN
      expect(mockL0Client.postCallWithRequest).toHaveBeenCalledWith('vault/deregister', request);
      expect(result).toEqual(expectedReply);
    });
  });

  describe('getVaultListForRegistration', () => {
    it('GIVEN vaults available WHEN getVaultListForRegistration is called THEN should return list of vaults', async () => {
      // GIVEN
      const expectedVaults: VaultApiReply[] = [
        { name: 'vault-1', path: '/path/to/vault1' },
        { name: 'vault-2', path: '/path/to/vault2' },
      ];
      mockL0Client.getCallWithRequest.mockResolvedValue(expectedVaults);

      // WHEN
      const result = await client.getVaultListForRegistration();

      // THEN
      expect(mockL0Client.getCallWithRequest).toHaveBeenCalledWith('vault/get-list-for-registration');
      expect(result).toEqual(expectedVaults);
    });

    it('GIVEN no vaults available WHEN getVaultListForRegistration is called THEN should return empty array', async () => {
      // GIVEN
      mockL0Client.getCallWithRequest.mockResolvedValue([]);

      // WHEN
      const result = await client.getVaultListForRegistration();

      // THEN
      expect(mockL0Client.getCallWithRequest).toHaveBeenCalledWith('vault/get-list-for-registration');
      expect(result).toEqual([]);
    });
  });

  describe('getVaultListForDeregistration', () => {
    it('GIVEN vaults registered WHEN getVaultListForDeregistration is called THEN should return vaults ordered by deregistration likelihood', async () => {
      // GIVEN
      const expectedVaults: VaultApiReply[] = [
        { name: 'least-used-vault', path: '/path/to/least-used' },
        { name: 'most-used-vault', path: '/path/to/most-used' },
      ];
      mockL0Client.getCallWithRequest.mockResolvedValue(expectedVaults);

      // WHEN
      const result = await client.getVaultListForDeregistration();

      // THEN
      expect(mockL0Client.getCallWithRequest).toHaveBeenCalledWith('vault/get-list-for-deregistration');
      expect(result).toEqual(expectedVaults);
    });

    it('GIVEN no vaults registered WHEN getVaultListForDeregistration is called THEN should return empty array', async () => {
      // GIVEN
      mockL0Client.getCallWithRequest.mockResolvedValue([]);

      // WHEN
      const result = await client.getVaultListForDeregistration();

      // THEN
      expect(mockL0Client.getCallWithRequest).toHaveBeenCalledWith('vault/get-list-for-deregistration');
      expect(result).toEqual([]);
    });
  });
});
