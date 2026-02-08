# Implementation Planner Notes

## Task Analysis

This is a well-scoped refactoring task that follows the **Single Responsibility Principle (SRP)**. The `ThorgServerClient` interface currently has ~17 methods mixing different concerns. Extracting vault-related operations into a dedicated interface improves cohesion.

## Key Design Decisions

### 1. Composition via Accessor (`client.vaultClient`)

**Why this approach**:
- Maintains discoverability - vault operations are clearly accessible from the main client
- Allows lazy initialization if needed in the future
- Follows TypeScript/JavaScript idioms (similar to `axios.interceptors`, `jest.mock`, etc.)
- Clean separation without over-complicating the API

**Alternative rejected**: Separate factory method (`ThorgClientFactory.createVaultClient()`)
- Would require managing two separate client instances
- Less discoverable for users of the API

### 2. Clean Break (No Deprecation)

The plan recommends removing the old methods entirely rather than deprecating them because:
- This is internal code (no external consumers)
- Clean break reduces cognitive load and tech debt
- All call sites are known and can be updated atomically

### 3. L0 Client Interface Reuse

The `ThorgServerClientL0` interface (HTTP operations) is reused by both implementations. This follows DRY - the HTTP layer logic is shared without duplication.

## Sequencing Rationale

The plan emphasizes a specific order to maintain compilability:

1. **Create new files first** (additive, no breaks)
2. **Add `vaultClient` property** while keeping old methods (backward compatible)
3. **Update call sites** one file at a time with corresponding tests
4. **Remove old methods last** (breaking change happens after all consumers updated)

This approach ensures `npm run compile` passes after each step, making debugging easier if issues arise.

## Test Strategy Notes

The mock pattern in existing tests (`mockThorgClient = { method: vi.fn() }`) needs updating to support nested structure. The plan provides explicit before/after examples to make this straightforward.

## Estimated Effort

- **Implementation**: ~1-2 hours
- **Testing verification**: ~30 minutes
- **Total**: ~2-3 hours

The refactoring is mechanical and low-risk given the clear boundaries and comprehensive test coverage.

## Verification Checklist

After implementation, verify:
- [ ] `npm run compile` passes
- [ ] `npm run test` passes (all unit tests)
- [ ] `npm run test:vscode` passes (VSCode integration tests)
- [ ] No remaining references to old method signatures (grep check)
