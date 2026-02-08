# IMPLEMENTOR PUBLIC - id-to-come-on-top

## Summary

Changed frontmatter generation so that `id` comes before `title` when creating a new note.

## Changes Made

### 1. Swapped `id` and `title` in frontmatter map construction

**File:** `thorgCore/src/jvmMain/kotlin/com/thorg/core/mutate/newNote/impl/NewNoteFactoryImpl.kt`

In `generateFrontMatterFromFormattedMetadata()`, swapped the two `InternalYamlLiteral` entries so `id` is inserted first into the `LinkedHashMap` (which preserves insertion order).

### 2. Added test verifying frontmatter key ordering

**File:** `thorgCore/src/jvmTest/kotlin/com/thorg/core/mutate/impl/NewNoteFactoryImplTest.kt`

Added test `"generates frontmatter with id before title"` that creates a note and verifies the frontmatter map keys have `id` before `title`.

## Deviations

None. Implementation followed the plan exactly.

## Test Results

All 4 tests pass (0 failures, 0 errors, 0 skipped).
