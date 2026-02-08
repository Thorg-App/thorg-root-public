# Implementation Plan: Workspace Config Finder

## Executive Summary

This plan describes how to modify `WorkspaceFinder` to prioritize `workspace_config.json` over `dendron.yml` for workspace identification, with automatic migration support for legacy Dendron workspaces.

## Current State Analysis

### WorkspaceFinder (Current Behavior)
```
Input: List of start paths
     |
     v
Search up hierarchy for: dendron.yml
     |
     v
Output: WorkspaceFoundResult | WorkspaceNotFoundResult
```

### Required Behavior
```
Input: List of start paths
     |
     v
Search up hierarchy for: .thorg/data/workspace_config.json
     |
     +-- FOUND --> Return workspace
     |
     +-- NOT FOUND
             |
             v
         Search for: dendron.yml
             |
             +-- FOUND --> Migrate (via DendronMigrator) --> Return workspace
             |
             +-- NOT FOUND --> Return not found
```

## Design Decisions

### 1. KISS: Minimal Changes to WorkspaceFinder

The simplest approach is to modify `WorkspaceFinder._findSingleWorkspaceInternal()` to:
1. First search for `workspace_config.json`
2. If not found, search for `dendron.yml` and trigger migration

This keeps the change localized and maintains existing behavior for multiple workspace resolution.

### 2. SRP: DendronMigrator Responsibility for Directory Creation

Per SRP, `DendronMigrator` should handle:
- Reading from `dendron.yml`
- Creating `.thorg/data/` directory (if needed)
- Writing to `workspace_config.json`

This ensures migration is self-contained.

### 3. DRY: Reuse FileFinder Pattern

Both searches use the same `FileFinder.findFileUpHierarchy()` pattern, just with different relative path patterns.

## Implementation Plan

### Step 1: Modify DendronMigrator to Create Directories

**File:** `thorg-core-ts/src/core/startup/WorkspaceFinder/DendronMigrator/DendronMigrator.ts`

**Changes:**
1. Extend `MigrateParams` interface to include workspace directory
2. In `migrate()`, create `.thorg/data/` directory before writing

```typescript
export interface MigrateParams {
  readonly workspaceDirectory: DirectoryWorkspace; // NEW: Needed to create directories
  readonly dendronYamlFile: DendronYamlFile;
  readonly workspaceConfigJson: WorkspaceConfigJson;
}

// In DendronMigratorImpl.migrate():
async migrate(params: MigrateParams): Promise<void> {
  const { workspaceDirectory, dendronYamlFile, workspaceConfigJson } = params;

  this.out.infoNoWaiting('starting_dendron_migration');

  // Ensure .thorg/data directory exists
  await workspaceDirectory.thorgDir.dataDir.mkdirs();

  // ... rest of existing migration logic ...
}
```

### Step 2: Modify WorkspaceFinder to Support Both Config Types

**File:** `thorg-core-ts/src/core/startup/WorkspaceFinder/WorkspaceFinder.ts`

**Changes:**

1. Add new dependency: `DendronMigrator`
2. Add new pattern constant for `workspace_config.json`
3. Modify `_findSingleWorkspaceInternal()` to implement the two-phase search

```typescript
export class WorkspaceFinder {
  private out: Out;
  private readonly workspaceConfigJsonPattern: RelativeFilePath;
  private readonly dendronYmlPattern: RelativeFilePath;

  constructor(
    outFactory: OutFactory,
    private readonly fileFinder: FileFinder,
    private readonly dendronMigrator: DendronMigrator  // NEW
  ) {
    this.out = outFactory.getOutForClass('WorkspaceFinder');
    this.workspaceConfigJsonPattern = new RelativeFilePath('.thorg/data/workspace_config.json');
    this.dendronYmlPattern = new RelativeFilePath('dendron.yml');
  }

  // ... existing findWorkspace() unchanged ...

  private async _findSingleWorkspaceInternal(startPath: string): Promise<string | null> {
    // ... existing validation logic for startPath ...

    // Phase 1: Look for workspace_config.json (modern Thorg workspace)
    const configResult = await this.fileFinder.findFileUpHierarchy(
      searchStartDir,
      this.workspaceConfigJsonPattern
    );

    if (configResult !== null) {
      this.out.debugNoWaiting('Found workspace via workspace_config.json');
      return configResult.ancestorDirectory.path;
    }

    // Phase 2: Look for dendron.yml (legacy workspace, needs migration)
    const dendronResult = await this.fileFinder.findFileUpHierarchy(
      searchStartDir,
      this.dendronYmlPattern
    );

    if (dendronResult !== null) {
      this.out.infoNoWaiting('Found legacy dendron workspace, migrating...');
      await this._migrateWorkspace(dendronResult);
      return dendronResult.ancestorDirectory.path;
    }

    return null;
  }

  private async _migrateWorkspace(dendronResult: FileFinderResult): Promise<void> {
    const workspaceDir = new DirectoryWorkspace(dendronResult.ancestorDirectory);
    const dendronYamlFile = new DendronYamlFile(dendronResult.foundFilePath);
    const workspaceConfigJson = new WorkspaceConfigJson(
      workspaceDir.thorgDir.dataDir.resolve('workspace_config.json')
    );

    await this.dendronMigrator.migrate({
      workspaceDirectory: workspaceDir,
      dendronYamlFile,
      workspaceConfigJson,
    });
  }
}
```

