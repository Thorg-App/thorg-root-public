# Vault Registration Client Implementation

## Summary
Added client-side TypeScript functions for vault registration and deregistration API.

## Changes Made

### New Data Types
- `RegisterVaultApiRequest` - Request to register a vault (path property)
- `RegisterVaultApiReply` - Response with vaultPath, vaultName, rootMdCreated
- `DeregisterVaultApiRequest` - Request to deregister a vault (path property)
- `DeregisterVaultApiReply` - Response with nullable vaultPath and vaultName

### Interface Updates
Added two methods to `ThorgServerClient` interface:
- `registerVault(request: RegisterVaultApiRequest): Promise<RegisterVaultApiReply>`
- `deregisterVault(request: DeregisterVaultApiRequest): Promise<DeregisterVaultApiReply>`

### Implementation
- `ThorgServerClientL1Impl.registerVault()` - POST to `/vault/register`
- `ThorgServerClientL1Impl.deregisterVault()` - POST to `/vault/deregister`

### Tests
Added unit tests in `ThorgServerClientImpl.test.ts`:
- `registerVault` test verifying correct POST call
- `deregisterVault` tests for both vault found and not found cases

## Files Modified
- `thorg-core-shared-ts/src/core/thorgClient/data/RegisterVaultApiRequest.ts` (new)
- `thorg-core-shared-ts/src/core/thorgClient/data/RegisterVaultApiReply.ts` (new)
- `thorg-core-shared-ts/src/core/thorgClient/data/DeregisterVaultApiRequest.ts` (new)
- `thorg-core-shared-ts/src/core/thorgClient/data/DeregisterVaultApiReply.ts` (new)
- `thorg-core-shared-ts/src/core/thorgClient/data/index.ts` - Added exports
- `thorg-core-shared-ts/src/core/thorgClient/ThorgServerClient.ts` - Added interface methods
- `thorg-core-shared-ts/src/core/thorgClient/impl/ThorgServerClientImpl.ts` - Added implementations
- `thorg-core-shared-ts/src/core/thorgClient/impl/ThorgServerClientImpl.test.ts` - Added unit tests
- `thorg-core-shared-ts/src/core/thorgClient/ThorgClientProvider/impl/ThorgClientProviderImpl.test.ts` - Updated mock

## Verification
- TypeScript compilation passes (dry-run confirmed no errors)
- Tests written following existing patterns (GIVEN/WHEN/THEN)
- Note: Full test run blocked by disk space issues in environment (unrelated to code changes)
