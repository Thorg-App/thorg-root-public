# Research Review - Private Notes

## Review Process

1. Read the full research document
2. Validated key claims by checking actual source files:
   - VaultProviderL0.kt - confirmed no remove method
   - VaultProviderL1.kt - confirmed circular dependency comment
   - VaultLocationMap.kt - confirmed no remove method
   - WorkspaceImpl.kt - confirmed immutable vaults list
   - VaultLocationMapImpl.kt - confirmed Mutex usage
   - InitialVaultsReader.kt - confirmed priority-based initialization
   - WorkspaceConfigJson.kt - confirmed read/write capabilities
   - Workspace.kt - confirmed interface defines `val vaults: List<Vault>`
   - DendronYamlImpl.kt - confirmed VaultProviderL0 dependency
   - ThorgKernelBuilder.kt - confirmed wiring and VaultFromWorkspaceProvider usage

## Key Validation Points

All major claims in the research were accurate:
- The L0/L1 split is indeed a circular dependency workaround (explicitly documented)
- VaultLocationMap has no removeVault method
- WorkspaceImpl.vaults is immutable (val, not var)
- Thread safety is via Mutex in VaultLocationMapImpl
- VaultFromWorkspaceProvider delegates to workspace.vaults

## Concerns Not Raised in Public Review

1. **Backwards compatibility**: The research says "clean break refactor (no backward compatibility needed)" - this is good, but implementation should still ensure existing workspace_config.json files work.

2. **Migration order**: The migration strategy is sound, but in practice, changing WorkspaceImpl to use VaultService instead of static vaults will have ripple effects. May need to update tests incrementally.

3. **VaultGetter interface**: Research says "KEEP (VaultService extends it)" - this is correct. VaultGetter is a minimal interface that should remain.

## Implementation Priority Suggestions

If I were implementing:
1. Start with VaultRegistry (replaces VaultLocationMap) - smallest change
2. Add VaultConfigStore (wraps WorkspaceConfigJson for vault persistence)
3. Create VaultService (combines the above with add/remove logic)
4. Refactor InitialVaultsReader -> VaultInitializer
5. Update WorkspaceImpl to use VaultService
6. Delete old L0/L1 code
7. Update tests

## Questions I Had During Review

- Is VaultFactory really needed? The creation logic in VaultProviderL0Impl is simple. Answer: Probably for testability, but could be internal.
- Should VaultConfigStore be a public interface? Answer: Probably not - it's an implementation detail of VaultService.
- The research doesn't mention VaultIdProviderImpl - does this need updating? Answer: Checked grep, doesn't seem to depend on L0/L1 directly.

## Notes for Next Iteration

If changes are requested:
- The 5-interface concern is valid but not blocking
- The runBlocking suggestion is valid but pragmatic solution is acceptable
- Event emission can be deferred to follow-up task
