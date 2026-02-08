# Client for Register List - Implementation Summary

## Task
Add a TypeScript client method `getVaultListForRegistration()` to call the server endpoint that returns directories eligible for vault registration.

## Implementation

### Changes Made

1. **Interface** (`thorg-core-shared-ts/src/core/thorgClient/ThorgServerClient.ts`)
   - Added `getVaultListForRegistration(): Promise<VaultApiReply[]>` method signature
   - Added KDoc describing the method's purpose

2. **Implementation** (`thorg-core-shared-ts/src/core/thorgClient/impl/ThorgServerClientImpl.ts`)
   - Added `getVaultListForRegistration()` method in `ThorgServerClientL1Impl`
   - Uses URL path `vault/get-list-for-registration`

3. **Test Mock** (`thorg-core-shared-ts/src/core/thorgClient/ThorgClientProvider/impl/ThorgClientProviderImpl.test.ts`)
   - Added mock implementation for `getVaultListForRegistration`

### Pattern Followed
Followed the exact pattern of `getVaultListForDeregistration()`:
- Same return type: `Promise<VaultApiReply[]>`
- Same implementation approach using `l0Client.getCallWithRequest<VaultApiReply[]>()`

### Verification
- Full compilation passes (`./compile.sh`)
- All 848 tests pass (`npm run test:core`)

## Files Modified
- `thorg-core-shared-ts/src/core/thorgClient/ThorgServerClient.ts` (interface)
- `thorg-core-shared-ts/src/core/thorgClient/impl/ThorgServerClientImpl.ts` (implementation)
- `thorg-core-shared-ts/src/core/thorgClient/ThorgClientProvider/impl/ThorgClientProviderImpl.test.ts` (test mock)
