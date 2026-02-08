# Context for split-vault-client-interface

## Task Summary
Refactor `ThorgServerClient` to extract vault-related methods into a separate `VaultThorgServerClient` interface, accessible via `client.vaultClient`.

## Current State

### ThorgServerClient Interface
Location: `thorg-core-shared-ts/src/core/thorgClient/ThorgServerClient.ts`

The interface currently has ~17 methods, including 4 vault-related methods:
- `registerVault(request: RegisterVaultApiRequest): Promise<RegisterVaultApiReply>`
- `deregisterVault(request: DeregisterVaultApiRequest): Promise<DeregisterVaultApiReply>`
- `getVaultListForRegistration(): Promise<VaultApiReply[]>`
- `getVaultListForDeregistration(): Promise<VaultApiReply[]>`

### Implementation
Location: `thorg-core-shared-ts/src/core/thorgClient/impl/ThorgServerClientImpl.ts`
Class: `ThorgServerClientL1Impl`

### Call Sites (Production Code)
1. `src/vscode/commands/vault/RegisterVaultHandler.ts`:
   - `client.getVaultListForRegistration()`
   - `client.registerVault({ path: ... })`

2. `src/vscode/commands/vault/DeregisterVaultHandler.ts`:
   - `client.getVaultListForDeregistration()`
   - `client.deregisterVault({ path: ... })`

### Test Files Using Vault Methods
1. `thorg-core-ts/src/core/thorgClient/ThorgServerClient.getVaultListForDeregistration.integtest.ts`
2. `thorg-core-shared-ts/src/core/thorgClient/impl/ThorgServerClientImpl.test.ts`
3. Various mock setups in test files

## Desired State
```typescript
interface VaultThorgServerClient {
  registerVault(request: RegisterVaultApiRequest): Promise<RegisterVaultApiReply>;
  deregisterVault(request: DeregisterVaultApiRequest): Promise<DeregisterVaultApiReply>;
  getVaultListForRegistration(): Promise<VaultApiReply[]>;
  getVaultListForDeregistration(): Promise<VaultApiReply[]>;
}

interface ThorgServerClient extends ThorgLightClient {
  // ... existing non-vault methods ...
  readonly vaultClient: VaultThorgServerClient;
}
```

## Call Site Changes
```typescript
// Before
const vaults = await client.getVaultListForRegistration();
await client.registerVault({ path: ... });

// After
const vaults = await client.vaultClient.getVaultListForRegistration();
await client.vaultClient.registerVault({ path: ... });
```
