# Vault Management Refactoring Research

## Summary

- **Current L0/L1 naming is misleading**: VaultProviderL0 manages in-memory vault tracking but doesn't know about WorkspaceConfigJson (the actual source of truth). VaultProviderL1 was created to avoid circular dependency with DendronYaml.
- **No remove vault capability**: The current architecture only supports adding vaults during initialization; no mechanism exists for dynamic vault removal or persistence of changes.
- **WorkspaceImpl holds immutable vault list**: Vaults are passed to WorkspaceImpl at construction and stored as `val vaults: List<Vault>`, preventing dynamic updates.
- **Persistence gap**: Adding/removing vaults does not update WorkspaceConfigJson automatically.
- **Proposed solution**: Replace L0/L1 with VaultRegistry (in-memory tracking) + VaultConfigStore (persistence layer), with clear SRP separation.

## Research Questions

1. What are the responsibilities of each current component?
2. How do vaults flow from initialization to runtime?
3. Where are the abstraction leaks and design issues?
4. How should the refactored architecture support add/remove with auto-persistence?

## Current Architecture Analysis

### Component Responsibilities

| Component | Declared Responsibility | Actual Responsibility |
|-----------|------------------------|----------------------|
| `VaultProviderL0` | "Creating and keeping track of existing Vaults" | In-memory vault storage via VaultLocationMap |
| `VaultProviderL0Impl` | Implementation of L0 | Creates VaultImpl instances, stores in VaultLocationMapImpl |
| `VaultProviderL1` | "Higher than L0" (circular dependency workaround) | Wraps L0, adds getInitialVaults() and getOrCreateVaultAtDirectory() |
| `VaultProviderL1Impl` | Implementation of L1 | Delegates to InitialVaultsReader and VaultProviderL0 |
| `InitialVaultsReader` | N/A (class doc missing) | Priority-based vault source resolution (WorkspaceConfigJson > dendron.yml > child dirs) |
| `VaultLocationMap` | "Fetch actual vault object from directory path" | In-memory map: path -> Vault |
| `VaultGetter` | Interface for getting vaults | Simple `getVaults(): List<Vault>` interface |
| `WorkspaceConfigJson` | "Source of truth for registered vaults" | Read/write workspace_config.json file |
| `WorkspaceImpl.vaults` | Holds workspace vaults | Immutable list set at construction |

### Initialization Flow

```
ThorgKernelBuilder.build()
    |
    +-> VaultProviderL1Impl created (with VaultProviderL0Impl inside)
    |
    +-> vaultProviderL1.getInitialVaults()
        |
        +-> InitialVaultsReader.getInitialVaults()
            |
            +-> Priority 1: workspace_config.json exists
            |     +-> WorkspaceConfigJson.read()
            |     +-> For each vault path: vaultProviderL0.createAndRegisterVault()
            |
            +-> Priority 2: dendron.yml exists
            |     +-> DendronMigrator.migrate() -> creates workspace_config.json
            |     +-> WorkspaceConfigJson.read()
            |     +-> For each vault path: vaultProviderL0.createAndRegisterVault()
            |
            +-> Priority 3: Fallback
                  +-> List child directories
                  +-> For each: vaultProviderL0.createAndRegisterVault()
    |
    +-> WorkspaceImpl created with initialVaults (immutable)
    |
    +-> ThorgKernelImpl created with vaultProviderL1
```

### Runtime Usage

- `Workspace.vaults` - Read-only access to vault list
- `VaultGetter.getVaults()` - Via VaultFromWorkspaceProvider delegates to workspace.vaults
- `VaultProviderL1.getOrCreateVaultAtDirectory()` - Only for creating vaults (not removal)

### Identified Issues

1. **Misleading naming**: "L0/L1" suggests layering but actual split is due to circular dependency workaround
2. **SRP violation**: VaultProviderL1Impl has multiple responsibilities (initialization + runtime vault provision)
3. **No persistence on modification**: If vaults are added via getOrCreateVaultAtDirectory(), WorkspaceConfigJson is NOT updated
4. **No remove capability**: VaultLocationMap has addVault() but no removeVault()
5. **Workspace holds stale snapshot**: WorkspaceImpl.vaults is immutable, any dynamic vault changes won't propagate
6. **InitialVaultsReader name**: "Initial" implies one-time use but the class could be misused

## Findings

### Key Locations

