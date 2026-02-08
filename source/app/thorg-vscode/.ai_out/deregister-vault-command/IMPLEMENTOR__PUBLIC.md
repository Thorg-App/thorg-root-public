# IMPLEMENTOR Public - Deregister Vault Command

## Summary

Implemented the `thorg.vault.deregister` command that allows users to de-register a vault from their workspace.

## Files Created

| File | Description |
|------|-------------|
| `src/vscode/commands/vault/DeregisterVaultHandler.ts` | Main handler for vault de-registration flow |
| `src/vscode/commands/vault/DeregisterVaultHandler.test.ts` | Unit tests (19 test cases) |
| `src/vscode/commands/vault/index.ts` | Barrel export for vault module |

## Files Modified

| File | Change |
|------|--------|
| `src/vscode/commands/index.ts` | Added export for vault module |
| `src/vscode/startup/commandFactory/ServerDependentCommandFactory.ts` | Integrated DeregisterVaultHandler directly (no VaultCommandFactory per simplification) |
| `src/scripts/CommandTitleGenerator.ts` | Added vault command title mapping |

## Key Decisions

### 1. Direct Wiring (No VaultCommandFactory)
Per TOP_LEVEL_AGENT simplification, the handler is wired directly in `ServerDependentCommandFactory` instead of creating a separate `VaultCommandFactory`. This can be refactored later if more vault commands emerge.

### 2. UserNotifierL0 Direct Usage
Used `UserNotifierL0.showInfoMessageRaw()` directly for all user messages, following the `CreateNewNoteHandler` pattern. No changes to `thorg-core-ts` were needed.

### 3. Single Vault Auto-Selection
When only one vault is registered, the handler auto-selects it and skips the picker (but still shows the confirmation dialog). This matches the UX pattern in `CreateNewNoteHandler`.

## User Flow

1. User invokes command "Thorg/Vault: De-register Vault from Workspace"
2. Handler fetches vaults via `client.getVaultListForDeregistration()`
3. Depending on vault count:
   - **0 vaults**: Shows info message "No vaults are currently registered. Nothing to de-register."
   - **1 vault**: Auto-selects and shows confirmation dialog
   - **Multiple vaults**: Shows picker, then confirmation dialog
4. If user cancels picker: Silent return (standard UX)
5. If user declines confirmation: Shows "Vault de-registration cancelled."
6. If user confirms: Calls `client.deregisterVault()` and shows success message

## Testing

All 19 unit tests pass, covering:
- No vaults case
- Single vault auto-selection
- Multiple vaults with picker
- User cancellation at picker
- User declining confirmation
- Successful de-registration
- Picker disposal
- Server order preservation in picker choices

## Verification

```bash
npm run compile  # Passed
npm run test     # All 221 tests + 7 integration tests passed
```

Note: vscode-test SIGSEGV is expected in non-graphical environment (missing X server).
