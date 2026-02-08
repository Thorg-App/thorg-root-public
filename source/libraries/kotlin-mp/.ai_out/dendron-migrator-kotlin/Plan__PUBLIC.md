# Plan: Dendron Migrator - Public Summary (Revised)

## Decision: New Focused Interface Approach with Shared Utilities

Create a **separate, focused interface** `DendronVaultConfigReader` for reading vault configuration entries from `dendron.yml`, with shared parsing utilities to avoid DRY violation.

## Key Changes from Initial Plan

1. **DRY**: Extract shared vault parsing logic to `DendronVaultParsingUtil`
2. **Directory Creation**: `MigrateParams` includes `DirectoryWorkspace` for creating `.thorg/data`
3. **Simplified Data**: `DendronVaultEntry` only contains `fsPath` (removed unused `name`)
4. **Custom Exception**: `DendronYamlParseException` for parsing errors
5. **Testing**: Dual strategy with inline YAML unit tests + GitDrivenTester integration tests

## Key Components

1. `DendronVaultParsingUtil` - Shared utility for vault parsing (used by both DendronYamlImpl and new reader)
2. `DendronVaultEntry` - Data class with `fsPath` only
3. `DendronVaultConfigReader` - Interface + impl for reading vault entries from YAML
4. `DendronMigrator` - Interface + impl for migration logic
5. `MigrateParams` - Parameters including `DirectoryWorkspace`, reader, and config writer
6. `DendronYamlParseException` - Custom exception for parsing errors

## File Locations

- `thorgCore/.../dendron/impl/DendronYamlConstants.kt` - Add `DendronVaultParsingUtil`
- `thorgCore/.../workspaceJsonConfig/dendronMigrator/` - New migrator code

## Test Strategy

- Unit tests with inline YAML strings (fast, self-documenting)
- Integration tests with GitDrivenTester (real-world validation)

## Reviewer Feedback Addressed

| Feedback | Status |
|----------|--------|
| DRY violation | INCORPORATED - shared utility |
| Missing directory creation | INCORPORATED - DirectoryWorkspace |
| Unused name field | INCORPORATED - removed |
| Test strategy | INCORPORATED - dual approach |
| MigrateParams design | KEPT with DirectoryWorkspace added |
