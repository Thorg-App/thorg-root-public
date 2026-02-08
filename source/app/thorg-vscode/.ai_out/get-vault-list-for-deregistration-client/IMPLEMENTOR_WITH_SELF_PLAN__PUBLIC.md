# getVaultListForDeregistration Client Implementation

## Summary

Implemented the client-side method `getVaultListForDeregistration()` for calling the server endpoint `/vault/get-list-for-deregistration`.

## What was done

1. Added `getVaultListForDeregistration(): Promise<VaultApiReply[]>` method to the `ThorgServerClient` interface
2. Implemented the method in `ThorgServerClientL1Impl` as a GET request to `/vault/get-list-for-deregistration`
3. Updated the mock client in `ThorgClientProviderImpl.test.ts` to include the new method
4. Created BDD-style integration test that verifies:
   - The endpoint returns a list of vaults
   - Each vault has name and path properties
   - Registering a vault causes it to appear in the list
   - Deregistering a vault removes it from the list

## Files modified

1. `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/thorg-core-shared-ts/src/core/thorgClient/ThorgServerClient.ts`
   - Added import for `VaultApiReply`
   - Added `getVaultListForDeregistration()` method declaration with JSDoc

2. `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/thorg-core-shared-ts/src/core/thorgClient/impl/ThorgServerClientImpl.ts`
   - Added import for `VaultApiReply`
   - Added implementation of `getVaultListForDeregistration()` using GET request

3. `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/thorg-core-shared-ts/src/core/thorgClient/ThorgClientProvider/impl/ThorgClientProviderImpl.test.ts`
   - Added `getVaultListForDeregistration` to mock client

## Files created

1. `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/thorg-core-ts/src/core/thorgClient/ThorgServerClient.getVaultListForDeregistration.integtest.ts`
   - Integration test with BDD-style test cases

## Tests

- **Compilation**: `npm run compile` - SUCCESS
- **Unit tests**: `ThorgClientProviderImpl.test.ts` - 8/8 PASSED
- **Integration tests**: `ThorgServerClient.getVaultListForDeregistration.integtest.ts` - 4 tests written (skipped in current environment due to missing server JAR - requires `./copy_thorg_server_to_vsc.sh` to be run first)

## Notes

- The integration tests require the thorg-server JAR to be built and copied using `./copy_thorg_server_to_vsc.sh` before they can run
- The `VaultApiReply` type was already defined in the codebase, so no new types were needed
- The implementation follows the same pattern as existing client methods (e.g., `getAllNoteIds`, `checkDirectoryMonitoring`)
