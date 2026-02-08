# Implementation Review - Private Notes

## Review Session: 2026-01-12

### Files Reviewed
- VaultRegistry.kt - Interface, clean
- VaultConfigStore.kt - Interface, clean
- VaultManager.kt - Interface, extends VaultGetter
- VaultRegistryImpl.kt - Good thread-safety pattern
- VaultConfigStoreImpl.kt - Works but data loss concern for future
- VaultManagerImpl.kt - Race condition in getOrCreate
- VaultInitializer.kt + VaultFactory - Good separation
- Workspace.kt - API changed to suspend fun getVaults()
- WorkspaceImpl.kt - Delegates to VaultManager
- ThorgKernelBuilder.kt - Main wiring, VaultFinder issue found
- Tests - Good coverage except missing VaultManagerImpl tests

### Key Finding: VaultFinder Stale List
The most critical issue found was that VaultFinderImpl is constructed with a static list of initial vaults at line 432-434 of ThorgKernelBuilder.kt. This completely undermines the goal of dynamic vault management.

The fix should either:
1. Make VaultFinder accept VaultGetter and query dynamically
2. Or use an event-based approach to update VaultFinder's internal list

Option 1 is simpler but adds a suspend requirement to VaultFinder methods.
Option 2 is more complex but keeps VaultFinder synchronous.

### Secondary Issues
1. Race condition in getOrCreate - can throw VaultAlreadyExistsException on concurrent calls
2. VaultConfigStoreImpl.write() discards existing VaultConfig data (currently empty but future-proofing concern)
3. No tests for VaultManagerImpl specifically

### Not Issues (Verified OK)
- Thread safety in VaultRegistryImpl - properly uses Mutex
- Logging - uses structured Out with appropriate ValTypes
- Exception handling - uses VaultAlreadyExistsException extending NonRetryableException
- Old files deleted - confirmed via glob searches
- VaultGetter interface preserved for compatibility

### If Re-review Needed
Focus on:
1. VaultFinder changes - how they handled dynamic vault list
2. VaultManagerImpl tests - verify they were added
3. getOrCreate race condition fix
