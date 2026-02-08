# Tag Parsing Fix - Pure Number Tags Rejection

## Summary

Fixed 6 failing tests (3 distinct issues x 2 wiki link styles) related to tag parsing in the markdown parser.

## Changes Made

### 1. Test Data Typo Fix

**File:** `thorgCore/src/jvmTest/kotlin/com/thorg/core/markdown/impl/flexmark/data/MarkdownTestDataProvider.kt`

**Line:** ~1063

**Issue:** The "Tag ends with dot case" test had mismatched alias value.

**Fix:** Changed `alias = "#task"` to `alias = "#task1"` to match the input markdown `#task1.` and expected link/pageRef values `tags.task1`.

### 2. Implementation Fix - Reject Pure Number Tags

**File:** `thorgCore/src/jvmMain/kotlin/com/thorg/core/markdown/parse/impl/flexmark/wikilink/internal/WikiTagInlineParserExtension.kt`

**Issue:** The tag parser accepted pure number tags like `#1` and `#123456789`, but these should not be valid tags.

**Fix:** Added validation after the regex match to reject tags that consist entirely of digits:

```kotlin
// Rule: Pure number tags (e.g., "#1", "#123456789") are not valid tags.
// Tags must contain at least one letter, underscore, or hyphen.
if (actualNodeTagName.all { it.isDigit() }) {
  return false
}
```

This ensures:
- `#1` is NOT a tag (pure number)
- `#123456789` is NOT a tag (pure numbers)
- `#task1` IS a valid tag (contains letters)
- `#1tag` IS a valid tag (contains letters)
- `#tag_1` IS a valid tag (contains letters and underscore)

## Test Results

All 672 tests pass after the fixes (previously 6 failures).

## Files Modified

1. `/usr/local/workplace/thorg-root/source/libraries/kotlin-mp/thorgCore/src/jvmTest/kotlin/com/thorg/core/markdown/impl/flexmark/data/MarkdownTestDataProvider.kt`
2. `/usr/local/workplace/thorg-root/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/markdown/parse/impl/flexmark/wikilink/internal/WikiTagInlineParserExtension.kt`
