# Plan Reviewer Notes

## Review Summary

Reviewed the implementation plan for extracting `VaultThorgServerClient` interface from `ThorgServerClient`. The plan is fundamentally sound with good SRP motivation, but has one blocking issue and one major concern.

## Key Findings

### Blocking Issue: L0 Interface Duplication (DRY Violation)

The plan specifies defining `ThorgServerClientL0` interface inline in the new `VaultThorgServerClientImpl.ts`, but this interface already exists in `ThorgServerClientImpl.ts` (lines 22-30):

```typescript
/** Low-level HTTP client interface for Thorg server communication. */
interface ThorgServerClientL0 {
  readonly baseUrl: ServerBaseUrl;
  readonly port: number;
  getCallWithRequest<T>(url: string): Promise<T>;
  postCallWithRequest<T>(url: string, request: any): Promise<T>;
}
```

Duplicating this violates DRY and creates maintenance burden. The fix is simple: export the interface from the existing file or create a shared file.

### Major Gap: Missing Unit Tests

Current tests (`ThorgServerClientImpl.test.ts`) only cover:
- `registerVault`
- `deregisterVault`

But the new `VaultThorgServerClient` interface has 4 methods. Missing tests for:
- `getVaultListForRegistration`
- `getVaultListForDeregistration`

While integration tests exist, unit tests for the L1 implementation should be added for completeness.

## Verification Performed

1. **Call site grep**: Confirmed all production call sites match CONTEXT.md:
   - `RegisterVaultHandler.ts`: 3 calls
   - `DeregisterVaultHandler.ts`: 2 calls

2. **Test file review**: Verified mock patterns need updating in:
   - `RegisterVaultHandler.test.ts` - currently mocks `getVaultListForRegistration`, `registerVault` directly
   - `DeregisterVaultHandler.test.ts` - currently mocks `getVaultListForDeregistration`, `deregisterVault` directly
   - `ThorgClientProviderImpl.test.ts` - has inline mock with all 4 vault methods

3. **Integration test review**: All 6 call sites in `ThorgServerClient.getVaultListForDeregistration.integtest.ts` correctly identified

4. **Export files**: Confirmed both `index.ts` files exist and need updates

## Strengths Noted

- Composition pattern (`client.vaultClient`) is idiomatic and discoverable
- Clean break (no deprecation) is correct for internal code
- File-by-file migration maintains test coverage
- Sequencing diagram correctly shows additive changes first

## Verdict: APPROVED WITH MINOR REVISIONS

Required before implementation:
1. Export or share `ThorgServerClientL0` interface
2. Add missing unit tests for `getVaultListFor*` methods
