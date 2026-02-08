# Plan Public Context

## Summary
Implementation plan for "Create New Note" integration with QuickSearchProvider.

## Key Design Decisions

1. **Layer Placement**: `CreateNewNoteHandler` in VSCode layer (`thorg-vscode/src`) because it requires VSCode-specific `AsgardQuickPickFactory`

2. **EditorActions Extension**: Add `openNote(Note)` method rather than converting to `MatchedNotePreview`

3. **UX Optimization**: Skip vault picker when only one vault is available

4. **Error Handling**:
   - Empty vaults → warning message
   - User cancel → silent return
   - Creation failure → `ErrorProcessor.processDecoratedError`

## Files to Modify/Create
- MODIFY: `EditorActions.ts` and `EditorActionsVSC.ts`
- CREATE: `CreateNewNoteHandler.ts` with index
- MODIFY: `QuickSearchProvider.ts` and `QuickSearchCommandFactory.ts`
- CREATE: Unit tests

## Data Flow
```
QuickSearchProvider → CreateNewNoteHandler → Server (get vaults) → AsgardQuickPick → Server (create note) → EditorActions (open)
```

## Reference Artifacts
- Full plan: `.ai_out/create-new-note-integration/plan.md`
