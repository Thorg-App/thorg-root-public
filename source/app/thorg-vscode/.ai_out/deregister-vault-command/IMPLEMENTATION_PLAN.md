# Implementation Plan: Deregister Vault Command

## Summary

Implement a new server-dependent command `thorg.vault.deregister` that allows users to de-register a vault from their workspace. The command will fetch available vaults ordered by de-registration likelihood, present them in a quick pick dialog, ask for confirmation, and then de-register the selected vault. This follows existing patterns established by `CreateNewNoteHandler` and uses the `AsgardQuickPick` and `AsgardQuickConfirmation` abstractions.

## Approach

**Chosen approach**: Create a dedicated `DeregisterVaultHandler` class in a new `vault` feature directory under `src/vscode/commands/`. This handler will be instantiated by a new `VaultCommandFactory` which follows the pattern of `QuickSearchCommandFactory`. The command will be registered through the existing `ServerDependentCommandFactory`.

**Rationale**:
- Follows the existing handler pattern (see `CreateNewNoteHandler`)
- Keeps vault-related commands in a logical grouping
- Separates business logic (handler) from command registration (factory)
- Enables future vault-related commands to be added to `VaultCommandFactory`

**Alternatives considered**:
- Inline implementation in `ServerDependentCommandFactory` - Rejected: violates SRP, harder to test
- Adding to `SandboxCommandFactory` - Rejected: wrong semantic grouping

## Implementation Steps

### Step 1: Add user message methods to UserMessageFactory and UserNotifierL1

**Files affected**:
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/thorg-core-ts/src/core/userIO/UserMessageFactory.ts`
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/thorg-core-ts/src/core/userIO/UserNotifierL1.ts`

**Changes**:

Add to `UserMessageFactory`:
```typescript
noVaultsRegisteredForDeregistration(): UserMessage {
  return this.userMessageBuilder.withoutDocNotes(
    'No vaults are currently registered. Nothing to de-register.'
  );
}

vaultDeregistrationCancelled(): UserMessage {
  return this.userMessageBuilder.withoutDocNotes(
    'Vault de-registration cancelled. No vaults were de-registered.'
  );
}

vaultDeregisteredSuccessfully(vaultName: string): UserMessage {
  return this.userMessageBuilder.withoutDocNotes(
    `Vault "${vaultName}" has been de-registered from the workspace.`
  );
}
```

Add to `UserNotifierL1`:
```typescript
noVaultsRegisteredForDeregistration(): void {
  this._showInfoMessage(this.userMessageFactory.noVaultsRegisteredForDeregistration());
}

vaultDeregistrationCancelled(): void {
  this._showInfoMessage(this.userMessageFactory.vaultDeregistrationCancelled());
}

vaultDeregisteredSuccessfully(vaultName: string): void {
  this._showInfoMessage(this.userMessageFactory.vaultDeregisteredSuccessfully(vaultName));
}
```

### Step 2: Create DeregisterVaultHandler

**New file**: `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/src/vscode/commands/vault/DeregisterVaultHandler.ts`

```typescript
import {
  AsgardQuickPick,
  AsgardQuickPickChoice,
  AsgardQuickPickFactory,
  AsgardQuickConfirmationFactory,
  ConfirmationResult,
  Out,
  OutFactory,
  ThorgClientProvider,
  VaultApiReply,
} from 'thorg-core-shared-ts';
import { UserNotifierL1 } from 'thorg-core-ts';

/**
 * Handles vault de-registration flow.
 *
 * Orchestrates:
 * 1. Fetching vaults ordered by de-registration likelihood
 * 2. Presenting vault picker to user
 * 3. Confirming the de-registration
 * 4. De-registering the vault via server
 */
export class DeregisterVaultHandler {
  private readonly out: Out;

  constructor(
    private readonly thorgClientProvider: ThorgClientProvider,
    private readonly asgardQuickPickFactory: AsgardQuickPickFactory,
    private readonly asgardQuickConfirmationFactory: AsgardQuickConfirmationFactory,
    private readonly userNotifierL1: UserNotifierL1,
    outFactory: OutFactory
  ) {
    this.out = outFactory.getOutForClass('DeregisterVaultHandler');
  }

  async handleDeregisterVault(): Promise<void> {
    const client = await this.thorgClientProvider.getClient();

    // Step 1: Get vaults ordered by de-registration likelihood
    const vaults = await client.getVaultListForDeregistration();

    // Handle no vaults case
    if (vaults.length === 0) {
      this.userNotifierL1.noVaultsRegisteredForDeregistration();
      return;
    }

    // Step 2: Show vault picker
    const selectedVault = await this.showVaultPicker(vaults);
    if (selectedVault === null) {
      // User cancelled selection - no message needed (standard UX)
      return;
    }

    // Step 3: Confirm de-registration
    const confirmationResult = await this.asgardQuickConfirmationFactory.confirm({
      title: 'Confirm Vault De-registration',
      question: `De-register vault "${selectedVault.name}"?`,
      confirmLabel: 'De-register',
      declineLabel: 'Cancel',
    });

    if (confirmationResult !== ConfirmationResult.CONFIRMED) {
      this.userNotifierL1.vaultDeregistrationCancelled();
      return;
    }

    // Step 4: De-register the vault
    await client.deregisterVault({ path: selectedVault.path });
    this.userNotifierL1.vaultDeregisteredSuccessfully(selectedVault.name);
  }

  private async showVaultPicker(vaults: VaultApiReply[]): Promise<VaultApiReply | null> {
    const picker: AsgardQuickPick<VaultApiReply> = this.asgardQuickPickFactory.create<VaultApiReply>({
      title: 'Select Vault to De-register',
      placeholder: 'Choose a vault to de-register from the workspace...',
    });

    // Map vaults to picker choices - PRESERVING SERVER ORDER
    const pickerChoices: Array<AsgardQuickPickChoice<VaultApiReply>> = vaults.map((vault) => ({
      label: vault.name,
      description: vault.path,
      data: vault,
    }));

    try {
      const result = await picker.show(pickerChoices);
      return result ? result.data : null;
    } finally {
      picker.dispose();
    }
  }
}
```

