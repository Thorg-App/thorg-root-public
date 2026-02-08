# Implementation Planner Public Context

## Feature: deregister-vault-command

## Summary

A new VSCode command `thorg.vault.deregister` that allows users to de-register a vault from their workspace through a guided flow: vault selection (quick pick) followed by confirmation dialog.

## Key Decisions Made

1. **Handler Pattern**: Following `CreateNewNoteHandler` as the design pattern - a dedicated handler class that orchestrates the multi-step flow.

2. **Factory Pattern**: Creating `VaultCommandFactory` (parallel to `QuickSearchCommandFactory`) to group vault-related commands, enabling future extensibility.

3. **Command Location**: New vault commands live under `src/vscode/commands/vault/`.

4. **Message Methods**: Adding 3 methods to `UserMessageFactory`/`UserNotifierL1`:
   - `noVaultsRegisteredForDeregistration()` - when vault list is empty
   - `vaultDeregistrationCancelled()` - when user declines confirmation
   - `vaultDeregisteredSuccessfully(vaultName)` - on successful de-registration

5. **UX Decision**: When user cancels vault selection (dismisses picker), no message is shown - this is standard UX. Only explicit decline at confirmation step shows a message.

## Existing APIs Used

- `ThorgServerClient.getVaultListForDeregistration()` - returns vaults ordered by de-registration likelihood
- `ThorgServerClient.deregisterVault(request)` - performs de-registration
- `AsgardQuickPickFactoryVSC` - for vault selection
- `AsgardQuickConfirmationFactoryVSC` - for yes/no confirmation
- `UserNotifierL1` - for user messages

## Key Files Referenced

| Pattern Source | Purpose |
|---------------|---------|
| `CreateNewNoteHandler.ts` | Handler structure, picker usage |
| `CreateNewNoteHandler.test.ts` | Test structure and mocking patterns |
| `VaultCommandFactory` (new) | Command factory pattern from `QuickSearchCommandFactory` |
| `AsgardQuickConfirmationFactoryVSC.ts` | Confirmation dialog usage |

## Implementation Order

1. UserMessageFactory/UserNotifierL1 methods
2. DeregisterVaultHandler + tests
3. VaultCommandFactory
4. ServerDependentCommandFactory integration
5. CommandTitleGenerator update

## Command ID

`thorg.vault.deregister`

## Command Title

`Thorg/Vault: De-register Vault from Workspace`
