# Implementation Plan: Extract VaultThorgServerClient Interface

## Summary

Refactor `ThorgServerClient` to extract 4 vault-related methods into a dedicated `VaultThorgServerClient` interface. The vault client will be accessible via `client.vaultClient`, following the composition pattern. This improves SRP by separating vault operations from the main client interface.

## Approach

**Chosen Approach**: Composition via nested interface accessor (`client.vaultClient`)

**Rationale**:
- Maintains SRP: Vault operations are logically grouped
- Non-breaking path: Can deprecate old methods if needed (though we will do a clean break)
- Follows existing patterns in the codebase (e.g., `ThorgLightClient` extends pattern)

**Alternatives Considered**:
- **Separate factory method**: `ThorgClientFactory.createVaultClient()` - Rejected: Adds complexity, harder to discover
- **Multiple inheritance/mixin**: Not idiomatic in TypeScript, adds complexity

## Implementation Steps

### Step 1: Create VaultThorgServerClient Interface

**File**: `thorg-core-shared-ts/src/core/thorgClient/VaultThorgServerClient.ts` (NEW)

```typescript
import { RegisterVaultApiRequest, RegisterVaultApiReply } from './data';
import { DeregisterVaultApiRequest, DeregisterVaultApiReply } from './data';
import { VaultApiReply } from './data';

/**
 * Client interface for vault management operations.
 *
 * Access via `ThorgServerClient.vaultClient`.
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
```

### Step 2: Update ThorgServerClient Interface

**File**: `thorg-core-shared-ts/src/core/thorgClient/ThorgServerClient.ts`

**Changes**:
1. Add import for `VaultThorgServerClient`
2. Add `readonly vaultClient: VaultThorgServerClient` property
3. Remove the 4 vault method declarations (clean break)
4. Remove related imports that are now only used by VaultThorgServerClient

```typescript
// ADD import
import { VaultThorgServerClient } from './VaultThorgServerClient';

// REMOVE imports (move to VaultThorgServerClient.ts)
// - RegisterVaultApiRequest, RegisterVaultApiReply
// - DeregisterVaultApiRequest, DeregisterVaultApiReply
// - VaultApiReply

export interface ThorgServerClient extends ThorgLightClient {
  readonly baseUrl: ServerBaseUrl;
  readonly port: number;

  /** Vault management operations. */
  readonly vaultClient: VaultThorgServerClient;

  // ... keep all other methods ...

  // REMOVE these 4 methods:
  // - registerVault(...)
  // - deregisterVault(...)
  // - getVaultListForRegistration()
  // - getVaultListForDeregistration()
}
```

### Step 3: Create VaultThorgServerClientImpl

**File**: `thorg-core-shared-ts/src/core/thorgClient/impl/VaultThorgServerClientImpl.ts` (NEW)

```typescript
import { RegisterVaultApiRequest, RegisterVaultApiReply } from '../data';
import { DeregisterVaultApiRequest, DeregisterVaultApiReply } from '../data';
import { VaultApiReply } from '../data';
import { VaultThorgServerClient } from '../VaultThorgServerClient';

/** Low-level HTTP client interface for Thorg server communication. */
interface ThorgServerClientL0 {
  getCallWithRequest<T>(url: string): Promise<T>;
  postCallWithRequest<T>(url: string, request: any): Promise<T>;
}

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
```

### Step 4: Update ThorgServerClientL1Impl

**File**: `thorg-core-shared-ts/src/core/thorgClient/impl/ThorgServerClientImpl.ts`

**Changes**:
1. Import `VaultThorgServerClient` and `VaultThorgServerClientImpl`
2. Add `readonly vaultClient: VaultThorgServerClient` property
3. Initialize `vaultClient` in constructor
4. Remove the 4 vault method implementations
5. Extract `ThorgServerClientL0` interface to a shared location (or keep inline in both files)

```typescript
import { VaultThorgServerClient } from '../VaultThorgServerClient';
import { VaultThorgServerClientImpl } from './VaultThorgServerClientImpl';

export class ThorgServerClientL1Impl implements ThorgServerClient {
  private l0Client: ThorgServerClientL0;
  private out: Out;
  public readonly vaultClient: VaultThorgServerClient;

  constructor(l0Client: ThorgServerClientL0, outFactory: OutFactory) {
    this.l0Client = l0Client;
    this.out = outFactory.getOutForClass('ThorgServerClientL1');
    this.vaultClient = new VaultThorgServerClientImpl(l0Client);
  }

  // REMOVE these 4 methods:
  // - registerVault(...)
  // - deregisterVault(...)
  // - getVaultListForRegistration()
  // - getVaultListForDeregistration()

  // ... keep all other methods ...
}
```

