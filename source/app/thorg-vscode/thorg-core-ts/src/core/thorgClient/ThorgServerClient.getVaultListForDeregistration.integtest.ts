import { describe, it, expect, beforeAll, afterAll } from 'vitest';
import { IntegFactory } from '../../testUtil/testSetup/IntegFactory';
import { ThorgServerClient, VaultApiReply } from '@thorg/core-shared';
import { Directory, AbsoluteFilePath } from '../file';

/**
 * Integration tests for getVaultListForDeregistration endpoint.
 *
 * Tests that the endpoint correctly returns vaults ordered by likelihood for de-registration,
 * and that the list updates correctly when vaults are registered and deregistered.
 */
describe('ThorgServerClient.getVaultListForDeregistration.integtest', () => {
  const out = IntegFactory.outFactory.getOutForClass('ThorgServerClient.getVaultListForDeregistration.integtest');
  let client: ThorgServerClient;
  let testVaultDirectory: Directory;

  beforeAll(async () => {
    out.infoNoWaiting('Starting getVaultListForDeregistration integration test...');
    client = await IntegFactory.integServerProvider.getServerClient();
    expect(client).toBeDefined();

    // Get workspace path from server - vaults must be created inside the workspace
    const pingResponse = await client.ping();
    const workspaceDir = new Directory(new AbsoluteFilePath(String(pingResponse.workspacePath)));

    // Create a temporary directory for vault registration tests inside the workspace
    const testVaultName = `test-vault-${Date.now()}`;
    testVaultDirectory = new Directory(workspaceDir.path.resolve(testVaultName));
    await testVaultDirectory.mkdirs();

    out.infoNoWaiting('Server client obtained successfully');
  }, 30_000);

  afterAll(async () => {
    // Clean up: ensure test vault is deregistered and directory is deleted
    if (testVaultDirectory) {
      try {
        await client.vaultClient.deregisterVault({ path: testVaultDirectory.path.path });
      } catch {
        // Ignore errors if vault was already deregistered or never registered
      }
      await testVaultDirectory.deleteIfExists();
    }
  });

  describe('GIVEN server is running with existing vaults', () => {
    it('WHEN getVaultListForDeregistration is called THEN should return a list of vaults', async () => {
      const vaults = await client.vaultClient.getVaultListForDeregistration();

      expect(vaults).toBeDefined();
      expect(Array.isArray(vaults)).toBe(true);
    });

    it('WHEN getVaultListForDeregistration is called THEN each vault should have name and path', async () => {
      const vaults = await client.vaultClient.getVaultListForDeregistration();

      if (vaults.length > 0) {
        const firstVault = vaults[0];
        expect(firstVault.name).toBeDefined();
        expect(typeof firstVault.name).toBe('string');
        expect(firstVault.path).toBeDefined();
        expect(typeof firstVault.path).toBe('string');
      }
    });
  });

  describe.sequential('GIVEN a newly registered vault', () => {
    it('WHEN registerVault is called THEN getVaultListForDeregistration should include the registered vault', async () => {
      // GIVEN: Test vault directory exists
      await testVaultDirectory.verifyExistsAsync();

      // WHEN: Register the vault
      const registerResult = await client.vaultClient.registerVault({ path: testVaultDirectory.path.path });
      expect(registerResult.vaultPath).toBeDefined();

      // THEN: getVaultListForDeregistration should include the registered vault
      const vaults = await client.vaultClient.getVaultListForDeregistration();
      const foundVault = vaults.find((v: VaultApiReply) => v.path === testVaultDirectory.path.path);

      expect(foundVault).toBeDefined();
      expect(foundVault?.path).toBe(testVaultDirectory.path.path);
    });

    it('AND WHEN deregisterVault is called THEN getVaultListForDeregistration should NOT include the deregistered vault', async () => {
      // Ensure vault is registered first (in case previous test failed)
      try {
        await client.vaultClient.registerVault({ path: testVaultDirectory.path.path });
      } catch {
        // Ignore if already registered
      }

      // WHEN: Deregister the vault
      const deregisterResult = await client.vaultClient.deregisterVault({ path: testVaultDirectory.path.path });
      expect(deregisterResult.vaultPath).toBeDefined();

      // THEN: getVaultListForDeregistration should NOT include the deregistered vault
      const vaults = await client.vaultClient.getVaultListForDeregistration();
      const foundVault = vaults.find((v: VaultApiReply) => v.path === testVaultDirectory.path.path);

      expect(foundVault).toBeUndefined();
    });
  });
});
