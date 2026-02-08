# TOP_LEVEL_AGENT Decisions

## Simplification Decisions (following PARETO)

### 1. VaultCommandFactory → Direct Wiring
**Decision**: SKIP VaultCommandFactory, wire `DeregisterVaultHandler` directly in `ServerDependentCommandFactory`

**Rationale**: Single command doesn't justify factory abstraction. Can refactor to factory later if more vault commands emerge.

### 2. UserNotifierL1 → UserNotifierL0 Direct
**Decision**: Use `UserNotifierL0.showInfoMessageRaw()` directly instead of UserMessageFactory/UserNotifierL1

**Rationale**: Matches `CreateNewNoteHandler` pattern. Keeps handler self-contained. No changes needed to `thorg-core-ts`.

### 3. Single Vault Auto-Selection
**Decision**: INCLUDE auto-selection when only one vault exists (still show confirmation)

**Rationale**: Matches `CreateNewNoteHandler` UX pattern. Reduces unnecessary picker interaction.

## Revised Implementation Scope

### Files to Create
- `src/vscode/commands/vault/DeregisterVaultHandler.ts` - Main handler
- `src/vscode/commands/vault/DeregisterVaultHandler.test.ts` - Unit tests
- `src/vscode/commands/vault/index.ts` - Barrel export

### Files to Modify
- `src/vscode/commands/index.ts` - Export vault module
- `src/vscode/startup/commandFactory/ServerDependentCommandFactory.ts` - Integrate handler directly
- `src/scripts/CommandTitleGenerator.ts` - Add command title mapping

### Files NOT Created (per simplification)
- ~~`src/vscode/startup/commandFactory/serverDependent/VaultCommandFactory.ts`~~ - Not needed
- ~~`thorg-core-ts/src/core/userIO/UserMessageFactory.ts` changes~~ - Not needed
- ~~`thorg-core-ts/src/core/userIO/UserNotifierL1.ts` changes~~ - Not needed

## Expected Step Count: 6 (down from 9)