### Step 5: Update Exports

**File**: `thorg-core-shared-ts/src/core/thorgClient/index.ts`

**Add**:
```typescript
export { VaultThorgServerClient } from './VaultThorgServerClient';
```

**File**: `thorg-core-shared-ts/src/core/thorgClient/impl/index.ts`

**Add**:
```typescript
export { VaultThorgServerClientImpl } from './VaultThorgServerClientImpl';
```

### Step 6: Update Call Sites (Production Code)

#### 6a. RegisterVaultHandler.ts

**File**: `src/vscode/commands/vault/RegisterVaultHandler.ts`

**Change call sites from**:
```typescript
vaults = await client.getVaultListForRegistration();
// ...
const result = await client.registerVault({ path: selectedVault.path });
// ...
const result = await client.registerVault({ path: vaultPath });
```

**To**:
```typescript
vaults = await client.vaultClient.getVaultListForRegistration();
// ...
const result = await client.vaultClient.registerVault({ path: selectedVault.path });
// ...
const result = await client.vaultClient.registerVault({ path: vaultPath });
```

#### 6b. DeregisterVaultHandler.ts

**File**: `src/vscode/commands/vault/DeregisterVaultHandler.ts`

**Change call sites from**:
```typescript
const vaults = await client.getVaultListForDeregistration();
// ...
await client.deregisterVault({ path: selectedVault.path });
```

**To**:
```typescript
const vaults = await client.vaultClient.getVaultListForDeregistration();
// ...
await client.vaultClient.deregisterVault({ path: selectedVault.path });
```

### Step 7: Update Tests

#### 7a. ThorgServerClientImpl.test.ts

**File**: `thorg-core-shared-ts/src/core/thorgClient/impl/ThorgServerClientImpl.test.ts`

**Action**: Remove vault-related tests (they will move to VaultThorgServerClientImpl.test.ts)

Remove these test blocks:
- `describe('registerVault', ...)`
- `describe('deregisterVault', ...)`

#### 7b. Create VaultThorgServerClientImpl.test.ts (NEW)

**File**: `thorg-core-shared-ts/src/core/thorgClient/impl/VaultThorgServerClientImpl.test.ts`

Move the vault tests here with updated class references.

#### 7c. RegisterVaultHandler.test.ts

**File**: `src/vscode/commands/vault/RegisterVaultHandler.test.ts`

**Changes**:
1. Update mock to have nested `vaultClient`:

```typescript
// Before
mockThorgClient = {
  getVaultListForRegistration: vi.fn(),
  registerVault: vi.fn(),
};

// After
let mockVaultClient: {
  getVaultListForRegistration: ReturnType<typeof vi.fn>;
  registerVault: ReturnType<typeof vi.fn>;
};
mockVaultClient = {
  getVaultListForRegistration: vi.fn(),
  registerVault: vi.fn(),
};
mockThorgClient = {
  vaultClient: mockVaultClient,
};
```

2. Update all assertions from `mockThorgClient.getVaultListForRegistration` to `mockVaultClient.getVaultListForRegistration`

#### 7d. DeregisterVaultHandler.test.ts

**File**: `src/vscode/commands/vault/DeregisterVaultHandler.test.ts`

**Changes**: Same pattern as RegisterVaultHandler.test.ts

```typescript
// Before
mockThorgClient = {
  getVaultListForDeregistration: vi.fn(),
  deregisterVault: vi.fn(),
};

// After
let mockVaultClient: {
  getVaultListForDeregistration: ReturnType<typeof vi.fn>;
  deregisterVault: ReturnType<typeof vi.fn>;
};
mockVaultClient = {
  getVaultListForDeregistration: vi.fn(),
  deregisterVault: vi.fn(),
};
mockThorgClient = {
  vaultClient: mockVaultClient,
};
```

#### 7e. ThorgClientProviderImpl.test.ts

**File**: `thorg-core-shared-ts/src/core/thorgClient/ThorgClientProvider/impl/ThorgClientProviderImpl.test.ts`

**Changes**: Update `mockClient` to include `vaultClient`:

```typescript
const mockVaultClient = {
  registerVault: async () => ({ vaultPath: '/test/vault', vaultName: 'test-vault', rootMdCreated: true }),
  deregisterVault: async () => ({ vaultPath: '/test/vault', vaultName: 'test-vault' }),
  getVaultListForRegistration: async () => [],
  getVaultListForDeregistration: async () => [],
};

mockClient = {
  // ... existing properties ...
  vaultClient: mockVaultClient,
  // REMOVE direct vault methods from here
} as ThorgServerClient;
```

