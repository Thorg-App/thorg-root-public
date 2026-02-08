# Vault Configuration Source Priority - Public Context

## Summary
This plan implements priority-based vault configuration loading in `InitialVaultsReader`:

1. First checks for `workspace_config.json` in `.thorg/data/`
2. If not found but `dendron.yml` exists, triggers automatic migration
3. Falls back to reading child directories

## Key Design Decisions

### Dependency Injection
- `DendronMigrator` is injected into `InitialVaultsReader` for testability
- Follows existing constructor injection patterns

### Single Responsibility
- `InitialVaultsReader` orchestrates the priority logic
- `DendronMigrator` handles the migration
- `WorkspaceConfigJson` handles JSON read/write

### Minimal Changes
- Extends existing classes rather than replacing them
- Reuses existing `DendronMigrator` and `WorkspaceConfigJson`
- No new modules or major architectural changes

## Files Changed
1. `InitialVaultsReader.kt` - Main logic changes
2. `VaultProviderL1Impl.kt` - Constructor update
3. Wire-up code (TBD during implementation)

## New Files
1. `InitialVaultsReaderTest.kt` - Unit tests
