# SRP_FIXER: Phase 02 Server -- Findings

## Status: ONE VIOLATION FOUND AND FIXED

## Violation: Scattered "Resolved Note Metadata" Responsibility

### Type: Scattered Responsibility (consolidation needed)

### Problem
The concept of "resolved note identity/location metadata" (title, id, vaultName, path) was duplicated across two domain types:

- `WikiLinkResolvedNote` -- had `title`, `id`, `vaultName`, `path`
- `WikiLinkResolvedTransclusion` -- had `title`, `id`, `vaultName`, `path`, `rawMarkdownWithoutFrontmatter`

This duplication rippled through:
1. **Model impl** (`WikiLinkResolverModelImpl`): The `Note -> {title, id, vaultName, path}` mapping was written twice (once per method)
2. **API response mapper** (`WikiLinkResolverTransclusionApiResponse.kt`): The field-by-field copy from domain to API type duplicated the same 4 fields

**Shotgun surgery scenario**: Adding a new metadata field (e.g., `noteType`) would require touching both domain types, both mapping sites in the model impl, both API item types, and both API mapper functions.

### Fix Applied: Composition

**Domain layer** -- `WikiLinkResolvedTransclusion` now composes `WikiLinkResolvedNote`:

```kotlin
// BEFORE (duplicated fields)
data class WikiLinkResolvedTransclusion(
    val title: String,
    val id: String,
    val vaultName: String,
    val path: String,
    val rawMarkdownWithoutFrontmatter: String,
)

// AFTER (composition)
data class WikiLinkResolvedTransclusion(
    val note: WikiLinkResolvedNote,
    val rawMarkdownWithoutFrontmatter: String,
)
```

**Model impl** -- Extracted `Note.toResolvedNote()` to centralize the `Note -> WikiLinkResolvedNote` mapping:

```kotlin
// Single mapping definition, used by both methods
private fun Note.toResolvedNote(): WikiLinkResolvedNote =
    WikiLinkResolvedNote(
        title = title,
        id = id,
        vaultName = vault.name,
        path = fullFilePathStr,
    )
```

**API response DTOs** -- Kept flat (no nesting in wire format). The mapper now reads from the composed structure (`transclusion.note.title` etc.) but the JSON shape remains unchanged for the consumer.

### Files Modified (4)

| # | File | Change |
|---|------|--------|
| 1 | `WikiLinkResolverModel.kt` | `WikiLinkResolvedTransclusion` now composes `WikiLinkResolvedNote` via `note` property |
| 2 | `WikiLinkResolverModelImpl.kt` | Extracted `Note.toResolvedNote()`, both methods reuse it |
| 3 | `WikiLinkResolverTransclusionApiResponse.kt` | Mapper reads from `transclusion.note.*` instead of flat fields |
| 4 | `WikiLinkResolverModelImplTest.kt` | Transclusion tests access metadata via `.note.title` etc. |

## Items Reviewed Without Issues

| # | File | Assessment |
|---|------|------------|
| 1 | `WikiLinkResolverModel.kt` (interface) | Clean single responsibility: defines the wiki link resolution contract |
| 2 | `WikiLinkResolverModelImpl.kt` (impl) | Clean after fix: one responsibility (resolve wiki links via index), methods each do one thing |
| 3 | `WikiLinkResolverApiRequest.kt` | Clean: single DTO, one reason to change (API contract) |
| 4 | `WikiLinkResolverMetadataApiResponse.kt` | Clean: DTO + mapper co-located, same axis of change |
| 5 | `WikiLinkResolverTransclusionApiResponse.kt` | Clean: DTO + mapper co-located, same axis of change |
| 6 | `WikiLinkResolverController.kt` | Clean thin controller: routes HTTP to model, maps to DTOs. Follows existing patterns exactly |
| 7 | `FakeNoteNameIndex.kt` | Clean test utility: minimal fake for one interface |
| 8 | `WikiLinkResolverModelImplTest.kt` | Clean: well-structured GIVEN/WHEN/THEN, one assert per it block |
| 9 | `WikiLinkResolverControllerIntegTest.kt` | Clean: integration smoke tests following existing patterns |

## Build Verification

- Compilation: PASS (thorgCore + thorgServer)
- `WikiLinkResolverModelImplTest`: 20/20 PASS
- `WikiLinkResolverControllerIntegTest`: 7/7 PASS (with `ASGARD_RUN_INTEG_TESTS=true`)