#### 7f. Integration Test

**File**: `thorg-core-ts/src/core/thorgClient/ThorgServerClient.getVaultListForDeregistration.integtest.ts`

**Changes**: Update all `client.` calls to `client.vaultClient.`:

```typescript
// Before
const vaults = await client.getVaultListForDeregistration();
await client.registerVault({ path: testVaultDirectory.path.path });
await client.deregisterVault({ path: testVaultDirectory.path.path });

// After
const vaults = await client.vaultClient.getVaultListForDeregistration();
await client.vaultClient.registerVault({ path: testVaultDirectory.path.path });
await client.vaultClient.deregisterVault({ path: testVaultDirectory.path.path });
```

## Dependencies & Sequencing

The implementation MUST follow this order to maintain compilability at each step:

```
Step 1: Create VaultThorgServerClient interface (NEW file - no breaks)
    |
    v
Step 3: Create VaultThorgServerClientImpl (NEW file - no breaks)
    |
    v
Step 5: Update exports (NEW exports - no breaks)
    |
    v
Step 4: Update ThorgServerClientL1Impl (ADD vaultClient property, KEEP old methods)
    |
    v
Step 2: Update ThorgServerClient interface (ADD vaultClient, KEEP old methods temporarily)
    |
    v
Step 6 + Step 7: Update call sites AND tests together (per file)
    |
    v
Final: Remove old vault methods from interface and implementation
```

**Note**: Steps 6 and 7 should be done file-by-file to maintain test coverage:
1. Update RegisterVaultHandler.ts + RegisterVaultHandler.test.ts
2. Update DeregisterVaultHandler.ts + DeregisterVaultHandler.test.ts
3. Update integration test
4. Update ThorgClientProviderImpl.test.ts
5. Move unit tests to VaultThorgServerClientImpl.test.ts
6. Remove old methods from interface and implementation

## Testing Strategy

1. **Unit Tests**:
   - Create `VaultThorgServerClientImpl.test.ts` with tests moved from `ThorgServerClientImpl.test.ts`
   - Update mock patterns in handler tests to use nested `vaultClient`

2. **Integration Tests**:
   - Update existing `ThorgServerClient.getVaultListForDeregistration.integtest.ts`
   - No new integration tests needed (same functionality, different access path)

3. **Verification**:
   - Run `npm run compile` after each major step
   - Run `npm run test` to verify all tests pass
   - Run `npm run test:vscode` for VSCode-specific tests

## Documentation Updates

1. Update CONTEXT.md in `.ai_out/split-vault-client-interface/` to mark as completed
2. No CLAUDE.md updates needed (this is internal refactoring)

## Open Questions

None - the requirements are well-defined and the approach is straightforward.

## Risks & Mitigations

| Risk | Likelihood | Impact | Mitigation |
|------|------------|--------|------------|
| Missed call site | Low | Medium | Use grep/TypeScript compiler errors to find all usages |
| Test coverage gap | Low | Low | Run full test suite before and after |
| Breaking change for external consumers | N/A | N/A | This is internal - no external API |

## Files Summary

### New Files
- `thorg-core-shared-ts/src/core/thorgClient/VaultThorgServerClient.ts`
- `thorg-core-shared-ts/src/core/thorgClient/impl/VaultThorgServerClientImpl.ts`
- `thorg-core-shared-ts/src/core/thorgClient/impl/VaultThorgServerClientImpl.test.ts`

### Modified Files
- `thorg-core-shared-ts/src/core/thorgClient/ThorgServerClient.ts`
- `thorg-core-shared-ts/src/core/thorgClient/impl/ThorgServerClientImpl.ts`
- `thorg-core-shared-ts/src/core/thorgClient/impl/ThorgServerClientImpl.test.ts`
- `thorg-core-shared-ts/src/core/thorgClient/index.ts`
- `thorg-core-shared-ts/src/core/thorgClient/impl/index.ts`
- `thorg-core-shared-ts/src/core/thorgClient/ThorgClientProvider/impl/ThorgClientProviderImpl.test.ts`
- `src/vscode/commands/vault/RegisterVaultHandler.ts`
- `src/vscode/commands/vault/RegisterVaultHandler.test.ts`
- `src/vscode/commands/vault/DeregisterVaultHandler.ts`
- `src/vscode/commands/vault/DeregisterVaultHandler.test.ts`
- `thorg-core-ts/src/core/thorgClient/ThorgServerClient.getVaultListForDeregistration.integtest.ts`
