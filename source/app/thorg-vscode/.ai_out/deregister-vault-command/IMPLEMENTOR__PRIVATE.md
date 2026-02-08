# IMPLEMENTOR Private - Deregister Vault Command

## Implementation State: COMPLETE

All planned items have been implemented and tested.

## Commit

Commit hash: `6939fd928` on branch `deregister-user-flow`

## Implementation Checklist

- [x] DeregisterVaultHandler.ts created
- [x] vault/index.ts barrel export created
- [x] commands/index.ts updated
- [x] ServerDependentCommandFactory integrated
- [x] CommandTitleGenerator updated
- [x] Unit tests created (19 tests)
- [x] Compile passes
- [x] All tests pass

## Implementation Notes

### AsgardQuickPickFactory/AsgardQuickConfirmationFactory

Created instances directly in `ServerDependentCommandFactory` constructor:
```typescript
const asgardQuickPickFactory: AsgardQuickPickFactory = new AsgardQuickPickFactoryVSC();
const asgardQuickConfirmationFactory: AsgardQuickConfirmationFactory =
  new AsgardQuickConfirmationFactoryVSC(asgardQuickPickFactory);
```

### Imports Added to ServerDependentCommandFactory

- `AsgardQuickPickFactory`, `AsgardQuickConfirmationFactory` from `thorg-core-shared-ts`
- `NamedCommandImpl` from `../index`
- `AsgardQuickPickFactoryVSC`, `AsgardQuickConfirmationFactoryVSC` from `../../userIO`
- `DeregisterVaultHandler` from `../../commands/vault`

## Next Steps (If Needed)

1. To add more vault commands, consider refactoring to a `VaultCommandFactory`
2. The command will appear in the command palette after running `UpdatePackageCommandsCommand`
