# SRP Fixer -- Private Notes

## Files Analyzed

### Changed files (primary scope)
- `source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/noteName/NoteNameUtil.kt`
- `source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/NewNoteInSearchEligibilityChecker.kt`

### Context files (gathered to verify no scattered responsibilities)
- `source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/logic/noteCreation/IsNoteEligibleForCreationLogic.kt`
- `source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/logic/noteCreation/NoteCreationEligibilityApiReply.kt`

### Callers of NoteNameUtil (verified via grep)
- 14 files reference `NoteNameUtil.` -- confirms it is a shared utility with multiple callers but ONE responsibility (note name conventions). Multiple callers are expected and correct.

## Detailed Reasoning

### searchStringToNoteName belongs in NoteNameUtil because:
1. It uses both private constants `NOTE_NAME_WORD_SEPARATOR` and `TITLE_WORD_SEPARATOR` -- these are encapsulated in NoteNameUtil and represent the core naming convention knowledge.
2. It is the inverse operation of `extractDefaultTitle()` which also lives here -- they form a bidirectional conversion pair.
3. If the naming convention changes (e.g., separator changes), both methods would need to change together. Placing them apart would create scattered responsibility.

### NewNoteInSearchEligibilityChecker is not doing too much because:
1. It has exactly one method (`checkEligibility`) with a clear flow: convert -> delegate -> wrap response.
2. All substantive logic is delegated to focused collaborators.
3. It is a thin adapter/bridge -- its responsibility is the mapping between domains, not the logic within either domain.

## Potential concern examined and dismissed
I considered whether `NewNoteInSearchEligibilityChecker` should own the search-string-to-note-name conversion inline rather than delegating to `NoteNameUtil`. This would be WORSE because:
- The conversion uses naming convention knowledge (what separator to use) that is already centralized in `NoteNameUtil`.
- Inlining it would scatter the naming convention responsibility.
- Other callers might need the same conversion in the future; having it in `NoteNameUtil` prevents duplication.

## Verdict
No action taken. Implementation is SRP-correct.