### Step 3: Update WorkspaceFinder Construction Sites

Search for all places where `WorkspaceFinder` is instantiated and add the new `dendronMigrator` dependency.

**Files to update (search for `new WorkspaceFinder`):**
- Integration test files
- Factory/wiring code

### Step 4: Update Tests

**A. Update DendronMigrator Tests**
- Test that `migrate()` creates `.thorg/data/` directory
- Test that `migrate()` works when directory already exists

**B. Update WorkspaceFinder Integration Tests**
- Test: `workspace_config.json` found -> use that workspace
- Test: Only `dendron.yml` found -> migrate and use workspace
- Test: Neither found -> return not found
- Test: Both found (edge case) -> prefer `workspace_config.json`

### Step 5: Add New Unit Tests for Migration Path

```typescript
describe('WorkspaceFinder', () => {
  describe('_findSingleWorkspaceInternal', () => {
    it('should find workspace via workspace_config.json', async () => {
      // GIVEN workspace with .thorg/data/workspace_config.json
      // WHEN findWorkspace called
      // THEN should return workspace path without migration
    });

    it('should migrate when only dendron.yml exists', async () => {
      // GIVEN workspace with dendron.yml but no workspace_config.json
      // WHEN findWorkspace called
      // THEN should migrate and return workspace path
      // AND .thorg/data/workspace_config.json should exist
    });

    it('should prefer workspace_config.json over dendron.yml', async () => {
      // GIVEN workspace with both files
      // WHEN findWorkspace called
      // THEN should NOT call migrator
    });
  });
});
```

## Error Handling Considerations

1. **Migration Failure**: If migration fails, let the error propagate. If migration fails, it's a real error that needs user attention.

2. **Concurrent Access**: If multiple processes are starting simultaneously:
   - Both might detect `dendron.yml` and try to migrate
   - `mkdirs()` is idempotent (safe)
   - `writeJson()` last-writer-wins (acceptable for identical content)

   **Recommendation**: Accept this race condition since migration is idempotent.

## Testing Strategy

| Test Type | Scope | Files |
|-----------|-------|-------|
| Unit | DendronMigrator directory creation | `DendronMigrator.test.ts` |
| Integration | WorkspaceFinder with migration | `WorkspaceFinder.integtest.ts` |
| Integration | Full startup flow | Existing integration tests |

## Risks and Mitigations

| Risk | Mitigation |
|------|------------|
| Breaking existing workspaces | Integration tests cover both modern and legacy paths |
| Directory permission issues | `mkdirs()` will throw, error propagates to user |
| Migration runs repeatedly | Only runs when `workspace_config.json` is missing |

## Checklist for Implementation

- [ ] Update `MigrateParams` interface in `DendronMigrator.ts`
- [ ] Add directory creation to `DendronMigratorImpl.migrate()`
- [ ] Add `DendronMigrator` dependency to `WorkspaceFinder`
- [ ] Add `workspaceConfigJsonPattern` constant
- [ ] Modify `_findSingleWorkspaceInternal()` for two-phase search
- [ ] Add `_migrateWorkspace()` private method
- [ ] Update all `WorkspaceFinder` construction sites
- [ ] Add/update unit tests for `DendronMigrator`
- [ ] Add/update integration tests for `WorkspaceFinder`
- [ ] Run `./compile.sh` to verify
- [ ] Run `npm run test` to verify all tests pass

## Critical Files for Implementation

1. **`thorg-core-ts/src/core/startup/WorkspaceFinder/WorkspaceFinder.ts`** - Primary file to modify
2. **`thorg-core-ts/src/core/startup/WorkspaceFinder/DendronMigrator/DendronMigrator.ts`** - Extend MigrateParams, add directory creation
3. **`thorg-core-ts/src/core/startup/WorkspaceFinder/WorkspaceFinder.integtest.ts`** - Pattern for tests, needs updates
4. **`thorg-core-ts/src/core/file/directory/specific/DirectoryWorkspace.ts`** - Reference for directory structure
5. **`thorg-core-ts/src/core/config/WorkspaceConfigJson/WorkspaceConfigJson.ts`** - Reference for instantiation pattern

## Review Feedback Resolution

### Feedback 1: Directory Creation Should NOT Be in DendronMigrator
- **Reviewer's Point**: Directory creation in `DendronMigrator` violates SRP. The reviewer argues that directory creation is "infrastructure/filesystem setup, not migration logic" and suggests moving it to `WorkspaceFinder._migrateWorkspace()`.
- **Decision**: REJECTED
- **Rationale**:
  1. **User Explicit Requirement**: The user explicitly stated: "Make sure that the dendron migrator is responsible for directory creation component." User requirements take precedence.
  2. **SRP Interpretation**: Migration logically includes ensuring the target exists. Creating the directory where the config file will be written IS part of the migration task.
  3. **PARETO/KISS**: A self-contained migrator that "just works" is simpler for callers.
  4. **Idempotency**: `mkdirs()` is idempotent, so there's no harm if directory already exists.

### Feedback 2: Use Structured Logging with Val Types
- **Decision**: ACCEPTED
- **Rationale**: Valid suggestion for codebase consistency.

### Feedback 3: Verify FileFinderResult Interface Shape
- **Decision**: ACCEPTED
- **Rationale**: Good hygiene - will verify during implementation.

## Status
**READY FOR IMPLEMENTATION**
