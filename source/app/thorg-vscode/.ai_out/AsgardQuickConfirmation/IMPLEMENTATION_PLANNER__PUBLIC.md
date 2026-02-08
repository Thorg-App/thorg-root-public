# AsgardQuickConfirmation - Implementation Plan Summary

## What

Create `AsgardQuickConfirmation` - a simple, VSCode-agnostic abstraction for yes/no confirmation dialogs.

## Key Design Decisions

1. **Enum over boolean**: Returns `ConfirmationResult.CONFIRMED` or `ConfirmationResult.NOT_CONFIRMED` for self-documenting code
2. **Factory-only API**: Single `confirm()` method on factory (no separate instance to manage)
3. **Delegates to AsgardQuickPick**: VSC implementation reuses existing infrastructure (DRY)

## Files to Create

| Location | File |
|----------|------|
| Core (shared) | `thorg-core-shared-ts/.../AsgardQuickConfirmation/AsgardQuickConfirmation.ts` |
| Core (shared) | `thorg-core-shared-ts/.../AsgardQuickConfirmation/index.ts` |
| VSC Layer | `src/.../AsgardQuickConfirmationVSC/AsgardQuickConfirmationFactoryVSC.ts` |
| VSC Layer | `src/.../AsgardQuickConfirmationVSC/index.ts` |
| Tests | `src/.../AsgardQuickConfirmationVSC/AsgardQuickConfirmationFactoryVSC.test.ts` |

## Files to Modify

- `thorg-core-shared-ts/src/core/userIO/inputFromUser/index.ts` (add export)
- `src/vscode/userIO/inputFromUser/index.ts` (add export)

## Usage Example

```typescript
const factory = new AsgardQuickConfirmationFactoryVSC(quickPickFactory);
const result = await factory.confirm({
  question: 'Are you sure you want to delete this file?',
});

if (result === ConfirmationResult.CONFIRMED) {
  // proceed with deletion
}
```

## Implementation Order

1. Core abstraction (enum + interfaces)
2. VSC implementation
3. Tests
4. Compile verification

## Estimated Effort

Small task - follows established pattern exactly. Approximately 4 files of new code + 2 index updates.
