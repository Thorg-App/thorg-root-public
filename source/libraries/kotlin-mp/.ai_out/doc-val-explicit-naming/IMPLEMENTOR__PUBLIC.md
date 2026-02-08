# Implementation Summary: DocVal Explicit Naming Refactoring

## What Was Done

Refactored the DocVal pattern naming convention from `_doc` suffix to `__thorg_doc_do_not_edit` suffix.

### Files Modified

| File | Changes |
|------|---------|
| `asgardCore/.../DocValUtil.kt` | Added `DOC_SUFFIX`, `TOP_LEVEL_DOC_FIELD`, `DOC_FORMAT_FIELD` constants and `docFieldName()` helper. Updated `extract()` and `toMap()` to use new naming. |
| `asgardCore/.../DocVal.kt` | Updated KDoc to document new naming convention. |
| `asgardCore/.../DocValUtilTest.kt` | Updated test data to new suffix. Added tests for constants and `docFieldName()` helper. |
| `thorgCore/.../WorkspaceConfigConstants.kt` | Updated `DOC_FORMAT_VALUE` description to explain new naming. |
| `thorgCore/.../WorkspaceConfigJson.kt` | Updated to use `DocValUtil` constants. Updated KDoc example. |
| `thorgCore/.../WorkspaceConfigJsonTest.kt` | Updated all JSON fixtures to use new field names. |

### Naming Changes Applied

| Context | Old | New |
|---------|-----|-----|
| Field doc suffix | `fieldName_doc` | `fieldName__thorg_doc_do_not_edit` |
| Format field | `_docFormat` | `_docFormat__thorg_doc_do_not_edit` |
| Root doc field | `_doc` | `_top_level__thorg_doc_do_not_edit` |

### Key Design Decisions

1. **Skipped `isDocField()` method**: Per reviewer feedback (YAGNI), this method was not implemented as there are no current callers.

2. **Centralized constants in `DocValUtil`**: The suffix and special field names are now centralized as constants, satisfying the requirement to move WorkspaceConfigJson-agnostic logic.

3. **Used `docFieldName()` helper internally**: Both `extract()` and `toMap()` now use the `docFieldName()` helper instead of string concatenation.

## Tests

All tests pass:
- `DocValUtilTest` - Tests constants, `docFieldName()`, `extract()`, `toMap()`, and round-trip
- `WorkspaceConfigJsonTest` - Tests read, write, error messages, and unknown field preservation
