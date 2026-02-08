# Remove DendronMigrator - Summary

## What was done

Removed client-side `DendronMigrator` code from the TypeScript codebase. Migration logic has been moved to the server side (Kotlin), so the client no longer performs migration - it simply detects workspaces and lets the server handle migration.

## Files Modified

### Deleted
- `/usr/local/workplace/thorg-root/source/app/thorg-vscode/thorg-core-ts/src/core/startup/WorkspaceFinder/DendronMigrator/` (entire directory)
  - `DendronMigrator.ts` - Interface and implementation
  - `DendronMigrator.test.ts` - Unit tests
  - `index.ts` - Barrel exports

### Updated
| File | Changes |
|------|---------|
| `thorg-core-ts/.../WorkspaceFinder/WorkspaceFinder.ts` | Removed DendronMigrator dependency, removed `_migrateWorkspace` method, updated log message to `found_legacy_dendron_workspace` |
| `thorg-core-ts/.../WorkspaceFinder/index.ts` | Removed DendronMigrator export |
| `src/vscode/startup/WorkspaceFinderVSC.ts` | Removed DendronMigratorImpl import and instantiation |
| `thorg-core-ts/.../WorkspaceFinder/WorkspaceFinder.integtest.ts` | Removed migration-related imports, removed 2 migration tests, updated 1 test expectation |

## Key Behavior Change

**Before**: `WorkspaceFinder` detected `dendron.yml` -> performed migration -> returned workspace path

**After**: `WorkspaceFinder` detects `dendron.yml` -> returns workspace path (server handles migration)

## Tests Removed
1. "should migrate dendron.yml to workspace_config.json when only dendron.yml exists"
2. "should create .thorg/data directory during migration"

## Tests Updated
- "should pick the most inclusive (highest) common ancestor..." - Updated expectation to reflect new behavior where nested workspaces are found as distinct workspaces (no longer unified post-migration)

## Notes
- Tests have NOT been run yet (per task instructions)
- Code changes are complete and ready for test verification
