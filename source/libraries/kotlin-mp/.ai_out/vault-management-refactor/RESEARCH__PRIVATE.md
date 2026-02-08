# Vault Management Refactor - Private Research State

## Investigation Log

### Files Analyzed

1. **WorkspaceConfigJson.kt** - Complete read, understood DocVal pattern and JSON structure
2. **VaultProviderL0.kt** - Interface, simple abstraction
3. **VaultProviderL0Impl.kt** - Thin wrapper around VaultLocationMapImpl
4. **VaultProviderL1.kt** - Interface, circular dependency workaround documented in comments
5. **VaultProviderL1Impl.kt** - Delegates to InitialVaultsReader and VaultProviderL0
6. **InitialVaultsReader.kt** - Priority-based vault source resolution, well structured
7. **VaultLocationMap.kt** - Interface for in-memory vault tracking
8. **VaultLocationMapImpl.kt** - Thread-safe implementation with mutex
9. **VaultGetter.kt** - Simple read interface
10. **Vault.kt** - Interface, references VaultProviderL1 in doc
11. **VaultImpl.kt** - Implementation, serializable
12. **Workspace.kt** - Interface, vaults is val List<Vault>
13. **WorkspaceImpl.kt** - Implementation, vaults passed at construction
14. **ThorgKernelImpl.kt** - Holds VaultProviderL1, uses it minimally
15. **ThorgKernelBuilder.kt** - Main wiring, creates L0/L1, calls getInitialVaults()
16. **DendronYamlImpl.kt** - Uses VaultProviderL0 for vault creation
17. **InitialVaultsReaderTest.kt** - Good test coverage for priority logic

### Key Findings During Investigation

1. **L0/L1 split reason**: Comment in VaultProviderL1.kt explicitly states the split was to avoid circular dependency with dendron yaml provider

2. **Thread safety**: VaultLocationMapImpl uses Mutex - important to preserve in refactor

3. **WorkspaceImpl.vaults is val**: This is the main barrier to dynamic vault updates

4. **InitialVaultsReader creates WorkspaceConfigJson internally**: This is not ideal for DI/testing

5. **DendronYamlImpl dependency**: Uses VaultProviderL0.fetchVaultAtDirectoryPath and createAndRegisterVault - needs consideration in refactor

### Usages Found

**VaultProviderL0 usages:**
- InitialVaultsReaderTest (mock)
- DendronYamlImpl (parameter)
- VaultProviderL0Impl (implements)
- VaultProviderL1Impl (depends on)
- InitialVaultsReader (parameter)
- VaultImpl doc comment

**VaultProviderL1 usages:**
- ThorgKernelImpl (parameter)
- Vault.kt doc comment
- VaultProviderL1Impl (implements)

### Design Decisions Made

1. **Chose Approach A** (VaultRegistry + VaultConfigStore) over alternatives because:
   - Better SRP alignment
   - Clearer testing boundaries
   - Matches codebase patterns

2. **VaultFactory extraction**: Separating vault creation from registration makes testing easier

3. **Auto-persist implementation**: Write to VaultConfigStore on every add/remove operation

### Potential Gotchas for Implementation

1. **Workspace API change**: May need coordination if external code depends on `Workspace.vaults` property type

2. **DendronYamlImpl refactor**: Needs VaultFactory instead of VaultProviderL0

3. **Event emission**: Consider whether vault changes should emit events for FileWatcher

4. **Fallback behavior**: When falling back to child directories, should immediately persist to workspace_config.json

### Test Strategy

1. Unit tests for:
   - VaultRegistryImpl (add/remove/query)
   - VaultConfigStoreImpl (read/write)
   - VaultServiceImpl (integration of registry + store)
   - VaultInitializerImpl (priority logic)

2. Integration tests:
   - End-to-end vault add/remove with persistence verification

### Remaining Questions for User

1. Should `Workspace.vaults` become a suspend function?
2. Should vault changes emit events?
3. Should fallback discovery persist immediately?

## State for Next Iteration

- Research complete
- Ready to proceed with implementation
- Recommend starting with new interfaces, then implementations, then migration
