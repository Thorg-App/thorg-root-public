# Implementation Plan: DocVal Explicit Naming Refactoring

## Summary

Refactor the DocVal pattern naming convention from the current `_doc` suffix to more explicit `__thorg_doc_do_not_edit` suffix. This change makes documentation fields unmistakably identifiable and warns users not to edit them manually. The refactoring is confined to 6 files and requires no backward compatibility.

## Approach

**Selected Approach**: Direct refactoring with centralized constants in `DocValUtil`

The suffix string and related detection logic will be centralized in `DocValUtil` as constants and utility methods. This follows DRY principles and ensures consistent naming across the codebase.

**Alternatives Considered**:
- Keeping the suffix hardcoded in each location: Rejected (violates DRY, harder to maintain)
- Creating a separate constants file: Rejected (adds unnecessary complexity, DocValUtil is the natural home)

## Implementation Steps

### Step 1: Add constants and utility methods to DocValUtil

**File**: `asgardCore/src/commonMain/kotlin/com/asgard/core/config/docVal/DocValUtil.kt`

Add the following to `DocValUtil`:

```kotlin
object DocValUtil {
  /**
   * Suffix used for documentation fields in the DocVal pattern.
   *
   * Fields with this suffix contain documentation that is auto-generated
   * and should not be manually edited.
   */
  const val DOC_SUFFIX = "__thorg_doc_do_not_edit"

  /**
   * Field name for top-level document description.
   */
  const val TOP_LEVEL_DOC_FIELD = "_top_level$DOC_SUFFIX"

  /**
   * Field name for document format explanation.
   */
  const val DOC_FORMAT_FIELD = "_docFormat$DOC_SUFFIX"

  /**
   * Returns the documentation field name for a given field.
   *
   * @param fieldName The base field name (without doc suffix)
   * @return The corresponding documentation field name
   *
   * Example:
   * ```kotlin
   * DocValUtil.docFieldName("vaults") // Returns "vaults__thorg_doc_do_not_edit"
   * ```
   */
  fun docFieldName(fieldName: String): String = "$fieldName$DOC_SUFFIX"

  /**
   * Checks if a field name is a documentation field.
   *
   * @param fieldName The field name to check
   * @return true if the field name ends with the doc suffix
   */
  fun isDocField(fieldName: String): Boolean = fieldName.endsWith(DOC_SUFFIX)

  // ... existing methods (updated to use docFieldName())
}
```

Update existing `extract` and `toMap` methods to use `docFieldName()` instead of hardcoded `"${fieldName}_doc"`.

### Step 2: Update DocVal.kt documentation

**File**: `asgardCore/src/commonMain/kotlin/com/asgard/core/config/docVal/DocVal.kt`

Update the KDoc to reflect the new naming convention:

```kotlin
/**
 * Represents a value paired with its documentation.
 *
 * The DocVal pattern allows JSON files to be self-documenting by pairing
 * each value with a corresponding `__thorg_doc_do_not_edit` field.
 *
 * Convention:
 * - `fieldName__thorg_doc_do_not_edit` - documentation for a field
 * - `_docFormat__thorg_doc_do_not_edit` - top-level format explanation
 * - `_top_level__thorg_doc_do_not_edit` - top-level document description
 *
 * Example:
 * ```kotlin
 * DocVal(
 *   value = mapOf("key" to someValue),
 *   doc = "Description of this configuration..."
 * )
 * ```
 */
```

### Step 3: Update DocValUtilTest

**File**: `asgardCore/src/jvmTest/kotlin/com/asgard/core/config/docVal/DocValUtilTest.kt`

Update all test data to use the new suffix:

| Old Suffix | New Suffix |
|------------|------------|
| `settings_doc` | `settings__thorg_doc_do_not_edit` |

Add tests for the new utility methods:
- `docFieldName()` - verify correct suffix concatenation
- `isDocField()` - verify detection works correctly
- Verify `DOC_SUFFIX`, `TOP_LEVEL_DOC_FIELD`, `DOC_FORMAT_FIELD` constants

### Step 4: Update WorkspaceConfigConstants

**File**: `thorgCore/src/commonMain/kotlin/com/thorg/core/data/config/workspaceJsonConfig/WorkspaceConfigConstants.kt`

Update the DOC_FORMAT_VALUE constant to reflect the new convention:

```kotlin
object WorkspaceConfigConstants {
  const val DOC_FORMAT_VALUE =
    "Keys ending in __thorg_doc_do_not_edit describe their sibling key. These fields are auto-generated - do not edit manually."

  // ROOT_DOC_VALUE and VAULTS_DOC_VALUE remain unchanged (they are documentation content, not field names)
}
```

### Step 5: Update WorkspaceConfigJson

**File**: `thorgCore/src/commonMain/kotlin/com/thorg/core/data/config/workspaceJsonConfig/WorkspaceConfigJson.kt`

Update the following:

1. **KDoc example** (lines ~30-38): Update JSON example to use new field names:
```json
{
  "_docFormat__thorg_doc_do_not_edit": "Keys ending in __thorg_doc_do_not_edit...",
  "_top_level__thorg_doc_do_not_edit": "Configuration of Thorg Workspace...",
  "vaults": { ... },
  "vaults__thorg_doc_do_not_edit": "Defines vaults..."
}
```

2. **write() method** (around line 136): Use `DocValUtil` constants:
```kotlin
val knownFields = mutableMapOf<String, Any?>(
  DocValUtil.DOC_FORMAT_FIELD to WorkspaceConfigConstants.DOC_FORMAT_VALUE,
  DocValUtil.TOP_LEVEL_DOC_FIELD to WorkspaceConfigConstants.ROOT_DOC_VALUE
)
```

3. **validateRootDoc() method**: Change from `_doc` to `DocValUtil.TOP_LEVEL_DOC_FIELD`:
```kotlin
private fun validateRootDoc(obj: Map<String, Any?>) {
  if (!obj.containsKey(DocValUtil.TOP_LEVEL_DOC_FIELD)) {
    throw WorkspaceConfigException(
      "Missing required field [${DocValUtil.TOP_LEVEL_DOC_FIELD}] at root level...",
      configFilePath
    )
  }
  // ...
}
```

### Step 6: Update WorkspaceConfigJsonTest

**File**: `thorgCore/src/jvmTest/kotlin/com/thorg/core/data/config/workspaceJsonConfig/WorkspaceConfigJsonTest.kt`

Update all JSON test data:

| Old Field Name | New Field Name |
|----------------|----------------|
| `_docFormat` | `_docFormat__thorg_doc_do_not_edit` |
| `_doc` | `_top_level__thorg_doc_do_not_edit` |
| `vaults_doc` | `vaults__thorg_doc_do_not_edit` |
| `unknownField_doc` | (keep as-is, it's testing unknown field preservation) |

Update assertion messages:
- `"Missing required field [_doc]"` -> `"Missing required field [_top_level__thorg_doc_do_not_edit]"`
- `"Missing required documentation field [vaults_doc]"` -> `"Missing required documentation field [vaults__thorg_doc_do_not_edit]"`

## Dependencies and Sequencing

```
Step 1 (DocValUtil)
    |
    +---> Step 2 (DocVal.kt) [parallel - no code dependency]
    |
    +---> Step 3 (DocValUtilTest) [depends on Step 1]
    |
    v
Step 4 (WorkspaceConfigConstants) [can run parallel with Step 2,3]
    |
    v
Step 5 (WorkspaceConfigJson) [depends on Step 1, Step 4]
    |
    v
Step 6 (WorkspaceConfigJsonTest) [depends on Step 5]
```

**Recommended execution order**:
1. Step 1 first (core changes)
2. Steps 2, 3, 4 in parallel
3. Step 5 after Step 1 and 4 complete
4. Step 6 last

## Testing Strategy

### Unit Tests to Update

1. **DocValUtilTest**:
   - Update existing test data with new suffix
   - Add new tests for `docFieldName()`, `isDocField()`, and constants

2. **WorkspaceConfigJsonTest**:
   - Update all JSON fixtures with new field names
   - Verify error messages contain new field names

### Verification Commands

```bash
# Run asgardCore tests
./gradlew singleJvmTestAuto -PtestClass="com.asgard.core.config.docVal.DocValUtilTest"

# Run thorgCore tests
./gradlew singleJvmTestAuto -PtestClass="com.thorg.core.data.config.workspaceJsonConfig.WorkspaceConfigJsonTest"

# Run full test suite to verify no regressions
./gradlew jvmTest
```

### Manual Verification

After implementation, manually verify:
1. Create a new workspace config via Thorg
2. Inspect the generated JSON file
3. Verify all doc fields use the new `__thorg_doc_do_not_edit` suffix

## Documentation Updates

1. **DocVal.kt KDoc**: Update convention description (Step 2)
2. **DocValUtil.kt KDoc**: Update method documentation examples (Step 1)
3. **WorkspaceConfigJson.kt KDoc**: Update JSON example in class documentation (Step 5)

## Open Questions

None - the requirements are clear and no backward compatibility is needed.

## Risks and Mitigations

| Risk | Likelihood | Impact | Mitigation |
|------|------------|--------|------------|
| Existing workspace_config.json files become invalid | Low | Medium | No backward compatibility required per spec; users would need to recreate or manually update |
| Typos in the long suffix string | Low | High | Use constant from `DocValUtil.DOC_SUFFIX` everywhere; never hardcode the suffix |
| Missed references to old naming | Low | Medium | Run full test suite; grep for `_doc` patterns after completion |

## Checklist

- [ ] Each step is actionable
- [ ] Dependencies between steps are explicit
- [ ] Plan follows project conventions (DRY, SRP, constants in appropriate location)
- [ ] Testing is integrated at each step
- [ ] Simplest viable approach was chosen (centralized constants)
- [ ] No unknowns remaining