### Step 3: Create index.ts for vault commands

**New file**: `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/src/vscode/commands/vault/index.ts`

```typescript
export * from './DeregisterVaultHandler';
```

### Step 4: Update commands/index.ts

**File affected**: `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/src/vscode/commands/index.ts`

Add export:
```typescript
export * from './vault';
```

### Step 5: Create VaultCommandFactory

**New file**: `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/src/vscode/startup/commandFactory/serverDependent/VaultCommandFactory.ts`

```typescript
import { NamedCommand, NamedCommandImpl } from '../../NamedCommand';
import { AsgardQuickPickFactory, AsgardQuickConfirmationFactory, OutFactory, ThorgClientProvider } from 'thorg-core-shared-ts';
import { UserNotifierL1 } from 'thorg-core-ts';
import { DeregisterVaultHandler } from '../../../commands/vault';
import { AsgardQuickPickFactoryVSC } from '../../../userIO/inputFromUser/AsgardQuickPickVSC';
import { AsgardQuickConfirmationFactoryVSC } from '../../../userIO/inputFromUser/AsgardQuickConfirmationVSC';

export class VaultCommandFactory {
  private readonly deregisterVaultHandler: DeregisterVaultHandler;

  constructor(
    private readonly thorgClientProvider: ThorgClientProvider,
    private readonly userNotifierL1: UserNotifierL1,
    private readonly outFactory: OutFactory
  ) {
    const asgardQuickPickFactory: AsgardQuickPickFactory = new AsgardQuickPickFactoryVSC();
    const asgardQuickConfirmationFactory: AsgardQuickConfirmationFactory =
      new AsgardQuickConfirmationFactoryVSC(asgardQuickPickFactory);

    this.deregisterVaultHandler = new DeregisterVaultHandler(
      this.thorgClientProvider,
      asgardQuickPickFactory,
      asgardQuickConfirmationFactory,
      this.userNotifierL1,
      this.outFactory
    );
  }

  getVaultCommands(): NamedCommand[] {
    return [
      new NamedCommandImpl(
        'thorg.vault.deregister',
        async () => this.deregisterVaultHandler.handleDeregisterVault()
      ),
    ];
  }
}
```

### Step 6: Update serverDependent/index.ts

**File affected**: `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/src/vscode/startup/commandFactory/serverDependent/index.ts`

Add export:
```typescript
export * from './VaultCommandFactory';
```

### Step 7: Update ServerDependentCommandFactory

**File affected**: `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/src/vscode/startup/commandFactory/ServerDependentCommandFactory.ts`

Add import and usage:
```typescript
import { VaultCommandFactory } from './serverDependent';

// In constructor:
private readonly vaultCommandFactory: VaultCommandFactory;

// In constructor body:
this.vaultCommandFactory = new VaultCommandFactory(
  this.thorgClientProvider,
  this.userNotifierL1,
  this.outFactory
);

// In getThorgServerDependentCommands():
return [
  this.quickSearchCommandFactory.getQuickSearchCommands(),
  this.sandboxCommandFactory.getSandboxCommands(),
  this.vaultCommandFactory.getVaultCommands(), // ADD THIS
  this.getExternalFileCommands(),
  this.getDeveloperCommands(),
].flat();
```

### Step 8: Update CommandTitleGenerator

**File affected**: `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/src/scripts/CommandTitleGenerator.ts`

Add vault command mapping:
```typescript
private initializeVaultMappings() {
  this.titleMappings.set(
    'thorg.vault.deregister',
    () => 'Thorg/Vault: De-register Vault from Workspace'
  );
}

// In initializeMappings():
private initializeMappings(): void {
  this.initializeDevMappings();
  this.initializeQuickSearchMappings();
  this.initializeNoteEditorMappings();
  this.initializeExternalFileMappings();
  this.initializeLogsMappings();
  this.initializeVaultMappings(); // ADD THIS
}
```