| File | Purpose |
|------|---------|
| `thorgCore/.../vault/VaultProviderL0.kt` | Interface: creates/tracks vaults |
| `thorgCore/.../vault/impl/VaultProviderL0Impl.kt` | Implementation using VaultLocationMapImpl |
| `thorgCore/.../vault/VaultProviderL1.kt` | Interface: adds getInitialVaults, getOrCreate |
| `thorgCore/.../vault/impl/VaultProviderL1Impl.kt` | Wraps L0, uses InitialVaultsReader |
| `thorgCore/.../vault/impl/InitialVaultsReader.kt` | Priority-based config source resolution |
| `thorgCore/.../vault/impl/VaultLocationMapImpl.kt` | Thread-safe in-memory vault storage |
| `thorgCore/.../vault/VaultGetter.kt` | Read interface: getVaults() |
| `thorgCore/.../vault/VaultLocationMap.kt` | Map interface: add/fetch vaults |
| `thorgCore/.../workspaceJsonConfig/WorkspaceConfigJson.kt` | Persistence: workspace_config.json |
| `thorgCore/.../data/impl/WorkspaceImpl.kt` | Holds immutable vault list |
| `thorgCore/.../kernel/impl/ThorgKernelImpl.kt` | Holds VaultProviderL1 |
| `thorgCore/.../kernel/lifecycle/init/ThorgKernelBuilder.kt` | Wires everything together |

### Dependencies Analysis

```
ThorgKernelImpl
    depends on -> VaultProviderL1

ThorgKernelBuilder
    creates -> VaultProviderL0Impl
    creates -> VaultProviderL1Impl(vaultProviderL0)
    calls -> vaultProviderL1.getInitialVaults()
    passes vaults to -> WorkspaceImpl

VaultProviderL1Impl
    depends on -> VaultProviderL0
    depends on -> InitialVaultsReader

InitialVaultsReader
    depends on -> VaultProviderL0
    depends on -> WorkspaceConfigJson (creates instances internally)
    depends on -> DendronMigrator

DendronYamlImpl
    depends on -> VaultProviderL0

WorkspaceImpl
    receives -> List<Vault> at construction (immutable)
```

### Thread Safety Consideration

`VaultLocationMapImpl` is thread-safe via Mutex. Any new design must maintain thread safety for concurrent vault operations.

## Approaches Comparison Table

| Approach | Key Abstractions | Pros | Cons | Complexity | Best For |
|----------|-----------------|------|------|------------|----------|
| **A: VaultRegistry + VaultConfigStore** | `VaultRegistry` (in-memory), `VaultConfigStore` (persistence), `VaultManager` (facade) | Clear SRP, auto-persist via VaultConfigStore, explicit add/remove API, testable layers | Requires Workspace refactor for dynamic vaults, more interfaces | Medium | Production use with full add/remove support |
| **B: Single VaultService with Internal Layers** | `VaultService` (unified interface with internal persistence) | Simpler API surface, fewer public interfaces | SRP may be compromised, harder to test persistence independently | Low-Medium | Rapid implementation, simpler mental model |
| **C: Event-Driven Vault Changes** | `VaultRegistry`, `VaultEventEmitter`, workspace subscribes | Loose coupling, Workspace auto-updates via events, consistent with existing EventSystem | More complex, event ordering concerns, harder to reason about | High | Systems needing reactive vault updates |

### Recommended: Approach A - VaultRegistry + VaultConfigStore

**Rationale**:
- Follows SRP strictly
- Each component has one clear responsibility
- Auto-persistence is straightforward (VaultConfigStore writes on every add/remove)
- Testing is clean - can test VaultRegistry without file I/O, VaultConfigStore independently
- Aligns with existing codebase patterns (separation of concerns)

## Recommended Architecture

### New Abstraction Names and Responsibilities

| Component | Responsibility | Replaces |
|-----------|---------------|----------|
| `VaultRegistry` | In-memory vault tracking (thread-safe), add/remove/query | VaultLocationMap, VaultProviderL0 |
| `VaultConfigStore` | Persistence layer for vault configuration | New (auto-persist requirement) |
| `VaultInitializer` | One-time initialization: reads config, populates registry | InitialVaultsReader |
| `VaultService` | Main facade: exposes add/remove with auto-persist | VaultProviderL1 |
| `VaultFactory` | Creates Vault instances from directories | Extracted from VaultProviderL0Impl |

### Interface Definitions (Pseudocode)

