import { describe, it, expect } from 'vitest';
import {
  createWorkspaceConfigSimplifiedDocless,
  WorkspaceConfigSimplifiedDocless,
} from './WorkspaceConfigSimplifiedDocless';
import { VaultConfig, createVaultConfig } from './VaultConfig';
import { Vaults } from './Vaults';

describe('WorkspaceConfigSimplifiedDocless', () => {
  describe('createWorkspaceConfigSimplifiedDocless', () => {
    it('should create config with empty vaults', () => {
      // GIVEN
      const vaults: Vaults = {};

      // WHEN
      const config = createWorkspaceConfigSimplifiedDocless(vaults);

      // THEN
      expect(config.vaults).toEqual({});
    });

    it('should create config with single vault', () => {
      // GIVEN
      const vaults: Vaults = {
        'notes': createVaultConfig(),
      };

      // WHEN
      const config = createWorkspaceConfigSimplifiedDocless(vaults);

      // THEN
      expect(Object.keys(config.vaults)).toHaveLength(1);
      expect(config.vaults['notes']).toBeDefined();
    });

    it('should create config with multiple vaults', () => {
      // GIVEN
      const vaults: Vaults = {
        'notes': createVaultConfig(),
        'projects/work': createVaultConfig(),
        'archive/2024': createVaultConfig(),
      };

      // WHEN
      const config = createWorkspaceConfigSimplifiedDocless(vaults);

      // THEN
      expect(Object.keys(config.vaults)).toHaveLength(3);
      expect(config.vaults['notes']).toBeDefined();
      expect(config.vaults['projects/work']).toBeDefined();
      expect(config.vaults['archive/2024']).toBeDefined();
    });
  });
});

describe('VaultConfig', () => {
  describe('createVaultConfig', () => {
    it('should create empty VaultConfig', () => {
      // WHEN
      const config = createVaultConfig();

      // THEN
      expect(config).toEqual({});
    });
  });
});