### Step 9: Create unit tests for DeregisterVaultHandler

**New file**: `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/src/vscode/commands/vault/DeregisterVaultHandler.test.ts`

Test cases to cover:
1. Should show info message when no vaults registered
2. Should return early when user cancels vault selection (no message)
3. Should show cancellation message when user declines confirmation
4. Should de-register vault and show success message when confirmed
5. Should preserve server order in picker choices
6. Should dispose picker after use

## Dependencies & Sequencing

```
Step 1 (UserMessageFactory/UserNotifierL1)
    |
    v
Step 2 (DeregisterVaultHandler) <-- depends on Step 1 for message methods
    |
    v
Step 3 (vault/index.ts) <-- depends on Step 2
    |
    v
Step 4 (commands/index.ts) <-- depends on Step 3
    |
    v
Step 5 (VaultCommandFactory) <-- depends on Step 2, Step 4
    |
    v
Step 6 (serverDependent/index.ts) <-- depends on Step 5
    |
    v
Step 7 (ServerDependentCommandFactory) <-- depends on Step 5, Step 6
    |
    v
Step 8 (CommandTitleGenerator) <-- can be done in parallel with Step 7
    |
    v
Step 9 (Tests) <-- depends on Step 2

```

**Parallelization opportunities**:
- Steps 8 and 9 can be done in parallel once Step 2 is complete

## Testing Strategy

### Unit Tests (Step 9)

Location: `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/src/vscode/commands/vault/DeregisterVaultHandler.test.ts`

Test structure following existing patterns (see `CreateNewNoteHandler.test.ts`):

```typescript
describe('DeregisterVaultHandler', () => {
  describe('handleDeregisterVault', () => {
    describe('GIVEN no vaults registered', () => {
      it('THEN should show info message about no vaults');
      it('THEN should not show vault picker');
    });

    describe('GIVEN vaults exist', () => {
      describe('WHEN user cancels vault selection', () => {
        it('THEN should not show confirmation dialog');
        it('THEN should not call deregisterVault');
        it('THEN should not show any message');
      });

      describe('WHEN user selects vault but declines confirmation', () => {
        it('THEN should show cancellation message');
        it('THEN should not call deregisterVault');
      });

      describe('WHEN user selects vault and confirms', () => {
        it('THEN should call deregisterVault with correct path');
        it('THEN should show success message with vault name');
      });
    });

    describe('picker behavior', () => {
      it('THEN should preserve server order in choices');
      it('THEN should display vault name as label');
      it('THEN should display vault path as description');
      it('THEN should dispose picker after use');
    });
  });
});
```

### Manual Testing

After implementation, run:
```bash
npm run compile
npm run test
```

Then test in VSCode:
1. Run extension with `./run.sh`
2. Open command palette and search for "De-register"
3. Test with no vaults registered
4. Test with vaults registered - cancel selection
5. Test with vaults registered - select and decline
6. Test with vaults registered - select and confirm

## Documentation Updates

### Files requiring updates:
1. `CommandTitleGenerator.ts` - Already covered in Step 8
2. No CLAUDE.md updates needed - this follows existing patterns

### Thorg notes:
- No new thorg notes required for this feature
- The command follows existing patterns and does not introduce new concepts

## Open Questions

None - requirements are clear and APIs exist.

## Risks & Mitigations

| Risk | Likelihood | Impact | Mitigation |
|------|------------|--------|------------|
| Server API returns unexpected response | Low | Medium | Test with integration tests; handler validates empty array case |
| Picker disposal not called on error | Low | Low | Use try/finally pattern (already in design) |
| Command registered but not in palette | Low | Medium | Update CommandTitleGenerator (Step 8); verify package.json gets updated via UpdatePackageCommandsCommand |

## File Summary

### New Files
| File | Description |
|------|-------------|
| `src/vscode/commands/vault/DeregisterVaultHandler.ts` | Main handler for vault de-registration |
| `src/vscode/commands/vault/DeregisterVaultHandler.test.ts` | Unit tests for handler |
| `src/vscode/commands/vault/index.ts` | Barrel export |
| `src/vscode/startup/commandFactory/serverDependent/VaultCommandFactory.ts` | Factory for vault commands |

### Modified Files
| File | Change |
|------|--------|
| `thorg-core-ts/src/core/userIO/UserMessageFactory.ts` | Add 3 message methods |
| `thorg-core-ts/src/core/userIO/UserNotifierL1.ts` | Add 3 notification methods |
| `src/vscode/commands/index.ts` | Export vault module |
| `src/vscode/startup/commandFactory/serverDependent/index.ts` | Export VaultCommandFactory |
| `src/vscode/startup/commandFactory/ServerDependentCommandFactory.ts` | Integrate VaultCommandFactory |
| `src/scripts/CommandTitleGenerator.ts` | Add vault command title mapping |
