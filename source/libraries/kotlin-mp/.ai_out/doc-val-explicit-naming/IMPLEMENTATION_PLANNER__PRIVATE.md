# Private Context: DocVal Explicit Naming Refactoring

## Analysis Notes

### Current State Summary

The DocVal pattern is used to embed documentation within JSON configuration files. Currently:

1. **DocValUtil.kt** (asgardCore):
   - `extract<T>(obj, fieldName)` - looks for `fieldName` and `${fieldName}_doc`
   - `toMap(fieldName, docVal)` - creates map with `fieldName` and `${fieldName}_doc`
   - Suffix `_doc` is hardcoded in both methods

2. **WorkspaceConfigJson.kt** (thorgCore):
   - Uses `_docFormat` for format description at root level
   - Uses `_doc` for root-level documentation
   - Uses `vaults_doc` for vaults field documentation
   - These field names are hardcoded strings

3. **WorkspaceConfigConstants.kt** (thorgCore):
   - `DOC_FORMAT_VALUE` - content describing the convention (mentions `_doc`)
   - `ROOT_DOC_VALUE` - content for root doc
   - `VAULTS_DOC_VALUE` - content for vaults doc

### Key Design Decisions

1. **Centralize suffix in DocValUtil**: The `__thorg_doc_do_not_edit` suffix should only be defined once. `DocValUtil` is the natural home since it already handles DocVal operations.

2. **Add helper methods**: `docFieldName()` and `isDocField()` provide cleaner API than direct string concatenation.

3. **TOP_LEVEL_DOC_FIELD naming**: Changed from `_doc` to `_top_level__thorg_doc_do_not_edit`. The `_top_level` prefix makes it clearer this is for the root document description, not a field's doc.

4. **DOC_FORMAT_FIELD naming**: Changed from `_docFormat` to `_docFormat__thorg_doc_do_not_edit`. Maintains the `_docFormat` prefix for recognizability but adds the standard suffix.

### Files and Line Numbers (for quick reference)

| File | Key Lines | What to Change |
|------|-----------|----------------|
| `DocValUtil.kt` | 27-28, 61-64 | Suffix construction |
| `DocVal.kt` | 2-15 | KDoc only |
| `DocValUtilTest.kt` | 16-17, 31, 44, 53, 72-74, 81 | Test data strings |
| `WorkspaceConfigConstants.kt` | 7 | DOC_FORMAT_VALUE content |
| `WorkspaceConfigJson.kt` | 31-38, 136-138, 177, 183-184 | Field names and validation |
| `WorkspaceConfigJsonTest.kt` | 21-22, 24, 27, 82, 87, 96, 113, 119, 122, 146, 151, 155, 164, 170-171 | JSON fixtures and assertions |

### Import Considerations

After Step 1, `WorkspaceConfigJson.kt` will need to import `DocValUtil`:
```kotlin
import com.asgard.core.config.docVal.DocValUtil
```

This import already exists (line 5), so no new import needed.

### Test Data Patterns to Replace

In `DocValUtilTest.kt`:
```
"settings_doc"  ->  DocValUtil.docFieldName("settings")
                    OR inline: "settings__thorg_doc_do_not_edit"
```

In `WorkspaceConfigJsonTest.kt`:
```
"_docFormat"   ->  "_docFormat__thorg_doc_do_not_edit"
"_doc"         ->  "_top_level__thorg_doc_do_not_edit"
"vaults_doc"   ->  "vaults__thorg_doc_do_not_edit"
```

### Error Messages to Update

In `WorkspaceConfigJson.kt`:
- Line 179: `"Missing required field [_doc] at root level"`
  -> `"Missing required field [${DocValUtil.TOP_LEVEL_DOC_FIELD}] at root level"`

In `WorkspaceConfigJsonTest.kt` assertions:
- `shouldContain "Missing required field [_doc]"`
  -> `shouldContain "Missing required field [_top_level__thorg_doc_do_not_edit]"`
- `shouldContain "Missing required documentation field [vaults_doc]"`
  -> `shouldContain "Missing required documentation field [vaults__thorg_doc_do_not_edit]"`

### Considerations Not in Public Plan

1. **Why not use `DocValUtil.DOC_SUFFIX` in test assertions?**: Using the literal string in test assertions provides clearer failure messages and ensures the constant has the expected value.

2. **Preserving unknown fields behavior**: The `unknownField_doc` in the preservation test should remain as-is because:
   - It tests that arbitrary unknown fields are preserved
   - It's not a "thorg doc" field, just a regular user field that happens to end in `_doc`
   - Actually, we could change it to `unknownField__thorg_doc_do_not_edit` to be consistent, but leaving it as `unknownField_doc` is fine too since it's just testing field preservation generically

3. **No need to validate `_docFormat` on read**: Currently `_docFormat` is not validated during read (only `_doc` is). This is intentional - it's purely informational. This behavior remains unchanged.
