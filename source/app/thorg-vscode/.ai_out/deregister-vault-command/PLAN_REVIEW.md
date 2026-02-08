# Plan Review: deregister-vault-command

## Executive Summary

The implementation plan is well-structured and follows existing codebase patterns correctly. The `DeregisterVaultHandler` approach mirrors `CreateNewNoteHandler` appropriately, and the `VaultCommandFactory` follows the established factory pattern. However, there are a few concerns around simplification opportunities (VaultCommandFactory may be premature abstraction) and a minor inconsistency in notification layer usage.

## Critical Issues (BLOCKERS)

None - the plan is technically sound.

## Major Concerns

### 1. VaultCommandFactory May Be Premature Abstraction

**Concern**: The plan creates `VaultCommandFactory` for a single command (`thorg.vault.deregister`), following `QuickSearchCommandFactory` pattern. However, `QuickSearchCommandFactory` manages 4+ complex commands with substantial shared state (`searchProvider`).

**Why This Matters (PARETO)**: Adding a new factory class for one command adds cognitive overhead. The justification "enables future vault-related commands" is speculative.

**Suggestion**: Consider two simpler alternatives:
1. **Simplest (80% solution)**: Wire `DeregisterVaultHandler` directly in `ServerDependentCommandFactory`, similar to how `getDeveloperCommands()` returns `RunDevSubCommand` directly.
2. **Middle ground**: Keep `VaultCommandFactory` if there is concrete evidence another vault command is coming soon.

**Impact if ignored**: Minor - not a blocker, but adds unnecessary abstraction for a single command.

### 2. Notification Layer Inconsistency

**Concern**: Plan uses `UserNotifierL1` (from `thorg-core-ts`) while `CreateNewNoteHandler` uses `UserNotifierL0` (from `thorg-core-shared-ts`).

**Evidence**:
- `CreateNewNoteHandler` (line 32): `private readonly userNotifierL0: UserNotifierL0`
- `CreateNewNoteHandler` (line 54): `this.userNotifierL0.showWarningMessageRaw('No vaults available...')`

**Why This Matters**: The handler is in `src/vscode/` (VSCode layer), but `UserNotifierL1` is in `thorg-core-ts`. The plan adds methods to `UserMessageFactory`/`UserNotifierL1` which are in `thorg-core-ts`, but the handler doesn't need the message factory abstraction if it just calls one method.

**Suggestion**: Either:
1. Use `UserNotifierL0.showInfoMessageRaw()` directly (simpler, matches `CreateNewNoteHandler`)
2. OR if the `UserMessageFactory` abstraction is desired for documentation links later, the current approach is acceptable.

## Simplification Opportunities (PARETO)

### 1. VaultCommandFactory Deferral

**Current**: Create `VaultCommandFactory` class with constructor, field, and `getVaultCommands()` method.

**Simpler Alternative**: Add directly to `ServerDependentCommandFactory`:

```typescript
// In ServerDependentCommandFactory constructor:
this.deregisterVaultHandler = new DeregisterVaultHandler(...);

// In getThorgServerDependentCommands():
private getVaultCommands(): NamedCommand[] {
  return [
    new NamedCommandImpl('thorg.vault.deregister',
      async () => this.deregisterVaultHandler.handleDeregisterVault()),
  ];
}

// Return array:
return [
  this.quickSearchCommandFactory.getQuickSearchCommands(),
  this.sandboxCommandFactory.getSandboxCommands(),
  this.getVaultCommands(),  // Direct method instead of factory
  ...
].flat();
```

**Value**: Eliminates 1 new file, ~30 lines of code, barrel export changes. Can refactor to factory later if more vault commands emerge.

### 2. Direct Notification Instead of UserMessageFactory

**Current**: Add 3 methods to `UserMessageFactory`, 3 methods to `UserNotifierL1`.

**Simpler Alternative**: Use `UserNotifierL0` directly like `CreateNewNoteHandler`:

```typescript
// In handler:
this.userNotifierL0.showInfoMessageRaw('No vaults are currently registered.');
this.userNotifierL0.showInfoMessageRaw('Vault de-registration cancelled.');
this.userNotifierL0.showInfoMessageRaw(`Vault "${vaultName}" has been de-registered.`);
```

**Value**: No changes to `thorg-core-ts` library. Handler stays self-contained. Matches existing `CreateNewNoteHandler` pattern.

**Trade-off**: Loses centralized message management. If doc note links are needed later, would need to revisit.

## Minor Suggestions

### 1. Handler Location

**Current Plan**: `src/vscode/commands/vault/DeregisterVaultHandler.ts`

**Observation**: `CreateNewNoteHandler` is at `src/vscode/search/createNote/CreateNewNoteHandler.ts` - not in `commands/`.

**Suggestion**: Consider either location, but be consistent. If placing in `commands/vault/`, document why vault commands live there but note creation lives in `search/`.

### 2. Single Vault Auto-Selection

**Current Plan**: Always shows picker, even with single vault.

**CreateNewNoteHandler Pattern** (lines 57-69): Skips picker if only one vault.

**Suggestion**: Consider adding same optimization:
```typescript
if (vaults.length === 1) {
  // Still confirm, but skip picker
  selectedVault = vaults[0];
} else {
  selectedVault = await this.showVaultPicker(vaults);
  if (!selectedVault) return;
}
```

This is minor UX polish - not blocking.

### 3. Test File Naming

**Plan**: `DeregisterVaultHandler.test.ts`

**Pattern**: Vitest tests in `src/vscode/` use `.test.ts` extension. Verified this is correct per `CLAUDE.md` testing section. Good.

### 4. Error Handling

The plan does not explicitly address error handling for:
- `client.getVaultListForDeregistration()` failures
- `client.deregisterVault()` failures

**Suggestion**: Rely on existing error propagation (likely handled at higher level), but worth confirming the error flow.

## Strengths

1. **Correctly identifies existing patterns**: `CreateNewNoteHandler`, `AsgardQuickConfirmation`, factory pattern - all correctly referenced.

2. **Server API usage is correct**: `getVaultListForDeregistration()` and `deregisterVault()` methods exist and are correctly understood.

3. **UX decisions are sound**: No message on picker dismissal (standard), explicit message on confirmation decline (helpful).

4. **Try/finally for picker disposal**: Correct resource management pattern copied from `CreateNewNoteHandler`.

5. **Test coverage plan is comprehensive**: All edge cases identified (no vaults, cancel selection, decline confirmation, confirm).

6. **Dependencies and sequencing are clear**: Step ordering and parallelization opportunities correctly identified.

7. **Command registration follows existing pattern**: `NamedCommandImpl` usage, `CommandTitleGenerator` update.

## Verdict

- [ ] APPROVED
- [x] APPROVED WITH MINOR REVISIONS
- [ ] NEEDS REVISION
- [ ] REJECTED

**Rationale**: The plan is technically sound and follows existing patterns. The main revision opportunity is simplification - specifically, deferring `VaultCommandFactory` creation until a second vault command is needed. The notification layer choice (`UserNotifierL1` vs `UserNotifierL0`) should be explicitly decided based on whether doc note links are anticipated.

### Recommended Revisions (Non-Blocking)

1. **Decide on factory approach**: Either:
   - Keep `VaultCommandFactory` if second vault command is planned
   - OR simplify to direct wiring in `ServerDependentCommandFactory`

2. **Decide on notification approach**: Either:
   - Keep `UserMessageFactory`/`UserNotifierL1` if doc notes/centralized messages are desired
   - OR use `UserNotifierL0.showInfoMessageRaw()` directly to match `CreateNewNoteHandler`

Both approaches work - the important thing is to make an explicit choice.
