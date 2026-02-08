# DOC_FIXER: Documentation Updates for Space-to-Dash Conversion

## Fixed: Stale KDoc/TSDoc for `noteNameForCreation`

Both the Kotlin and TypeScript docs previously stated "Currently equals the search query" -- this is no longer true since `searchStringToNoteName()` now converts spaces to dashes.

### Files Updated

1. **`NoteCreationEligibilityApiReply.kt`** -- Updated KDoc for `noteNameForCreation` to say it is derived from the search query via `NoteNameUtil.searchStringToNoteName` (spaces become dashes).

2. **`SearchResponse.ts`** -- Updated TSDoc for `noteNameForCreation` to say it is derived from the search query (spaces become dashes).

## No Updates Needed

- **CLAUDE.md files**: No CLAUDE.md references `noteNameForCreation` or the old verbatim-search-query behavior.
- **Thorg note `swzw5eczjh6id0os3ks4wh0`** ("Create new note: As Part of Search"): Describes feature-level UX behavior. Does not reference `noteNameForCreation` internals. No update needed.
- **NoteNameUtil.kt**: New `searchStringToNoteName()` KDoc is already accurate.
- **NewNoteInSearchEligibilityChecker.kt**: Class/method KDoc is already accurate (describes delegation, not the transformation detail).
