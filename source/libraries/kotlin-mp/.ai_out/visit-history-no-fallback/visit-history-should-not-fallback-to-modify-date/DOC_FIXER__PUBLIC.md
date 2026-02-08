# Doc Fix: Remove Stale Fallback References

## Summary

Found and fixed 3 stale documentation items that still referenced the old `updatedMillis()` fallback behavior after the implementation removed it.

## Changes Made

### 1. `AbstractNote.kt` -- stale comment (line 50)

**File**: `thorgCore/src/jvmMain/kotlin/com/thorg/core/data/core/AbstractNote.kt`

Removed the comment "We prefer the actual last visit value, while having best-effort fallbacks." -- there are no longer any fallbacks. The remaining comment ("Use unfocusTimestampMillis as that represents when the visit ended.") is accurate.

### 2. `getSimpleSearchTestCases.kt` -- stale link titles (lines 125, 134)

**File**: `thorgCore/src/jvmTest/kotlin/com/testsetup/testdata/getSimpleSearchTestCases.kt`

Removed "(Updated Date is fallback)" from both the KDoc comment and the `description` string. These are thorg note link titles that now match the already-updated dendron note title.

### 3. Dendron note -- stale terminology (line 20)

**File**: `dendron_notes/thorg-vault/t.int.kotlin.libs.our.mp.thorg.Core.search.tc.sort-by-visit-history-date.md`

Changed "The update dates that are expected are:" to "The visit dates that are expected are:" -- the test now sets visit dates, not update dates.

## No Updates Needed

- **CLAUDE.md files**: No references to this fallback behavior.
- **Deep memory files** (`ai_input/memory/deep/`): No references to this fallback behavior.
- **Other dendron notes**: No other notes reference the old fallback behavior.
- **Other code comments**: No other stale references found beyond the 3 items above.
