# Plan Review: Extract VaultThorgServerClient Interface

## Executive Summary

The plan is well-structured and follows SRP principles by extracting vault-related operations into a dedicated interface. The composition pattern (`client.vaultClient`) is appropriate and discoverable. However, there are a few issues with the L0 interface sharing approach and the sequencing needs minor correction. Overall, this is a solid plan with minor revisions needed.

## Critical Issues (BLOCKERS)

### 1. L0 Interface Duplication vs. Export

- **Issue**: The plan defines `ThorgServerClientL0` interface inline in `VaultThorgServerClientImpl.ts` (Step 3), but this interface already exists in `ThorgServerClientImpl.ts` (lines 22-30). This creates knowledge duplication (violates DRY).
- **Impact**: Two separate interface definitions will need to be kept in sync; changes to L0 methods would require updates in two places.
- **Recommendation**: Export `ThorgServerClientL0` from `ThorgServerClientImpl.ts` or extract it to a separate file (e.g., `ThorgServerClientL0.ts`) and import in both implementation files.

```typescript
// Option A: Export from ThorgServerClientImpl.ts
export interface ThorgServerClientL0 { ... }

// Option B: New file thorgClient/impl/ThorgServerClientL0.ts
export interface ThorgServerClientL0 { ... }
```

## Major Concerns

### 1. Sequencing Order in Plan Is Incorrect

- **Concern**: The "Dependencies & Sequencing" section shows Step 3 before Step 5, but the bullet order in prose (Steps 1-7) differs from the dependency diagram.
- **Why**: The diagram shows correct order but the numbered steps in the plan body (1, 2, 3...) don't match. Step 4 comes before Step 2 in the actual execution flow.
- **Suggestion**: Renumber steps to match the actual dependency order shown in the diagram, or use clear labels like "Phase 1: Additive changes" and "Phase 2: Migration."

### 2. Missing `getVaultListForRegistration` and `getVaultListForDeregistration` Unit Tests

- **Concern**: The unit tests in `ThorgServerClientImpl.test.ts` only test `registerVault` and `deregisterVault`. The plan mentions moving these tests to `VaultThorgServerClientImpl.test.ts`, but there are no existing unit tests for `getVaultListForRegistration` and `getVaultListForDeregistration`.
- **Why**: The new `VaultThorgServerClientImpl` will have 4 methods but only 2 will have unit tests migrated.
- **Suggestion**: Add unit tests for all 4 methods in the new `VaultThorgServerClientImpl.test.ts`:
  - `registerVault` (existing)
  - `deregisterVault` (existing)
  - `getVaultListForRegistration` (NEW - needs test)
  - `getVaultListForDeregistration` (NEW - needs test)

## Simplification Opportunities (PARETO)

### 1. Keep Imports Together

- **Current**: The plan suggests removing vault imports from `ThorgServerClient.ts` and moving them to `VaultThorgServerClient.ts`.
- **Simpler**: The `ThorgServerClient.ts` imports are from `./data` which is a barrel export. Keeping them has zero cost. Only the interface methods need removal.
- **Value**: Avoids unnecessary file churn; the unused imports will be automatically cleaned by lint rules if needed.

### 2. Consider Keeping L0 Interface Internal

- **Current**: Plan creates a typed `ThorgServerClientL0` interface.
- **Alternative**: The L0 client already exists as `ThorgServerClientL0Impl`. Could directly accept the impl type.
- **Value**: If L0 is only used internally, dependency injection via concrete type is acceptable (KISS).

## Minor Suggestions

1. **Test file naming**: `VaultThorgServerClientImpl.test.ts` is correct and follows project conventions.

2. **TypeScript type assertion in tests**: The plan correctly shows using `ReturnType<typeof vi.fn>` for mock types. This is good practice.

3. **Integration test changes**: The plan correctly identifies all call sites in the integration test. The changes are mechanical and straightforward.

4. **Consider adding JSDoc link**: In `VaultThorgServerClient.ts`, the JSDoc says "Access via `ThorgServerClient.vaultClient`" but could also link to the parent interface using `{@link ThorgServerClient}`.

## Strengths

1. **Clean SRP separation**: Extracting vault operations into a focused interface is appropriate. The `ThorgServerClient` interface has 17+ methods which is getting large.

2. **Composition over inheritance**: Using `vaultClient` accessor follows TypeScript idioms and is discoverable (similar to `axios.interceptors`).

3. **Non-breaking path**: Adding `vaultClient` property while keeping old methods temporarily ensures compilability at each step.

4. **Comprehensive call site identification**: All production and test call sites are correctly identified. The grep results in CONTEXT.md match my verification.

5. **File-by-file test updates**: The strategy to update handler + test together maintains test coverage throughout refactoring.

6. **Clean break decision**: Removing old methods entirely (vs. deprecation) is correct for internal-only code with known call sites.

## Verification Checklist Reviewed

- [x] All call sites identified (verified via grep)
- [x] L0 interface correctly shared between implementations (BLOCKER - needs fix)
- [x] Exports correctly updated (plan includes both `index.ts` files)
- [x] Mock pattern in tests correctly specified (nested `vaultClient` pattern shown)
- [x] Integration test changes identified (all 6 call sites in integtest)

## Verdict

- [ ] APPROVED
- [x] APPROVED WITH MINOR REVISIONS
- [ ] NEEDS REVISION
- [ ] REJECTED

**Required revisions before implementation:**
1. Fix L0 interface duplication - either export from existing file or create shared file
2. Add unit tests for `getVaultListForRegistration` and `getVaultListForDeregistration` methods

**Optional improvements:**
- Clarify step numbering to match execution order
