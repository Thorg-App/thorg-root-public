# Fix Search 500 Error After cannot-create-navigate-to-existing Feature

## Summary

Fixed the search API returning 500 errors after the `cannot-create-navigate-to-existing` feature was implemented.

## Root Cause

The feature added two new types to `NoteCreationEligibilityApiReply` (in `thorgCore` KMP library):
1. `NoteCreationEligibilityReason` - enum for structured reason codes
2. `ExistingNoteForNavigation` - data class with note info for navigation

These types have `@Serializable` (kotlinx) but were not registered with Micronaut Serde via `@SerdeImport` in `SerdeConfiguration.kt`. When the server tried to serialize/deserialize responses containing these types, Micronaut's serde threw `NullPointerException` because it couldn't find deserializers for them.

## Fix

Added `@SerdeImport` annotations for both new types in:
- **File**: `/source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/config/SerdeConfiguration.kt`

```kotlin
@SerdeImport(ExistingNoteForNavigation::class)
@SerdeImport(NoteCreationEligibilityApiReply::class)
@SerdeImport(NoteCreationEligibilityReason::class)
```

This follows the established pattern in the codebase for deep-library classes that use `@Serializable` but need Micronaut Serde support.

## Verification

- All `ControllerGetNotesSanityIntegTest` tests pass (8 tests including `bySimpleSearch`)
- Search-related tests in `thorgCore` pass

## Notes

- There is a pre-existing unrelated test failure: `SseHttpIntegTest.sseEndpointReturnsCorrectContentType()` - this was failing before this fix and is not related to the search functionality.
