# Plan Review - Private Context

## Files Reviewed

1. `/usr/local/workplace/mirror/thorg-root-mirror-3/source/libraries/kotlin-mp/.ai_out/doc-val-explicit-naming/IMPLEMENTATION_PLANNER__PUBLIC.md` - The implementation plan
2. `/usr/local/workplace/mirror/thorg-root-mirror-3/source/libraries/kotlin-mp/asgardCore/src/commonMain/kotlin/com/asgard/core/config/docVal/DocValUtil.kt` - Current implementation
3. `/usr/local/workplace/mirror/thorg-root-mirror-3/source/libraries/kotlin-mp/asgardCore/src/commonMain/kotlin/com/asgard/core/config/docVal/DocVal.kt` - Data class
4. `/usr/local/workplace/mirror/thorg-root-mirror-3/source/libraries/kotlin-mp/thorgCore/src/commonMain/kotlin/com/thorg/core/data/config/workspaceJsonConfig/WorkspaceConfigJson.kt` - Main consumer
5. `/usr/local/workplace/mirror/thorg-root-mirror-3/source/libraries/kotlin-mp/thorgCore/src/commonMain/kotlin/com/thorg/core/data/config/workspaceJsonConfig/WorkspaceConfigConstants.kt` - Constants
6. `/usr/local/workplace/mirror/thorg-root-mirror-3/source/libraries/kotlin-mp/asgardCore/src/jvmTest/kotlin/com/asgard/core/config/docVal/DocValUtilTest.kt` - DocValUtil tests
7. `/usr/local/workplace/mirror/thorg-root-mirror-3/source/libraries/kotlin-mp/thorgCore/src/jvmTest/kotlin/com/thorg/core/data/config/workspaceJsonConfig/WorkspaceConfigJsonTest.kt` - WorkspaceConfigJson tests

## Key Observations

### Current State Analysis

**DocValUtil.kt**:
- Simple utility object with `extract()` and `toMap()` methods
- Hardcodes `"${fieldName}_doc"` pattern in two places (lines 29, 65)
- No constants currently defined
- No utility methods like `isDocField()`

**WorkspaceConfigJson.kt**:
- Uses `DocValUtil.extract()` for vaults field (line 214)
- Uses `DocValUtil.toMap()` for writing vaults (line 136-139)
- Hardcodes `"_doc"` for root doc field (lines 142-143, 193, 200)
- Hardcodes `"_docFormat"` for format field (line 142)
- Has `validateRootDoc()` method that could potentially be generalized

**WorkspaceConfigConstants.kt**:
- Contains `DOC_FORMAT_VALUE` - the explanation text (not the field name)
- Contains `ROOT_DOC_VALUE` and `VAULTS_DOC_VALUE` - documentation content

### Ambiguity in Requirements

The requirement "Move WorkspaceConfigJson-agnostic logic to DocValUtil" is vague:

1. **Minimal interpretation**: Adding `DOC_SUFFIX`, `TOP_LEVEL_DOC_FIELD`, `DOC_FORMAT_FIELD` constants to DocValUtil (plan does this)

2. **Broader interpretation**: Moving validation logic like checking for required doc fields from WorkspaceConfigJson to DocValUtil (plan does NOT do this)

The `validateRootDoc()` method in WorkspaceConfigJson validates that `_doc` exists and is a string. This is somewhat generic. However, moving it to DocValUtil would:
- Add coupling between DocValUtil and exception handling
- Not provide significant value since WorkspaceConfigJson is the only consumer
- Violate YAGNI

My assessment: The plan's approach of just adding constants satisfies the requirement pragmatically. The validation logic is specific enough to WorkspaceConfigJson that moving it would be over-engineering.

### Test Coverage Assessment

**DocValUtilTest.kt**:
- Tests `extract()` success and failure cases
- Tests `toMap()` success cases
- Tests round-trip
- All tests use `settings` as field name with `settings_doc` expectation
- Will need updates to assertions containing `settings_doc` -> `settings__thorg_doc_do_not_edit`

**WorkspaceConfigJsonTest.kt**:
- Tests read/write/round-trip
- All JSON fixtures use old naming (`_doc`, `_docFormat`, `vaults_doc`)
- Error message assertions reference old field names
- The `unknownField_doc` in test is user data - correctly should NOT be renamed

### Potential Issues Not Mentioned in Plan

1. **Line 200 in WorkspaceConfigJson**: `if (obj["_doc"] !is String)` - This needs to change to `DocValUtil.TOP_LEVEL_DOC_FIELD`

2. **Search for other references**: Should grep entire codebase for:
   - `"_doc"` string literals
   - `_docFormat` string literals
   - Any pattern matching on doc suffix

3. **Error message format**: Currently error messages say `[_doc]`, `[settings_doc]`, etc. After change they'll say `[_top_level__thorg_doc_do_not_edit]`, `[settings__thorg_doc_do_not_edit]`. This is more verbose but acceptable.

## Why I Chose "APPROVED WITH MINOR REVISIONS"

The plan is technically sound and follows good practices:
- Centralizes constants (DRY)
- Clear step dependencies
- Includes test strategy
- Identifies all affected files

However, it needs clarification on:
1. Whether the "Move logic to DocValUtil" requirement is satisfied by just adding constants
2. The `isDocField()` utility may be YAGNI

These are not blockers to implementation, but should be acknowledged.