```kotlin
/**
 * Thread-safe in-memory registry of active vaults.
 * Does NOT handle persistence.
 */
interface VaultRegistry {
    suspend fun add(vault: Vault)
    suspend fun remove(vaultPath: String): Vault?
    suspend fun getByPath(directory: Directory): Vault?
    suspend fun getAll(): List<Vault>
}

/**
 * Persistence layer for vault configuration.
 * Reads from and writes to WorkspaceConfigJson.
 */
interface VaultConfigStore {
    suspend fun read(): VaultConfigSnapshot
    suspend fun write(config: VaultConfigSnapshot)
}

data class VaultConfigSnapshot(
    val vaultPaths: Set<String>  // relative paths from workspace root
)

/**
 * Creates Vault instances from directories.
 */
interface VaultFactory {
    fun create(directory: Directory): Vault
}

/**
 * One-time initialization: reads config source, populates registry.
 */
interface VaultInitializer {
    /**
     * Initializes vaults from the appropriate source:
     * 1. workspace_config.json (if exists)
     * 2. dendron.yml (migrate first)
     * 3. child directories fallback
     *
     * Populates VaultRegistry and ensures VaultConfigStore is in sync.
     */
    suspend fun initialize(): List<Vault>
}

/**
 * Main facade for vault operations with auto-persistence.
 */
interface VaultService : VaultGetter {
    /**
     * Adds a vault at the given directory.
     * - Creates vault object
     * - Registers in VaultRegistry
     * - Persists to VaultConfigStore
     * @throws VaultAlreadyExistsException if vault at path already exists
     */
    suspend fun addVault(directory: Directory): Vault

    /**
     * Removes a vault at the given path.
     * - Removes from VaultRegistry
     * - Persists removal to VaultConfigStore
     * @return The removed vault, or null if not found
     */
    suspend fun removeVault(vaultPath: String): Vault?

    /**
     * Gets existing vault or creates new one.
     * New vaults are auto-persisted.
     */
    suspend fun getOrCreate(directory: Directory): Vault

    // From VaultGetter
    override suspend fun getVaults(): List<Vault>
}
```

### Persistence Flow (Auto-Persist Requirement)

```
VaultService.addVault(directory)
    |
    +-> VaultFactory.create(directory) -> Vault
    |
    +-> VaultRegistry.add(vault)
    |
    +-> VaultConfigStore.read() -> current config
    |
    +-> VaultConfigStore.write(updated config)
    |
    +-> Return vault


VaultService.removeVault(path)
    |
    +-> VaultRegistry.remove(path) -> vault (or null)
    |
    +-> if removed:
    |     +-> VaultConfigStore.read() -> current config
    |     +-> VaultConfigStore.write(updated config)
    |
    +-> Return removed vault (or null)
```

### Workspace Dynamic Updates

The current `Workspace.vaults` is immutable. Two options:

**Option 1 (Recommended)**: Workspace delegates to VaultService

```kotlin
class WorkspaceImpl(
    private val vaultService: VaultService,
    // ... other deps
) : Workspace {
    override val vaults: List<Vault>
        get() = runBlocking { vaultService.getVaults() }

    // Or better: make vaults suspend
    override suspend fun getVaults(): List<Vault> = vaultService.getVaults()
}
```

**Option 2**: Keep immutable but require kernel restart for vault changes (less desirable)

### Wiring in ThorgKernelBuilder

```kotlin
// In ThorgKernelBuilder.build()

val vaultFactory = VaultFactoryImpl(outFactory)
val vaultRegistry = VaultRegistryImpl()
val vaultConfigStore = VaultConfigStoreImpl(workspaceConfigJson)

val vaultInitializer = VaultInitializerImpl(
    workspaceDir = directoryWorkspace,
    vaultFactory = vaultFactory,
    vaultRegistry = vaultRegistry,
    vaultConfigStore = vaultConfigStore,
    dendronMigrator = dendronMigrator,
    yamlMapper = yamlMapper,
    outFactory = outFactory,
)

val vaultService = VaultServiceImpl(
    vaultFactory = vaultFactory,
    vaultRegistry = vaultRegistry,
    vaultConfigStore = vaultConfigStore,
)

// Initialize vaults
val initialVaults = vaultInitializer.initialize()

// Create workspace with VaultService instead of static vault list
val workspace = WorkspaceImpl(
    vaultService = vaultService,
    // ... other deps
)
```

## Open Questions

1. **Workspace.vaults API Change**: Should `Workspace.vaults` become a suspend function, or use a delegate pattern? This affects downstream callers.

2. **Event Emission on Vault Change**: Should adding/removing vaults emit events via EventSystem? This would allow other components to react (e.g., file watcher needs to watch new vault directories).

3. **VaultConfig Future Fields**: The current VaultConfig is empty placeholder. When it gains fields, should VaultConfigStore track them per-vault?

4. **Fallback Vault Persistence**: When using child-directory fallback (no config file), should we immediately write workspace_config.json to persist the discovered vaults?

## Implementation Considerations

### Files to Create

