# Plan Review - Public Context

## Review Summary
Plan **APPROVED WITH MINOR REVISIONS**

## Key Findings

### Technical Correctness
- Architecture is sound and follows existing patterns
- DI approach matches codebase conventions
- Wire-up location identified: `ThorgKernelBuilder.kt` line ~148

### Two Items to Address Before Implementation

1. **Error Handling Decision**: When workspace_config.json exists but is malformed, should we:
   - (a) Fail fast with clear error (recommended - simpler)
   - (b) Add recovery instructions in error message

2. **Code Cleanup**: The `fromDendronYaml()` method in `InitialVaultsReader` becomes unused after this change. Plan should explicitly state it will be removed.

### Existing Infrastructure Verified
- `DendronMigrator` interface and `DendronMigratorImpl` exist and are well-tested
- `WorkspaceConfigJson` handles read/write with proper validation
- `DirectoryWorkspace.thorg.dataDir` provides the correct path
- `dendronVaultConfigReader(yamlFile: YamlFile)` factory exists

### Test Pattern to Follow
Tests should follow `DendronMigratorImplTest` pattern:
```kotlin
private suspend fun createTempWorkspaceDirectory(): DirectoryWorkspace {
  val baseDir = tmpNewDirInKotlinOutDir("TestClassName")
  return DirectoryWorkspace.standard(baseDir)
}
```

## Files to Modify
1. `InitialVaultsReader.kt` - Add priority logic, remove unused method
2. `VaultProviderL1Impl.kt` - Add DendronMigrator dependency
3. `ThorgKernelBuilder.kt` - Wire up DendronMigrator

## New Files
1. `InitialVaultsReaderTest.kt` - Unit tests for priority logic
