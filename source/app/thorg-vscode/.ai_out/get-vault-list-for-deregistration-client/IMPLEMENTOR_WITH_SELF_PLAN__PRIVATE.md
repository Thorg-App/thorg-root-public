# Implementation Notes (Private)

## Current State
COMPLETE

## Implementation Details

### Interface Addition
```typescript
// ThorgServerClient.ts
getVaultListForDeregistration(): Promise<VaultApiReply[]>;
```

### Implementation
```typescript
// ThorgServerClientL1Impl.ts
async getVaultListForDeregistration(): Promise<VaultApiReply[]> {
  return await this.l0Client.getCallWithRequest<VaultApiReply[]>(
    'vault/get-list-for-deregistration'
  );
}
```

### Key Decisions
1. Used GET request (no request body) matching the server endpoint spec
2. Reused existing `VaultApiReply` type (already defined)
3. Followed existing patterns from similar methods like `getAllNoteIds()`

### Testing Notes
- Integration tests require server JAR which is built via `./copy_thorg_server_to_vsc.sh`
- Unit test mock was updated to include the new method

### Files Changed
- `thorg-core-shared-ts/src/core/thorgClient/ThorgServerClient.ts` (interface)
- `thorg-core-shared-ts/src/core/thorgClient/impl/ThorgServerClientImpl.ts` (implementation)
- `thorg-core-shared-ts/src/core/thorgClient/ThorgClientProvider/impl/ThorgClientProviderImpl.test.ts` (mock update)
- `thorg-core-ts/src/core/thorgClient/ThorgServerClient.getVaultListForDeregistration.integtest.ts` (new integration test)