| File | Purpose |
|------|---------|
| `VaultRegistry.kt` | Interface |
| `VaultRegistryImpl.kt` | Thread-safe implementation (copy from VaultLocationMapImpl) |
| `VaultConfigStore.kt` | Interface |
| `VaultConfigStoreImpl.kt` | Implementation wrapping WorkspaceConfigJson |
| `VaultFactory.kt` | Interface |
| `VaultFactoryImpl.kt` | Creates VaultImpl instances |
| `VaultService.kt` | Main facade interface |
| `VaultServiceImpl.kt` | Implementation with auto-persist |
| `VaultInitializer.kt` | Interface |
| `VaultInitializerImpl.kt` | Replaces InitialVaultsReader logic |

### Files to Modify

| File | Change |
|------|--------|
| `VaultProviderL0.kt` | DELETE (replaced by VaultRegistry + VaultFactory) |
| `VaultProviderL0Impl.kt` | DELETE |
| `VaultProviderL1.kt` | DELETE (replaced by VaultService) |
| `VaultProviderL1Impl.kt` | DELETE |
| `VaultLocationMap.kt` | DELETE (replaced by VaultRegistry) |
| `VaultLocationMapImpl.kt` | MIGRATE to VaultRegistryImpl |
| `InitialVaultsReader.kt` | MIGRATE to VaultInitializerImpl |
| `VaultGetter.kt` | KEEP (VaultService extends it) |
| `ThorgKernelBuilder.kt` | Update wiring |
| `ThorgKernelImpl.kt` | Change vaultProviderL1 to vaultService |
| `WorkspaceImpl.kt` | Change vaults from static list to VaultService delegation |
| `Workspace.kt` | Possibly change vaults property signature |
| `DendronYamlImpl.kt` | Change VaultProviderL0 to VaultFactory |
| Tests | Update for new interfaces |

### Potential Risks

1. **Workspace.vaults API change**: May break downstream code expecting `List<Vault>` property
2. **Thread safety**: Ensure VaultRegistry remains thread-safe after refactor
3. **Migration**: Existing workspaces with workspace_config.json should continue to work
4. **DendronYamlImpl**: Still uses VaultProviderL0 - needs update to use VaultFactory

### Migration Strategy

1. Create new interfaces and implementations alongside existing code
2. Update ThorgKernelBuilder to use new components
3. Verify all tests pass
4. Delete old components
5. Update documentation and CLAUDE.md if needed

## Sources

All sources are from the codebase at `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/`:

- `thorgCore/src/commonMain/kotlin/com/thorg/core/data/core/vault/VaultProviderL0.kt`
- `thorgCore/src/commonMain/kotlin/com/thorg/core/data/core/vault/impl/VaultProviderL0Impl.kt`
- `thorgCore/src/commonMain/kotlin/com/thorg/core/data/core/vault/VaultProviderL1.kt`
- `thorgCore/src/commonMain/kotlin/com/thorg/core/data/core/vault/impl/VaultProviderL1Impl.kt`
- `thorgCore/src/commonMain/kotlin/com/thorg/core/data/core/vault/impl/InitialVaultsReader.kt`
- `thorgCore/src/commonMain/kotlin/com/thorg/core/data/core/vault/impl/VaultLocationMapImpl.kt`
- `thorgCore/src/commonMain/kotlin/com/thorg/core/data/core/vault/VaultLocationMap.kt`
- `thorgCore/src/commonMain/kotlin/com/thorg/core/data/core/vault/VaultGetter.kt`
- `thorgCore/src/commonMain/kotlin/com/thorg/core/data/config/workspaceJsonConfig/WorkspaceConfigJson.kt`
- `thorgCore/src/commonMain/kotlin/com/thorg/core/data/config/workspaceJsonConfig/WorkspaceConfigData.kt`
- `thorgCore/src/commonMain/kotlin/com/thorg/core/data/Workspace.kt`
- `thorgCore/src/commonMain/kotlin/com/thorg/core/data/impl/WorkspaceImpl.kt`
- `thorgCore/src/commonMain/kotlin/com/thorg/core/kernel/impl/ThorgKernelImpl.kt`
- `thorgCore/src/commonMain/kotlin/com/thorg/core/kernel/lifecycle/init/ThorgKernelBuilder.kt`
- `thorgCore/src/commonMain/kotlin/com/thorg/core/data/core/Vault.kt`
- `thorgCore/src/commonMain/kotlin/com/thorg/core/data/core/vault/impl/VaultImpl.kt`
- `thorgCore/src/commonMain/kotlin/com/thorg/core/data/dendron/impl/DendronYamlImpl.kt`
- `thorgCore/src/jvmTest/kotlin/com/thorg/core/data/core/vault/impl/InitialVaultsReaderTest.kt`
