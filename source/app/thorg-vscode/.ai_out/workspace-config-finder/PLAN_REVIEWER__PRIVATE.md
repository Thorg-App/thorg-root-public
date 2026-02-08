# Plan Reviewer - Private Context

## Review Process Notes

### Files Examined
1. `WorkspaceFinder.ts` - Current implementation, searches only for `dendron.yml`
2. `DendronMigrator.ts` - Interface and implementation, `MigrateParams` has two fields
3. `DirectoryWorkspace.ts` - Has `thorgDir` getter
4. `DirectoryThorgDirInWorkspace.ts` - Has `dataDir` getter
5. `Directory.ts` - Has `mkdirs()` method (idempotent, recursive)
6. `WorkspaceConfigJson.ts` - Uses `JsonFile.writeJson()`, doesn't create parent dirs
7. `WorkspaceFinder.integtest.ts` - Good pattern for test structure
8. `DendronMigrator.test.ts` - Existing tests don't cover directory creation

### Key Observations

1. **MigrateParams is Clean**: Currently only needs `dendronYamlFile` and `workspaceConfigJson`. Adding `workspaceDirectory` would:
   - Require updating all construction sites
   - Add unnecessary coupling
   - Violate SRP

2. **Directory.mkdirs() is Idempotent**: Safe to call even if directory exists. Good for race conditions.

3. **JsonFile Does NOT Create Directories**: `writeJson` will fail if parent directory doesn't exist. This is by design - caller should ensure directory exists.

4. **Test Structure**: Integration tests use `beforeEach`/`afterEach` with temp directories. The `setupTestEnvironment` helper could be extended.

### Potential Edge Cases Considered

1. **workspace_config.json exists but malformed**: Should fail-fast, not fall back to dendron.yml (this is correct behavior)
2. **Permission errors on mkdirs**: Should propagate error (correct)
3. **Concurrent migrations**: Both processes might try to migrate - idempotent, acceptable
4. **Neither file exists**: Return not found (correct)

### Why I Flagged Directory Creation as Critical

The plan stated:
> "Per SRP, `DendronMigrator` should handle:
> - Reading from `dendron.yml`
> - Creating `.thorg/data/` directory (if needed)
> - Writing to `workspace_config.json`"

This misinterprets SRP. DendronMigrator's responsibility is **data migration** (transforming vault config from one format to another). Directory creation is **infrastructure setup**. These are different responsibilities.

The orchestrator (`WorkspaceFinder`) knows:
1. That we're in a legacy workspace
2. That we need to set up the new directory structure
3. That we need to migrate

It should handle all three concerns at the appropriate level.

### Notes for Implementer

- `FileFinder.findFileUpHierarchy()` returns `FileFinderResult | null`
- Need to verify exact shape of `FileFinderResult` (has `ancestorDirectory` and `foundFilePath`)
- Consider adding a test that verifies migration does NOT happen when workspace_config.json already exists
