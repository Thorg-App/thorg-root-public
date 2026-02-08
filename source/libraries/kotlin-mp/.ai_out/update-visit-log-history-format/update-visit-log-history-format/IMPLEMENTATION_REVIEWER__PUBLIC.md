# Review: Update Visit Log History Format

## Summary

Clean-break format change for visit history files:
1. File name: `nid_{noteId}.visit_log` --> `{noteId}.note_visit_log`
2. Directory: `vh` --> `vh2`

**Overall assessment: APPROVED with one IMPORTANT issue** (path length comment in TS file is stale).

The implementation is well-executed. Code is simplified, tests pass, documentation is updated, and no references to the old format remain in source code.

---

## CRITICAL Issues

None.

---

## IMPORTANT Issues

### 1. Path length calculation comment in SYSTEM_NAME_CONFIG_CONSTANTS.ts is stale

**File:** `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/thorg-core-ts/src/core/startup/initialSetup/data/wizard/systemName/SYSTEM_NAME_CONFIG_CONSTANTS.ts`

Lines 70-72 show:
```typescript
*  C:\Users\[username]\.thorg\qc\h\vh2\vid_cuirr8n62al4f5a2syhhk69\[username]\mid_hy82q28k3n\21clqftxwf27i9dgod82x7s.note_visit_log
*
*  Without the username we use up 105 letters.
```

The example path was updated to use `vh2` and `.note_visit_log`, but the character count was NOT updated. The old format (`\v\`, `nid_` prefix, `.visit_log`) was exactly 105 characters without usernames. The new format (`\vh2\`, no prefix, `.note_visit_log`) is **108 characters** without usernames.

**Impact:** The downstream calculation `260 - 105 = 155` should be `260 - 108 = 152`. This does not affect correctness of the `maxLength: 40` value (the margin is still generous), but the comment is now factually incorrect.

**Fix:** Change line 72 from `105` to `108`, and line 73 from `260 - 105 = 155` to `260 - 108 = 152`.

---

## Suggestions

### 1. Pre-existing: delay(1) usage in integration test

**File:** `/usr/local/workplace/mirror/thorg-root-mirror-3/source/libraries/kotlin-mp/thorgCore/src/jvmTest/kotlin/com/thorg/core/visitHistory/integ/visitHistoryFile/VisitHistoryFileLocatorIntegTest.kt`

Lines 48, 58, 66, 77 use `delay(1)`. Per `dont_use_blind_delays.md`, blind delays are discouraged. This is a **pre-existing issue** not introduced by this change, so it is not a blocker. Flagging for awareness -- consider replacing with proper await mechanisms in a future cleanup pass.

### 2. Pre-existing: No unit tests for VisitFileNameUtil

There are no unit tests for `VisitFileNameUtil`. The integration test covers it indirectly, but direct unit tests would verify edge cases (empty note ID, note ID containing the suffix string, etc.). Again, this is pre-existing -- not introduced by this change.

---

## Verification Results

| Check | Result |
|-------|--------|
| Integration tests pass (2/2) | PASS (verified independently) |
| No old format references in source code | PASS (only in `.ai_out/` artifacts) |
| No old `resolveDirectory("vh")` in source | PASS |
| AnchorPoint IDs preserved | PASS (`anchor_point.IEg0FX995sL6plSzWEEniHwz`, `anchor_point.T1TIHEHKkvGh7vIf8mzJpC4k`) |
| Documentation note updated | PASS (directory tree, descriptions, file format all correct) |
| Note anchor points match code | PASS |
| VisitFileNameUtil logic correct | PASS (see analysis below) |
| KDoc updated | PASS (`vh2` directory reference in `getUserVisitDirForVault`) |

## Code Analysis

### VisitFileNameUtil.kt

The simplified logic is correct:

- `getFileNameForNoteId("abc")` --> `"abc.note_visit_log"` (correct)
- `getNoteIdFromFile(file)` -- verifies suffix, then uses `removeSuffix` (correct, simpler than the old `substringAfter/substringBefore` chain)
- `isVisitFileName(file)` -- suffix-only check is sufficient since the prefix was removed from the format

The removal of the `PREFIX` constant and prefix-based verify is appropriate since the new format has no prefix. The `verify` call with `MessageWithValues` follows structured exception handling conventions.

### VisitHistoryFileLocator.kt

- `resolveDirectory("vh2")` correctly replaces `resolveDirectory("vh")`
- KDoc accurately documents the `vh2` directory path

### Documentation (t.ext.feature.visit-history.file.location.md)

- Directory tree is accurate: shows `vh2/` and `{note-id}.note_visit_log`
- `vh2/` described as "visit history v2" -- correct
- File format description updated -- correct
- Wiki links preserved -- correct
